package com.sallamat.core;

import org.openqa.selenium.ElementNotInteractableException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.WebElement;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Loc – Locator بنفس فكرة Playwright بس فوق Selenium WebDriver:
 *   - lazy: بيدوّر على الـ element وقت الأكشن بس، ومن الأول كل مرة ➜ مفيش StaleElementReferenceException
 *   - click / fill بيستنوا أوتوماتيك الـ element يبقى ظاهر و enabled
 *   - getByRole / getByText / getByPlaceholder / filter(has, hasText) / first / nth
 *     (الحل بيتم جوه البراوزر في call واحد – js/resolve.js)
 *   - assertions بتستنى: shouldBeVisible / shouldHaveValue / shouldContainText ... (زي expect(locator))
 *
 * XPath بيبدأ بـ // أو .. أو xpath= ، غير كده CSS. XPath جوه locator تاني بيبقى relative ليه.
 */
public class Loc {

    private static final String RESOLVE_SCRIPT = Config.resource("js/resolve.js");
    private static final String STATE_SCRIPT = Config.resource("js/state.js");

    private final Page page;
    private final List<Map<String, Object>> steps;
    private final String description;

    Loc(Page page, List<Map<String, Object>> steps, String description) {
        this.page = page;
        this.steps = steps;
        this.description = description;
    }

    // ============= بناء لوكيتورز =============

    private Loc chain(Map<String, Object> step, String desc) {
        List<Map<String, Object>> next = new ArrayList<>(steps);
        next.add(step);
        return new Loc(page, next, description.isEmpty() ? desc : description + " >> " + desc);
    }

    private static Map<String, Object> step(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) if (kv[i + 1] != null) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    /** String ➜ substring (case-insensitive) | Pattern ➜ regex (زي Playwright) */
    static Object matcher(Object text) {
        if (text instanceof Pattern p) {
            String flags = (p.flags() & Pattern.CASE_INSENSITIVE) != 0 ? "i" : "";
            return step("re", p.pattern(), "flags", flags);
        }
        return String.valueOf(text);
    }

    private static Map<String, Object> parseSelector(String selector) {
        if (selector.startsWith("xpath=")) return step("t", "xpath", "v", selector.substring(6));
        if (selector.startsWith("css=")) return step("t", "css", "v", selector.substring(4));
        if (selector.startsWith("//") || selector.startsWith("..") || selector.startsWith("(//"))
            return step("t", "xpath", "v", selector);
        return step("t", "css", "v", selector);
    }

    public Loc locator(String selector) {
        return chain(parseSelector(selector), selector);
    }

    /** page.locator('button', { hasText }) */
    public Loc locator(String selector, Object hasText) {
        return locator(selector).filterHasText(hasText);
    }

    public Loc getByRole(String role) {
        return chain(step("t", "role", "role", role), "role=" + role);
    }

    /** الاسم: String (جزء من الاسم) أو Pattern */
    public Loc getByRole(String role, Object name) {
        return getByRole(role, name, false);
    }

    public Loc getByRole(String role, Object name, boolean exact) {
        return chain(step("t", "role", "role", role, "name", matcher(name), "exact", exact), "role=" + role + "[name=" + name + "]");
    }

    public Loc getByText(Object text) {
        return getByText(text, false);
    }

    public Loc getByText(Object text, boolean exact) {
        return chain(step("t", "text", "v", matcher(text), "exact", exact), "text=" + text);
    }

    public Loc getByPlaceholder(Object text) {
        return chain(step("t", "placeholder", "v", matcher(text)), "placeholder=" + text);
    }

    public Loc filterHasText(Object text) {
        return chain(step("t", "hasText", "v", matcher(text)), "hasText=" + text);
    }

    public Loc filterHas(Loc has) {
        return chain(step("t", "has", "steps", has.steps), "has(" + has.description + ")");
    }

    public Loc filterVisible() {
        return chain(step("t", "visible"), "visible");
    }

    public Loc first() { return chain(step("t", "nth", "i", 0), "first"); }
    public Loc last() { return chain(step("t", "nth", "i", -1), "last"); }
    public Loc nth(int i) { return chain(step("t", "nth", "i", i), "nth=" + i); }

    @Override
    public String toString() {
        return description;
    }

    // ============= البحث =============

    private JavascriptExecutor js() {
        return (JavascriptExecutor) page.driver();
    }

