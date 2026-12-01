package com.sallamat.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * إعدادات التشغيل – بتتقري من System property (-DHEADLESS=1) أو Environment variable:
 *   HEADLESS=1   ➜ البراوزر من غير واجهة (أوتوماتيك في الـ CI)
 *   KEEP_OPEN=1  ➜ البراوزر يفضل مفتوح بعد التيست (بديل page.pause في Playwright)
 *   CI=1         ➜ headless + timeouts الـ CI
 *   CHROME_BINARY / WINDOW_SIZE (1440,900)
 *   ACTION_TIMEOUT (30000) / EXPECT_TIMEOUT (10000)
 *   SHOW_SECRETS=1 / API_LOG_BODY=3000  ➜ طباعة الـ APIs
 */
public final class Config {

    private Config() {}

    public static final String BASE_URL = "https://demo.sallamaat.com";

    public static String get(String key) {
        String v = System.getProperty(key);
        if (v == null || v.isBlank()) v = System.getenv(key);
        return v == null || v.isBlank() ? null : v.trim();
    }

    public static boolean flag(String key) {
        String v = get(key);
        return v != null && (v.equals("1") || v.equalsIgnoreCase("true") || v.equalsIgnoreCase("yes"));
    }

    public static int number(String key, int def) {
        try {
            String v = get(key);
            return v == null ? def : Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static final boolean CI = get("CI") != null && !"false".equalsIgnoreCase(get("CI"));
    public static final boolean HEADLESS = flag("HEADLESS") || CI;
    public static final boolean KEEP_OPEN = flag("KEEP_OPEN") && !CI;
    public static final String WINDOW_SIZE = get("WINDOW_SIZE") != null ? get("WINDOW_SIZE") : "1440,900";

    public static final int ACTION_TIMEOUT = number("ACTION_TIMEOUT", 30_000);
    public static final int EXPECT_TIMEOUT = number("EXPECT_TIMEOUT", 10_000);

    /** ملف من src/test/resources/assets */
    public static Path asset(String fileName) {
        return Paths.get("src", "test", "resources", "assets", fileName).toAbsolutePath();
    }

    /** فولدر النتايج لكل تيست (الملفات اللي بتتنزل / بتتعمل) */
    public static Path outputDir(String name) {
        return Paths.get("target", "test-output", name.replaceAll("[^\\p{L}\\p{N}._-]+", "_")).toAbsolutePath();
    }

    /** يقرا ملف نصي من الـ classpath (src/test/resources) */
    public static String resource(String path) {
        try (InputStream in = Config.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Resource not found: " + path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
