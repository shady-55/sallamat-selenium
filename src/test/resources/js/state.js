const el = arguments[0];
if (!el || !el.isConnected) return null;
const r = el.getBoundingClientRect();
const st = getComputedStyle(el);
const visible = r.width > 0 && r.height > 0 && st.visibility !== 'hidden';
const disabled = !!el.disabled || el.getAttribute('aria-disabled') === 'true' || !!(el.closest && el.closest('fieldset[disabled]'));
return {
    visible,
    enabled: !disabled,
    editable: !disabled && !el.readOnly,
    value: 'value' in el ? String(el.value) : null,
    text: el.textContent || '',
    innerText: el.innerText || '',
    checked: el.checked === true || el.getAttribute('aria-checked') === 'true' || el.getAttribute('data-state') === 'checked',
    tag: el.tagName.toLowerCase(),
    type: (el.getAttribute('type') || '').toLowerCase(),
};