    @SuppressWarnings("unchecked")
    public List<WebElement> elements() {
        try {
            Object res = js().executeScript(RESOLVE_SCRIPT, steps, null);
            return res instanceof List<?> l ? (List<WebElement>) l : Collections.emptyList();
        } catch (org.openqa.selenium.NoSuchWindowException e) {
            throw e;
        } catch (WebDriverException e) {
            // الصفحة بتتنقل أثناء البحث ➜ مفيش elements دلوقتي
            return Collections.emptyList();
        }
    }

    public WebElement element() {
        List<WebElement> els = elements();
        return els.isEmpty() ? null : els.get(0);
    }

    /** حالة الـ element (visible / enabled / value / text ...) أو null لو مش موجود */
    @SuppressWarnings("unchecked")
    public Map<String, Object> state() {
        WebElement el = element();
        if (el == null) return null;
        try {
            Object s = js().executeScript(STATE_SCRIPT, el);
            return s instanceof Map<?, ?> m ? (Map<String, Object>) m : null;
        } catch (WebDriverException e) {
            return null;
        }
    }

    private static boolean is(Map<String, Object> s, String key) {
        return s != null && Boolean.TRUE.equals(s.get(key));
    }

    private static String str(Map<String, Object> s, String key) {
        Object v = s == null ? null : s.get(key);
        return v == null ? "" : String.valueOf(v);
    }

    // ============= انتظار =============

    public enum State { VISIBLE, HIDDEN, ATTACHED, DETACHED }

    /** locator.waitFor({ state, timeout }) */
    public void waitFor(State state, long timeoutMs) {
        boolean ok = Waits.until(timeoutMs, () -> {
            Map<String, Object> s = state();
            return switch (state) {
                case ATTACHED -> s != null;
                case DETACHED -> s == null;
                case VISIBLE -> is(s, "visible");
                case HIDDEN -> s == null || !is(s, "visible");
            };
        });
        if (!ok) throw new AssertionError("Timeout " + timeoutMs + "ms waiting for [" + description + "] to be " + state);
    }

    public void waitFor() {
        waitFor(State.VISIBLE, Config.ACTION_TIMEOUT);
    }

