package com.sallamat.base;

import com.sallamat.core.Browser;
import com.sallamat.core.Config;
import com.sallamat.core.Page;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Listeners;

import java.lang.reflect.Method;
import java.nio.file.Path;

/**
 * براوزر جديد لكل تيست (زي Playwright: context جديد لكل test).
 *
 * ترتيب TestNG:
 *   @BeforeMethod هنا ➜ @BeforeMethod بتاع التيست (لوجين ...) ➜ التيست ➜
 *   @AfterMethod بتاع التيست (رجوع الإعدادات ...) ➜ @AfterMethod هنا (screenshot لو فشل + قفل البراوزر)
 */
@Listeners(ReportListener.class)
public abstract class BaseTest implements HasPage {

    protected Browser browser;
    protected Page page;
    protected String testName;

    @BeforeMethod(alwaysRun = true)
    public void launchBrowser(Method method) {
        testName = getClass().getSimpleName() + "." + method.getName();
        browser = Browser.launch();
        page = browser.newPage();
    }

    @AfterMethod(alwaysRun = true)
    public void closeBrowser(ITestResult result) {
        if (browser == null) return;
        if (result.getStatus() == ITestResult.FAILURE && result.getAttribute(ReportListener.SCREENSHOT) == null) {
            try {
                Path shot = page.screenshot(Config.outputDir(testName).resolve("failure.png"));
                result.setAttribute(ReportListener.SCREENSHOT, shot.toString());
                System.out.println("📸 Screenshot: " + shot);
            } catch (RuntimeException ignored) {
                // البراوزر اتقفل
            }
        }
        browser.close();
        browser = null;
    }

    @Override
    public Page currentPage() {
        return page;
    }

    /** فولدر النتايج بتاع التيست ده (بديل testInfo.outputDir) */
    protected Path outputDir() {
        return Config.outputDir(testName);
    }
}
