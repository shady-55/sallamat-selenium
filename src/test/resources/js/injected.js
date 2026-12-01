(() => {
    if (window.__qa) return;
    const KEY = '__qaNet';
    const MAX_ENTRIES = 300;
    const MAX_BODY = 400000;
    const qa = window.__qa = { pending: 0, lastActivity: Date.now(), counter: 0 };

    const nextSeq = () => Date.now() * 1000 + (qa.counter++ % 1000);
    const abs = (u) => { try { return new URL(u, location.href).href; } catch (e) { return String(u); } };
    const cut = (s) => (typeof s === 'string' && s.length > MAX_BODY ? s.slice(0, MAX_BODY) : s);

    function save(entry) {
        try {
            let list = [];
            try { list = JSON.parse(sessionStorage.getItem(KEY) || '[]'); } catch (e) { list = []; }
            list.push(entry);
            if (list.length > MAX_ENTRIES) list = list.slice(-MAX_ENTRIES);
            try {
                sessionStorage.setItem(KEY, JSON.stringify(list));
            } catch (e) {
                // المساحة خلصت ➜ نشيل النص القديم ونحاول تاني
                list = list.slice(-Math.floor(MAX_ENTRIES / 4));
                try { sessionStorage.setItem(KEY, JSON.stringify(list)); } catch (e2) { /* ignore */ }
            }
        } catch (e) { /* ignore */ }
    }

    // FormData (رفع ملف) ➜ سطر لكل حقل
    function describeBody(body) {
        if (body == null) return { body: null, note: undefined, contentType: undefined };
        if (typeof body === 'string') return { body: cut(body), note: undefined, contentType: undefined };
        if (typeof URLSearchParams !== 'undefined' && body instanceof URLSearchParams)
            return { body: body.toString(), note: undefined, contentType: 'application/x-www-form-urlencoded' };
        if (typeof FormData !== 'undefined' && body instanceof FormData) {
            const lines = [];
            body.forEach((v, k) => {
                if (typeof File !== 'undefined' && v instanceof File) {
                    lines.push(k + ': 📎 ' + v.name + ' (' + (v.type || 'unknown') + ', ' + (v.size / 1024).toFixed(1) + ' KB)');
                } else {
                    lines.push(k + ': ' + String(v).slice(0, 200));
                }
            });
            return { body: null, note: lines.join('\n'), contentType: 'multipart/form-data' };
        }
        if (typeof Blob !== 'undefined' && body instanceof Blob) return { body: null, note: '<blob ' + body.size + ' bytes>', contentType: body.type };
        return { body: null, note: '<binary body>', contentType: undefined };
    }

    function headerValue(headers, name) {
        if (!headers) return undefined;
        try {
            if (typeof Headers !== 'undefined' && headers instanceof Headers) return headers.get(name) || undefined;
            if (Array.isArray(headers)) { const h = headers.find((x) => String(x[0]).toLowerCase() === name); return h ? h[1] : undefined; }
            for (const k of Object.keys(headers)) if (k.toLowerCase() === name) return headers[k];
        } catch (e) { /* ignore */ }
        return undefined;
    }

    function begin(method, url) {
        qa.pending++;
        qa.lastActivity = Date.now();
        const start = Date.now();
        save({ kind: 'request', seq: nextSeq(), start, method, url });
        return start;
    }

    function end() {
        qa.pending = Math.max(0, qa.pending - 1);
        qa.lastActivity = Date.now();
    }

    const isFileType = (ct) => /spreadsheet|octet-stream|excel|pdf|image|video/.test(ct || '');

    // ============= fetch =============
    const origFetch = window.fetch;
    if (origFetch) {
        window.fetch = function (input, init) {
            let method = 'GET';
            let url = '';
            let reqHeaders;
            let rawBody;
            try {
                if (typeof input === 'string' || input instanceof URL) url = abs(String(input));
                else { url = abs(input.url); method = input.method || method; reqHeaders = input.headers; }
                if (init) { method = init.method || method; reqHeaders = init.headers || reqHeaders; rawBody = init.body; }
            } catch (e) { /* ignore */ }
            method = String(method).toUpperCase();
            const start = begin(method, url);
            const d = describeBody(rawBody);
            const reqCt = headerValue(reqHeaders, 'content-type') || d.contentType || '';
            const p = origFetch.apply(this, arguments);
            p.then(async (res) => {
                try {
                    const ct = res.headers.get('content-type') || '';
                    let text = '';
                    const file = isFileType(ct);
                    if (!file && !url.includes('_rsc=')) {
                        try { text = cut(await res.clone().text()); } catch (e) { text = ''; }
                    }
                    save({ kind: 'response', seq: nextSeq(), start, end: Date.now(), method, url: abs(res.url || url),
                        status: res.status, statusText: res.statusText, reqBody: d.body, reqNote: d.note,
                        reqContentType: reqCt, contentType: ct, isFile: file, text, source: 'fetch' });
                } catch (e) { /* ignore */ }
                end();
            }, (err) => {
                save({ kind: 'failed', seq: nextSeq(), start, end: Date.now(), method, url, error: String(err) });
                end();
            });
            return p;
        };
    }

    // ============= XMLHttpRequest (axios) =============
    const XHR = window.XMLHttpRequest;
    if (XHR) {
        const open = XHR.prototype.open;
        const send = XHR.prototype.send;
        const setHeader = XHR.prototype.setRequestHeader;
        XHR.prototype.open = function (method, url) {
            this.__qa = { method: String(method || 'GET').toUpperCase(), url: abs(url), headers: {} };
            return open.apply(this, arguments);
        };
        XHR.prototype.setRequestHeader = function (k, v) {
            try { if (this.__qa) this.__qa.headers[String(k).toLowerCase()] = v; } catch (e) { /* ignore */ }
            return setHeader.apply(this, arguments);
        };
        XHR.prototype.send = function (body) {
            const info = this.__qa;
            if (info) {
                const start = begin(info.method, info.url);
                const d = describeBody(body);
                const xhr = this;
                xhr.addEventListener('loadend', () => {
                    try {
                        const ct = xhr.getResponseHeader('content-type') || '';
                        const file = isFileType(ct) || (xhr.responseType && !['', 'text', 'json'].includes(xhr.responseType));
                        let text = '';
                        if (!file) {
                            if (xhr.responseType === 'json') text = JSON.stringify(xhr.response);
                            else { try { text = xhr.responseText; } catch (e) { text = ''; } }
                        }
                        if (xhr.status === 0) {
                            save({ kind: 'failed', seq: nextSeq(), start, end: Date.now(), method: info.method, url: info.url, error: 'aborted / network error' });
                        } else {
                            save({ kind: 'response', seq: nextSeq(), start, end: Date.now(), method: info.method,
                                url: abs(xhr.responseURL || info.url), status: xhr.status, statusText: xhr.statusText,
                                reqBody: d.body, reqNote: d.note, reqContentType: info.headers['content-type'] || d.contentType || '',
                                contentType: ct, isFile: !!file, text: cut(text), source: 'xhr' });
                        }
                    } catch (e) { /* ignore */ }
                    end();
                });
            }
            return send.apply(this, arguments);
        };
    }

    // ============= بوب أب "ما هو الجديد في سلامات" =============
    const POPUP_TITLE = 'ما هو الجديد في سلامات';
    const CLOSE_RE = /إغلاق|اغلاق|close|تخطي|فهمت|حسنا|حسنًا|تم/i;
    let closing = false;
    function closeWhatsNew() {
        if (closing) return;
        const dialogs = document.querySelectorAll('[role="dialog"]');
        for (const dialog of dialogs) {
            if (!(dialog.textContent || '').includes(POPUP_TITLE)) continue;
            closing = true;
            const buttons = Array.from(dialog.querySelectorAll('button, [role="button"]'));
            const btn = buttons.find((b) => CLOSE_RE.test((b.getAttribute('aria-label') || '') + ' ' + (b.textContent || '')));
            if (btn) btn.click();
            else document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', code: 'Escape', keyCode: 27, bubbles: true }));
            setTimeout(() => { closing = false; }, 800);
            return;
        }
    }
    const startObserver = () => {
        try {
            new MutationObserver(() => closeWhatsNew()).observe(document.documentElement, { childList: true, subtree: true });
        } catch (e) { /* ignore */ }
    };
    if (document.documentElement) startObserver();
    else document.addEventListener('DOMContentLoaded', startObserver);
})();