    /** بيستنى الـ element يبقى ظاهر (و enabled / editable) ويرجّعه */
    private WebElement actionable(long timeoutMs, boolean enabled, boolean editable) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        String last = "not found";
        for (;;) {
            WebElement el = element();
            if (el != null) {
                Map<String, Object> s;
                try {
                    s = (Map<String, Object>) js().executeScript(STATE_SCRIPT, el);
                } catch (WebDriverException e) {
                    s = null;
                }
                if (s == null) last = "detached";
                else if (!is(s, "visible")) last = "not visible";
                else if (enabled && !is(s, "enabled")) last = "disabled";
                else if (editable && !is(s, "editable")) last = "not editable";
                else return el;
            }
            if (System.currentTimeMillis() > deadline) {
                throw new AssertionError("Timeout " + timeoutMs + "ms: [" + description + "] is " + last);
            }
            Waits.sleep(150);
        }
    }

    // ============= أكشنز =============

    public void click() {
        click(Config.ACTION_TIMEOUT);
    }

    public void click(long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        for (;;) {
            WebElement el = actionable(Math.max(500, deadline - System.currentTimeMillis()), true, false);
            try {
                js().executeScript("arguments[0].scrollIntoView({block:'center', inline:'center'});", el);
                el.click();
                page.net().pull();
                return;
            } catch (ElementNotInteractableException | StaleElementReferenceException e) {
                // ElementClickInterceptedException (بوب أب / overlay فوق الزرار) بيورث من ElementNotInteractableException
                if (System.currentTimeMillis() > deadline) throw e;
                Waits.sleep(250);
            }
        }
    }

    /** click({ force: true }) – JS click من غير ما يستنى إنه يبقى ظاهر */
    public void forceClick() {
        waitFor(State.ATTACHED, Config.ACTION_TIMEOUT);
        js().executeScript("arguments[0].click();", element());
        page.net().pull();
    }

    /** dispatchEvent('click') */
    public void dispatchClick() {
        waitFor(State.ATTACHED, Config.ACTION_TIMEOUT);
        js().executeScript("arguments[0].dispatchEvent(new MouseEvent('click', { bubbles: true, cancelable: true }));", element());
    }

    /** زي Playwright fill: بيمسح القيمة القديمة ويكتب الجديدة (بيشتغل مع React) */
    public void fill(String value) {
        WebElement el = actionable(Config.ACTION_TIMEOUT, true, true);
        js().executeScript("arguments[0].scrollIntoView({block:'center'});", el);
        String type = str(state(), "type");
        if (List.of("color", "date", "time", "datetime-local", "month", "range").contains(type)) {
            js().executeScript(
                    "const el = arguments[0];"
                            + "Object.getOwnPropertyDescriptor(HTMLInputElement.prototype, 'value').set.call(el, arguments[1]);"
                            + "el.dispatchEvent(new Event('input', { bubbles: true }));"
                            + "el.dispatchEvent(new Event('change', { bubbles: true }));",
                    el, value);
            return;
        }
        try {
            el.click();
        } catch (WebDriverException ignored) {
            // مش مهم – الكتابة بتشتغل من غير click
        }
        el.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
        if (!inputValue().isEmpty()) {
            // input مش بيقبل select-all ➜ نمسح بالـ native setter + input event
            js().executeScript(
                    "const el = arguments[0];"
                            + "const proto = el.tagName === 'TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype;"
                            + "Object.getOwnPropertyDescriptor(proto, 'value').set.call(el, '');"
                            + "el.dispatchEvent(new Event('input', { bubbles: true }));",
                    el);
        }
        if (value != null && !value.isEmpty()) el.sendKeys(value);
        page.net().pull();
    }

    /** press('Tab') / press('Escape') ... */
    public void press(Keys key) {
        actionable(Config.ACTION_TIMEOUT, false, false).sendKeys(key);
    }

    /** check({ force: true }) – لو مش متعلّم */
    public void check() {
        if (isChecked()) return;
        forceClick();
    }

    public void scrollIntoViewIfNeeded() {
        waitFor(State.ATTACHED, Config.ACTION_TIMEOUT);
        js().executeScript("arguments[0].scrollIntoView({block:'center'});", element());
    }

    /** رفع ملف على <input type="file"> (حتى لو مخفي) */
    public void setInputFiles(Path file) {
        String abs = file.toAbsolutePath().toString();
        waitFor(State.ATTACHED, Config.ACTION_TIMEOUT);
        WebElement el = element();
        try {
            el.sendKeys(abs);
        } catch (WebDriverException e) {
            // chromedriver رافض يكتب في input مخفي ➜ نظهّره لحظة الرفع بس
            js().executeScript("const e = arguments[0]; e.__qaStyle = e.getAttribute('style');"
                    + "e.style.display = 'block'; e.style.visibility = 'visible'; e.style.opacity = '1';", el);
            el.sendKeys(abs);
            js().executeScript("const e = arguments[0]; if (e.__qaStyle === null) e.removeAttribute('style');"
                    + " else e.setAttribute('style', e.__qaStyle);", el);
        }
        page.net().pull();
    }

    // ============= قراية (من غير انتظار – زي Playwright) =============

    public int count() {
        return elements().size();
    }

    public boolean isVisible() {
        return is(state(), "visible");
    }

    public boolean isHidden() {
        return !isVisible();
    }

    public boolean isEnabled() {
        return is(state(), "enabled");
    }

    /** checked / aria-checked=true / data-state=checked */
    public boolean isChecked() {
        return is(state(), "checked");
    }

    public String getAttribute(String name) {
        waitFor(State.ATTACHED, Config.ACTION_TIMEOUT);
        Object v = js().executeScript("return arguments[0].getAttribute(arguments[1]);", element(), name);
        return v == null ? null : String.valueOf(v);
    }

    public String inputValue() {
        waitFor(State.ATTACHED, Config.ACTION_TIMEOUT);
        return str(state(), "value");
    }

    public String innerText() {
        waitFor(State.ATTACHED, Config.ACTION_TIMEOUT);
        return str(state(), "innerText");
    }

    public String textContent() {
        waitFor(State.ATTACHED, Config.ACTION_TIMEOUT);
        return str(state(), "text");
    }

    @SuppressWarnings("unchecked")
    public List<String> allInnerTexts() {
        Object res = js().executeScript("return arguments[0].map((e) => e.innerText || '');", elements());
        List<String> out = new ArrayList<>();
        if (res instanceof List<?> l) for (Object o : l) out.add(String.valueOf(o));
        return out;
    }

    /** evaluateAll: الفانكشن (JS) بتشتغل جوه البراوزر على كل الـ elements – (els, arg) => ... */
    public Object evaluateAll(String jsFunction, Object arg) {
        return js().executeScript("return (" + jsFunction + ")(arguments[0], arguments[1]);", elements(), arg);
    }

    /** evaluate على أول element – (el, arg) => ... */
    public Object evaluate(String jsFunction, Object arg) {
        waitFor(State.ATTACHED, Config.ACTION_TIMEOUT);
        return js().executeScript("return (" + jsFunction + ")(arguments[0], arguments[1]);", element(), arg);
    }

    // ============= Assertions بتستنى (زي expect(locator).toXxx في Playwright) =============

    private static String normalize(String s) {
        return s == null ? "" : s.replaceAll("\\s+", " ").trim();
    }

    private void expectThat(String what, long timeoutMs, java.util.function.Supplier<Object> actual,
                            java.util.function.Predicate<Object> ok) {
        Object[] last = new Object[1];
        boolean passed = Waits.until(timeoutMs, () -> {
            last[0] = actual.get();
            return ok.test(last[0]);
        });
        if (!passed) {
            throw new AssertionError("expect([" + description + "]) " + what + " – failed after " + timeoutMs
                    + "ms. Actual: " + last[0]);
        }
    }

    public void shouldBeVisible() { shouldBeVisible(Config.EXPECT_TIMEOUT); }

    public void shouldBeVisible(long timeoutMs) {
        expectThat("toBeVisible", timeoutMs, () -> state() == null ? "<not found>" : is(state(), "visible") ? "visible" : "hidden",
                v -> v.equals("visible"));
    }

    public void shouldBeHidden() { shouldBeHidden(Config.EXPECT_TIMEOUT); }

    public void shouldBeHidden(long timeoutMs) {
        expectThat("toBeHidden", timeoutMs, () -> isVisible() ? "visible" : "hidden", v -> v.equals("hidden"));
    }

    public void shouldBeAttached(long timeoutMs) {
        expectThat("toBeAttached", timeoutMs, () -> count(), v -> (Integer) v > 0);
    }

    public void shouldBeEnabled() { shouldBeEnabled(Config.EXPECT_TIMEOUT); }

    public void shouldBeEnabled(long timeoutMs) {
        expectThat("toBeEnabled", timeoutMs, () -> {
            Map<String, Object> s = state();
            return s == null ? "<not found>" : is(s, "enabled") ? "enabled" : "disabled";
        }, v -> v.equals("enabled"));
    }

    public void shouldHaveValue(String expected) { shouldHaveValue(expected, Config.EXPECT_TIMEOUT); }

    public void shouldHaveValue(String expected, long timeoutMs) {
        expectThat("toHaveValue(\"" + expected + "\")", timeoutMs, () -> str(state(), "value"), v -> Objects.equals(v, expected));
    }

    public void shouldNotHaveValue(String notExpected, long timeoutMs) {
        expectThat("not.toHaveValue(\"" + notExpected + "\")", timeoutMs,
                () -> state() == null ? null : str(state(), "value"), v -> v != null && !v.equals(notExpected));
    }

    public void shouldHaveAttribute(String name, String expected) { shouldHaveAttribute(name, expected, Config.EXPECT_TIMEOUT); }

    public void shouldHaveAttribute(String name, String expected, long timeoutMs) {
        expectThat("toHaveAttribute(" + name + ", \"" + expected + "\")", timeoutMs, () -> {
            WebElement el = element();
            return el == null ? "<not found>" : js().executeScript("return arguments[0].getAttribute(arguments[1]);", el, name);
        }, v -> Objects.equals(v, expected));
    }

    public void shouldContainText(Object expected) { shouldContainText(expected, Config.EXPECT_TIMEOUT); }

    /** String ➜ النص فيه الجملة دي | Pattern ➜ regex */
    public void shouldContainText(Object expected, long timeoutMs) {
        expectThat("toContainText(\"" + expected + "\")", timeoutMs, () -> normalize(str(state(), "text")),
                v -> expected instanceof Pattern p ? p.matcher((String) v).find() : ((String) v).contains(normalize(String.valueOf(expected))));
    }

    public void shouldHaveText(String expected) { shouldHaveText(expected, Config.EXPECT_TIMEOUT); }

    public void shouldHaveText(String expected, long timeoutMs) {
        expectThat("toHaveText(\"" + expected + "\")", timeoutMs, () -> normalize(str(state(), "text")),
                v -> v.equals(normalize(expected)));
    }

    public void shouldHaveCount(int expected) { shouldHaveCount(expected, Config.EXPECT_TIMEOUT); }

    public void shouldHaveCount(int expected, long timeoutMs) {
        expectThat("toHaveCount(" + expected + ")", timeoutMs, this::count, v -> (Integer) v == expected);
    }
}
