package com.sallamat.core;

import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Chrome واحد (Selenium WebDriver) + الـ NetworkRecorder بتاعه.
 * الـ chromedriver بيتحمل أوتوماتيك (Selenium Manager) – محتاج Chrome متسطب بس.
 */
public class Browser {

    private static final String INJECTED_SCRIPT = Config.resource("js/injected.js");

    private final ChromeDriver driver;
    private final Path downloadDir;
    private final NetworkRecorder net;
    private Page currentPage;

    private Browser(ChromeDriver driver, Path downloadDir) {
        this.driver = driver;
        this.downloadDir = downloadDir;
        this.net = new NetworkRecorder(driver);
    }

    public static Browser launch() {
        Path downloadDir = Paths.get("target", "downloads", System.currentTimeMillis() + "-" + (int) (Math.random() * 10000))
                .toAbsolutePath();
        try {
            Files.createDirectories(downloadDir);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        ChromeOptions options = new ChromeOptions();
        options.addArguments(
                "--window-size=" + Config.WINDOW_SIZE,
                "--no-first-run",
                "--no-default-browser-check",
                "--disable-search-engine-choice-screen",
                "--disable-features=PasswordLeakDetection,PasswordCheck");
        if (Config.HEADLESS) options.addArguments("--headless=new");
        if (Config.CI) options.addArguments("--no-sandbox", "--disable-dev-shm-usage");
        if (Config.get("CHROME_BINARY") != null) options.setBinary(Config.get("CHROME_BINARY"));
        if (Config.KEEP_OPEN) options.setExperimentalOption("detach", true);

        Map<String, Object> prefs = new HashMap<>();
        prefs.put("download.default_directory", downloadDir.toString());
        prefs.put("download.prompt_for_download", false);
        prefs.put("download.directory_upgrade", true);
        prefs.put("safebrowsing.enabled", true);
        prefs.put("credentials_enable_service", false);
        prefs.put("profile.password_manager_enabled", false);
        prefs.put("profile.password_manager_leak_detection", false);
        options.setExperimentalOption("prefs", prefs);
        // eager = زي waitUntil: 'domcontentloaded' في Playwright
        options.setPageLoadStrategy(PageLoadStrategy.EAGER);

        ChromeDriver driver = new ChromeDriver(options);
        driver.manage().timeouts()
                .scriptTimeout(Duration.ofSeconds(30))
                .pageLoadTimeout(Duration.ofSeconds(120))
                .implicitlyWait(Duration.ZERO);

        // السكريبت بيتحقن في كل صفحة قبل سكريبتات الموقع (تسجيل الـ network + قفل البوب أب)
        driver.executeCdpCommand("Page.addScriptToEvaluateOnNewDocument", Map.of("source", INJECTED_SCRIPT));
        try {
            driver.executeCdpCommand("Browser.setDownloadBehavior",
                    Map.of("behavior", "allow", "downloadPath", downloadDir.toString()));
        } catch (RuntimeException ignored) {
            // مش مدعوم في كل النسخ – الـ prefs كفاية
        }
        return new Browser(driver, downloadDir);
    }

    /** صفحة جديدة على نفس البراوزر (الـ listeners بتاعة القديمة بتتشال) */
    public Page newPage() {
        if (currentPage != null) currentPage.dispose();
        currentPage = new Page(this);
        return currentPage;
    }

    public WebDriver driver() {
        return driver;
    }

    public NetworkRecorder net() {
        return net;
    }

    public Path downloadDir() {
        return downloadDir;
    }

    public void close() {
        net.pull();   // آخر APIs تتطبع
        if (currentPage != null) currentPage.dispose();
        net.stop();
        if (Config.KEEP_OPEN) {
            System.out.println("🟢 KEEP_OPEN=1 ➜ البراوزر هيفضل مفتوح – اقفله بإيدك");
            return;
        }
        try {
            driver.quit();
        } catch (RuntimeException ignored) {
            // اتقفل بالفعل
        }
    }
}
