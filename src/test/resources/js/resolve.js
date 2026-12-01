const steps = arguments[0];
const scope = arguments[1] || document;

const norm = (s) => String(s == null ? '' : s).replace(/\s+/g, ' ').trim();
const toRe = (m) => new RegExp(m.re, m.flags);
function matches(text, m, exact) {
    text = norm(text);
    if (m && typeof m === 'object') return toRe(m).test(text);
    const want = norm(m);
    return exact ? text === want : text.toLowerCase().includes(want.toLowerCase());
}

function isHidden(el) {
    if (el.closest && el.closest('[aria-hidden="true"]')) return true;
    if (typeof el.checkVisibility === 'function') return !el.checkVisibility({ visibilityProperty: true });
    const st = getComputedStyle(el);
    return st.display === 'none' || st.visibility === 'hidden';
}

const IMPLICIT = (el) => {
    const tag = el.tagName.toLowerCase();
    const type = (el.getAttribute('type') || '').toLowerCase();
    if (tag === 'button') return 'button';
    if (tag === 'a' && el.hasAttribute('href')) return 'link';
    if (tag === 'input') {
        if (['button', 'submit', 'reset', 'image'].includes(type)) return 'button';
        if (type === 'checkbox') return 'checkbox';
        if (type === 'radio') return 'radio';
        return 'textbox';
    }
    if (tag === 'textarea') return 'textbox';
    if (tag === 'dialog') return 'dialog';
    if (/^h[1-6]$/.test(tag)) return 'heading';
    return '';
};
const roleOf = (el) => (el.getAttribute('role') || '').split(' ')[0] || IMPLICIT(el);

function accessibleName(el) {
    const label = el.getAttribute('aria-label');
    if (label && norm(label)) return norm(label);
    const by = el.getAttribute('aria-labelledby');
    if (by) {
        const t = by.split(/\s+/).map((id) => document.getElementById(id)).filter(Boolean).map((n) => n.textContent).join(' ');
        if (norm(t)) return norm(t);
    }
    if (el.id && (el.tagName === 'INPUT' || el.tagName === 'TEXTAREA' || el.tagName === 'SELECT')) {
        const lab = document.querySelector('label[for="' + CSS.escape(el.id) + '"]');
        if (lab) return norm(lab.textContent);
    }
    const role = roleOf(el);
    if (role === 'dialog' || role === 'alertdialog') {
        const h = el.querySelector('h1,h2,h3,[data-slot="dialog-title"]');
        return h ? norm(h.textContent) : '';
    }
    if (el.tagName === 'INPUT') return norm(el.value || el.getAttribute('placeholder') || el.getAttribute('title'));
    return norm(el.textContent) || norm(el.getAttribute('title'));
}

function all(root) {
    const base = root.nodeType === 9 ? root.documentElement : root;
    return base ? [base, ...base.querySelectorAll('*')] : [];
}

function selectXpath(root, xp) {
    if (root.nodeType !== 9 && xp.startsWith('/')) xp = '.' + xp;
    const out = [];
    const r = document.evaluate(xp, root, null, XPathResult.ORDERED_NODE_SNAPSHOT_TYPE, null);
    for (let i = 0; i < r.snapshotLength; i++) {
        const n = r.snapshotItem(i);
        if (n && n.nodeType === 1) out.push(n);
    }
    return out;
}

const SKIP_TAGS = new Set(['SCRIPT', 'STYLE', 'NOSCRIPT', 'HEAD', 'TEMPLATE']);
function selectText(root, m, exact) {
    const candidates = all(root).filter((el) => !SKIP_TAGS.has(el.tagName) && matches(el.textContent, m, exact));
    // أصغر element بيحتوي على النص (زي Playwright) – مش كل الآباء بتوعه
    return candidates.filter((el) => !Array.from(el.children).some((c) => !SKIP_TAGS.has(c.tagName) && matches(c.textContent, m, exact)));
}

function selectRole(root, role, name, exact) {
    return all(root).filter((el) => {
        if (roleOf(el) !== role) return false;
        if (isHidden(el)) return false;
        if (name === undefined || name === null) return true;
        return matches(accessibleName(el), name, exact);
    });
}

function selectPlaceholder(root, m, exact) {
    return all(root).filter((el) => el.hasAttribute && el.hasAttribute('placeholder') && matches(el.getAttribute('placeholder'), m, exact));
}

function isVisible(el) {
    const r = el.getBoundingClientRect();
    if (!(r.width > 0 && r.height > 0)) return false;
    return getComputedStyle(el).visibility !== 'hidden';
}

function sortDoc(list) {
    const uniq = Array.from(new Set(list));
    return uniq.sort((a, b) => (a === b ? 0 : a.compareDocumentPosition(b) & Node.DOCUMENT_POSITION_FOLLOWING ? -1 : 1));
}

function run(steps, roots) {
    let current = roots;
    for (const s of steps) {
        switch (s.t) {
            case 'css': current = sortDoc(current.flatMap((r) => Array.from(r.querySelectorAll(s.v)))); break;
            case 'xpath': current = sortDoc(current.flatMap((r) => selectXpath(r, s.v))); break;
            case 'text': current = sortDoc(current.flatMap((r) => selectText(r, s.v, s.exact))); break;
            case 'role': current = sortDoc(current.flatMap((r) => selectRole(r, s.role, s.name, s.exact))); break;
            case 'placeholder': current = sortDoc(current.flatMap((r) => selectPlaceholder(r, s.v, s.exact))); break;
            case 'hasText': current = current.filter((el) => matches(el.textContent, s.v, false)); break;
            case 'has': current = current.filter((el) => run(s.steps, [el]).length > 0); break;
            case 'visible': current = current.filter(isVisible); break;
            case 'nth': {
                const i = s.i < 0 ? current.length + s.i : s.i;
                current = current[i] ? [current[i]] : [];
                break;
            }
        }
    }
    return current;
}

return run(steps, [scope]);
