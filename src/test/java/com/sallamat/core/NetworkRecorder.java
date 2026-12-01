package com.sallamat.core;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Selenium مش بيشوف الـ network زي Playwright ➜ السكريبت المحقون (js/injected.js) بيسجّل كل
 * fetch / XHR في sessionStorage (بيفضل موجود بعد الـ navigation)، والكلاس ده بيقراه:
 *   - waitForResponse(...)        ➜ بديل page.waitForResponse
 *   - onRequest / onResponse      ➜ بديل page.on('request' / 'response') (طباعة الـ APIs)
 *   - waitForIdle()               ➜ بديل waitForLoadState('networkidle')
 *
 * القراية بتحصل وقت أي انتظار وبعد أي أكشن (Locator بيناديها) – مفيش threads
 * (WebDriver مش thread-safe).
 */
public class NetworkRecorder {

    private static final String PULL_SCRIPT =
            "try { const list = JSON.parse(sessionStorage.getItem('__qaNet') || '[]');"
                    + " return list.filter((e) => e.seq > arguments[0]); } catch (e) { return []; }";

    private static final String IDLE_SCRIPT =
            "return window.__qa ? { pending: window.__qa.pending, idleFor: Date.now() - window.__qa.lastActivity, ready: document.readyState }"
                    + " : { pending: 0, idleFor: 99999, ready: document.readyState };";

    private record Listener(String kind, Consumer<ApiResponse> fn) {}

    private final WebDriver driver;
    private final List<ApiResponse> history = new ArrayList<>();
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private long lastSeq = 0;
    private boolean pulling = false;
    private boolean stopped = false;

    public NetworkRecorder(WebDriver driver) {
        this.driver = driver;
    }

    public void stop() {
        stopped = true;
    }

    /** بيرجّع Runnable لإلغاء الاشتراك */
    public Runnable on(String kind, Consumer<ApiResponse> fn) {
        Listener l = new Listener(kind, fn);
        listeners.add(l);
        return () -> listeners.remove(l);
    }

    /** بيسحب الـ calls الجديدة من البراوزر ويبعتها للـ listeners */
    @SuppressWarnings("unchecked")
    public synchronized void pull() {
        if (stopped || pulling) return;
        pulling = true;
        try {
            Object raw = ((JavascriptExecutor) driver).executeScript(PULL_SCRIPT, lastSeq);
            if (!(raw instanceof List<?> list)) return;
            List<ApiResponse> entries = new ArrayList<>();
            for (Object o : list) if (o instanceof Map<?, ?> m) entries.add(new ApiResponse((Map<String, Object>) m));
            entries.sort((a, b) -> Long.compare(a.seq, b.seq));
            for (ApiResponse e : entries) {
                if (e.seq <= lastSeq) continue;
                lastSeq = e.seq;
                history.add(e);
                for (Listener l : listeners) {
                    if (!l.kind.equals(e.kind)) continue;
                    try {
                        l.fn.accept(e);
                    } catch (RuntimeException ignored) {
                        // listener error مش بيوقّع التيست
                    }
                }
            }
            if (history.size() > 3000) history.subList(0, history.size() - 2000).clear();
        } catch (RuntimeException ignored) {
            // الصفحة بتتنقل / البراوزر اتقفل ➜ نحاول المرة الجاية
        } finally {
            pulling = false;
        }
    }

    /** كل الـ responses اللي الـ request بتاعها بدأ بعد since */
    public synchronized List<ApiResponse> responsesSince(long since, Predicate<ApiResponse> predicate) {
        pull();
        List<ApiResponse> out = new ArrayList<>();
        for (ApiResponse e : history) {
            if ("response".equals(e.kind) && e.start >= since && predicate.test(e)) out.add(e);
        }
        return out;
    }

    /** زي page.waitForResponse: أول response لـ request بدأ بعد since ويطابق الـ predicate */
    public ApiResponse waitForResponse(long since, Predicate<ApiResponse> predicate, long timeoutMs, String description) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        Set<Long> checked = new HashSet<>();
        for (;;) {
            List<ApiResponse> snapshot;
            synchronized (this) {
                pull();
                snapshot = new ArrayList<>(history);
            }
            for (ApiResponse e : snapshot) {
                if (!"response".equals(e.kind) || e.start < since || !checked.add(e.seq)) continue;
                boolean ok;
                try {
                    ok = predicate.test(e);
                } catch (RuntimeException ex) {
                    ok = false;
                }
                if (ok) return e;
            }
            if (System.currentTimeMillis() > deadline) {
                throw new AssertionError("Timeout " + timeoutMs + "ms exceeded while waiting for response: "
                        + (description == null ? "" : description));
            }
            Waits.sleep(200);
        }
    }

    /** زي waitForLoadState('networkidle'): مفيش requests مفتوحة لمدة 500ms (من غير error لو الوقت خلص) */
    @SuppressWarnings("unchecked")
    public boolean waitForIdle(long timeoutMs) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        for (;;) {
            try {
                Map<String, Object> s = (Map<String, Object>) ((JavascriptExecutor) driver).executeScript(IDLE_SCRIPT);
                long pending = ((Number) s.get("pending")).longValue();
                long idleFor = ((Number) s.get("idleFor")).longValue();
                if (!"loading".equals(s.get("ready")) && pending == 0 && idleFor >= 500) {
                    pull();
                    return true;
                }
            } catch (RuntimeException ignored) {
                // navigation
            }
            if (System.currentTimeMillis() > deadline) {
                pull();
                return false;
            }
            Waits.sleep(200);
        }
    }
}
