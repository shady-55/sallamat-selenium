package com.sallamat.core;

import org.openqa.selenium.Cookie;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.interactions.Actions;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Page – واجهة فوق Selenium WebDriver بنفس أسامي page في Playwright
 * (goto / locator / getByRole / waitForResponse / on('response') / keyboard.press ...)
 * عشان الـ Page Objects والتستات تفضل بنفس شكل مشروع Playwright.
 */
public class Page {

    private final Browser browser;
    private final Loc root;
    private final List<Runnable> subscriptions = new ArrayList<>();
    private boolean apiLoggingEnabled = false;
    private boolean apiLoggingMuted = false;

    /** طباعة الـ APIs اتفعّلت على الصفحة دي (عشان ما تتسجلش مرتين) */
    public boolean isApiLoggingEnabled() { return apiLoggingEnabled; }
    public void setApiLoggingEnabled() { apiLoggingEnabled = true; }
    public boolean isApiLoggingMuted() { return apiLoggingMuted; }
    public void setApiLoggingMuted(boolean muted) { apiLoggingMuted = muted; }

    Page(Browser browser) {
        this.browser = browser;
        this.root = new Loc(this, new ArrayList<>(), "");
    }

    public WebDriver driver() {
        return browser.driver();
    }

    public NetworkRecorder net() {
        return browser.net();
    }

    public Browser browser() {
        return browser;
    }

    // ============= لوكيتورز =============
    public Loc locator(String selector) { return root.locator(selector); }
    public Loc locator(String selector, Object hasText) { return root.locator(selector, hasText); }
    public Loc getByRole(String role) { return root.getByRole(role); }
    public Loc getByRole(String role, Object name) { return root.getByRole(role, name); }
    public Loc getByRole(String role, Object name, boolean exact) { return root.getByRole(role, name, exact); }
    public Loc getByText(Object text) { return root.getByText(text); }
    public Loc getByText(Object text, boolean exact) { return root.getByText(text, exact); }
    public Loc getByPlaceholder(Object text) { return root.getByPlaceholder(text); }

    // ============= Navigation =============

    /** الـ pageLoadStrategy = eager ➜ زي waitUntil: 'domcontentloaded' */
    public void navigate(String url) {
        driver().get(url);
        net().pull();
    }

    public void reload() {
        driver().navigate().refresh();
        net().pull();
    }

    public String url() {
        return driver().getCurrentUrl();
    }

    public String title() {
        return driver().getTitle();
    }

    public void waitForURL(Pattern pattern, long timeoutMs) {
        if (!Waits.until(timeoutMs, () -> pattern.matcher(url()).find())) {
            throw new AssertionError("Timeout " + timeoutMs + "ms waiting for URL " + pattern + " (current: " + url() + ")");
        }
    }

    /** waitForLoadState('networkidle') – من غير error لو الوقت خلص (زي .catch(() => {})) */
    public void waitForNetworkIdle() {
        net().waitForIdle(15_000);
    }

    // ============= Network =============

    /** بيستنى response (الـ request بتاعه بدأ بعد ما اتعمل الـ waiter) */
    public final class ResponseWaiter {
        private final long since = System.currentTimeMillis() - 50;
        private final Predicate<ApiResponse> predicate;
        private final long timeoutMs;
        private final String description;

        private ResponseWaiter(Predicate<ApiResponse> predicate, long timeoutMs, String description) {
            this.predicate = predicate;
            this.timeoutMs = timeoutMs;
            this.description = description;
        }

        public ApiResponse get() {
            return net().waitForResponse(since, predicate, timeoutMs, description);
        }
    }

    /**
     * زي const res = page.waitForResponse(...)  ➜  أكشن  ➜  await res
     *   ResponseWaiter w = page.expectResponse(...); action(); ApiResponse r = w.get();
     */
    public ResponseWaiter expectResponse(Predicate<ApiResponse> predicate, long timeoutMs, String description) {
        return new ResponseWaiter(predicate, timeoutMs, description);
    }

    public ResponseWaiter expectResponse(Predicate<ApiResponse> predicate, long timeoutMs) {
        return expectResponse(predicate, timeoutMs, null);
    }

    /** page.on('response') – بيتشال أوتوماتيك لما الصفحة تتقفل. بيرجّع Runnable للإلغاء */
    public Runnable onResponse(Consumer<ApiResponse> fn) {
        Runnable off = net().on("response", fn);
        subscriptions.add(off);
        return off;
    }

    /** page.on('request') */
    public Runnable onRequest(Consumer<ApiResponse> fn) {
        Runnable off = net().on("request", fn);
        subscriptions.add(off);
        return off;
    }

    /** page.request.get(url) – من Node/Java بكوكيز البراوزر. بيرجّع الـ bytes (أو error لو مش 2xx) */
    public byte[] httpGet(String url) {
        try {
            String cookies = driver().manage().getCookies().stream()
                    .map((Cookie c) -> c.getName() + "=" + c.getValue()).collect(Collectors.joining("; "));
            HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(url)).GET();
            if (!cookies.isEmpty()) req.header("Cookie", cookies);
            HttpResponse<byte[]> res = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()
                    .send(req.build(), HttpResponse.BodyHandlers.ofByteArray());
            if (res.statusCode() >= 400) throw new AssertionError("GET " + url + " failed: HTTP " + res.statusCode());
            return res.body();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    // ============= Keyboard =============

    /** page.keyboard.press('Escape') */
    public void press(Keys key) {
        new Actions(driver()).sendKeys(key).perform();
    }

    // ============= Downloads =============

    /** بيستنى ملف جديد يخلص تحميل في فولدر التحميلات (بعد الأكشن) – بديل waitForEvent('download') */
    public Path waitForDownload(Runnable action, long timeoutMs) {
        Path dir = browser.downloadDir();
        Set<String> before = new HashSet<>(list(dir));
        action.run();
        Path[] found = new Path[1];
        boolean ok = Waits.until(timeoutMs, () -> {
            List<String> now = list(dir);
            boolean partial = now.stream().anyMatch(f -> !before.contains(f) && f.endsWith(".crdownload"));
            String done = now.stream()
                    .filter(f -> !before.contains(f) && !f.endsWith(".crdownload") && !f.endsWith(".tmp") && !f.startsWith(".com.google"))
                    .findFirst().orElse(null);
            if (done != null && !partial) found[0] = dir.resolve(done);
            return found[0] != null;
        });
        if (!ok) throw new AssertionError("Timeout " + timeoutMs + "ms waiting for a download in " + dir);
        return found[0];
    }

    private static List<String> list(Path dir) {
        try (Stream<Path> s = Files.list(dir)) {
            return s.map(p -> p.getFileName().toString()).collect(Collectors.toList());
        } catch (IOException e) {
            return new ArrayList<>();
        }
    }

    // ============= Misc =============

    public Path screenshot(Path file) {
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, ((TakesScreenshot) driver()).getScreenshotAs(OutputType.BYTES));
            return file;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Object executeScript(String script, Object... args) {
        return ((JavascriptExecutor) driver()).executeScript(script, args);
    }

    /** بيشيل الـ listeners بتاعة الصفحة دي (البراوزر نفسه بيفضل مفتوح) */
    void dispose() {
        subscriptions.forEach(Runnable::run);
        subscriptions.clear();
    }
}
