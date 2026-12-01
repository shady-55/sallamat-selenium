package com.sallamat.core;

import java.util.Objects;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * الانتظار والـ retries – بديل expect.poll و expect(...).toPass في Playwright.
 */
public final class Waits {

    private Waits() {}

    public static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * زي expect.poll(fn).toXxx(): بيعيد الـ supplier لحد ما الـ predicate يبقى true.
     * بيرجّع آخر قيمة – أو AssertionError فيه آخر قيمة اتشافت.
     */
    public static <T> T poll(String message, long timeoutMs, Supplier<T> supplier, Predicate<T> ok) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        T last = null;
        Throwable lastError = null;
        for (;;) {
            try {
                last = supplier.get();
                lastError = null;
                if (ok.test(last)) return last;
            } catch (RuntimeException | AssertionError e) {
                lastError = e;
            }
            if (System.currentTimeMillis() > deadline) {
                AssertionError err = new AssertionError(
                        (message == null ? "Condition not met" : message) + " (after " + timeoutMs + "ms). Last value: " + last);
                if (lastError != null) err.initCause(lastError);
                throw err;
            }
            sleep(250);
        }
    }

    public static <T> T poll(Supplier<T> supplier, Predicate<T> ok) {
        return poll(null, Config.EXPECT_TIMEOUT, supplier, ok);
    }

    /** expect.poll(fn).toBe(expected) */
    public static <T> T pollEquals(String message, Supplier<T> supplier, T expected) {
        return poll((message == null ? "" : message + " – ") + "expected " + expected, Config.EXPECT_TIMEOUT, supplier,
                v -> Objects.equals(v, expected));
    }

    /** expect.poll(fn).not.toEqual(value) */
    public static <T> T pollNotEquals(String message, Supplier<T> supplier, T notExpected) {
        return poll((message == null ? "" : message + " – ") + "expected value to change from " + notExpected,
                Config.EXPECT_TIMEOUT, supplier, v -> !Objects.equals(v, notExpected));
    }

    /** زي expect(async () => {...}).toPass(): بيعيد البلوك كله لحد ما ينجح */
    public static void toPass(long timeoutMs, Runnable block) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        long[] intervals = {500, 1000, 2000};
        int attempt = 0;
        for (;;) {
            try {
                block.run();
                return;
            } catch (RuntimeException | AssertionError e) {
                if (System.currentTimeMillis() > deadline) throw e;
                sleep(intervals[Math.min(attempt++, intervals.length - 1)]);
            }
        }
    }

    /** بيستنى شرط من غير ما يرمي error (true لو اتحقق) */
    public static boolean until(long timeoutMs, Supplier<Boolean> condition) {
        long deadline = System.currentTimeMillis() + timeoutMs;
        for (;;) {
            try {
                if (Boolean.TRUE.equals(condition.get())) return true;
            } catch (RuntimeException ignored) {
                // نحاول تاني
            }
            if (System.currentTimeMillis() > deadline) return false;
            sleep(200);
        }
    }
}
