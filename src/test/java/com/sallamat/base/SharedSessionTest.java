package com.sallamat.base;

import com.sallamat.core.Browser;
import com.sallamat.core.Config;
import com.sallamat.core.Page;
import com.sallamat.core.TestData;
import com.sallamat.core.Waits;
import com.sallamat.pages.LoginPage;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Listeners;

import java.lang.reflect.Method;
import java.nio.file.Path;

/**
 * بديل الـ fixture المشتركة بتاعة الفلاتر (workerStorageState في Playwright):
 * - براوزر واحد + تسجيل دخول مرة واحدة بس للرن كله (كل كلاسات الفلاتر بتستخدمه)
 *   الموقع بيرفض logins كتير ورا بعض بنفس اليوزر ➜ login واحد بدل login لكل كلاس
 * - كل تيست بياخد Page جديدة (listeners جديدة) على نفس الـ session
 * - البراوزر بيتقفل في آخر الـ suite
 */
@Listeners(ReportListener.class)
public abstract class SharedSessionTest implements HasPage {

    private static Browser shared;

    protected Browser browser;
    protected Page page;
    protected String testName;

    @BeforeClass(alwaysRun = true)
    public void loginOnce() {
        synchronized (SharedSessionTest.class) {
            if (shared == null || !isAlive(shared)) {
                if (shared != null) shared.close();
                shared = Browser.launch();
                login(shared);
            }
            browser = shared;
        }
    }

    /** لوجين (بيعيد لحد 3 مرات لو الموقع رفض – مثلًا logins كتير ورا بعض) */
    private static void login(Browser b) {
        AssertionError last = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            LoginPage loginPage = new LoginPage(b.newPage());
            try {
                loginPage.navigate();
                loginPage.login(TestData.validUser().email(), TestData.validUser().password());
                loginPage.expectLoggedIn();
                return;
            } catch (AssertionError e) {
                last = e;
                System.out.println("⚠️  اللوجين ما نجحش (محاولة " + attempt + "/3) – هنحاول تاني");
                Waits.sleep(5000L * attempt);
            }
        }
        throw last;
    }

    private static boolean isAlive(Browser b) {
        try {
            b.driver().getCurrentUrl();
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    @BeforeMethod(alwaysRun = true)
    public void newPage(Method method) {
        testName = getClass().getSimpleName() + "." + method.getName();
        page = browser.newPage();
    }

    @AfterMethod(alwaysRun = true)
    public void afterEach(ITestResult result) {
        if (result.getStatus() == ITestResult.FAILURE && result.getAttribute(ReportListener.SCREENSHOT) == null) {
            try {
                Path shot = page.screenshot(Config.outputDir(testName + "-" + System.currentTimeMillis()).resolve("failure.png"));
                result.setAttribute(ReportListener.SCREENSHOT, shot.toString());
                System.out.println("📸 Screenshot: " + shot);
            } catch (RuntimeException ignored) {
                // البراوزر اتقفل
            }
        }
        if (page != null) page.net().pull();
    }

    @AfterSuite(alwaysRun = true)
    public void closeSharedBrowser() {
        synchronized (SharedSessionTest.class) {
            if (shared != null) shared.close();
            shared = null;
        }
    }

    @Override
    public Page currentPage() {
        return page;
    }
}
