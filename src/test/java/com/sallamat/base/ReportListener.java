package com.sallamat.base;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.MediaEntityBuilder;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;
import com.sallamat.core.Page;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.testng.IInvokedMethod;
import org.testng.IInvokedMethodListener;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;
import org.testng.Reporter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * الريبورت HTML (ExtentReports) ➜ target/reports/Sallamat-Selenium-Report.html
 * فيه كل تيست + الخطأ + screenshot لو فشل + الـ notes (زي test.info().annotations في Playwright).
 */
public class ReportListener implements ITestListener, IInvokedMethodListener {

    /** screenshot أول ما التيست يفشل – قبل أي @AfterMethod (تنضيف / رجوع إعدادات) */
    @Override
    public void afterInvocation(IInvokedMethod method, ITestResult result) {
        if (!method.isTestMethod() || result.isSuccess() || result.getAttribute(SCREENSHOT) != null) return;
        if (!(result.getInstance() instanceof HasPage hp) || hp.currentPage() == null) return;
        try {
            String name = result.getTestClass().getRealClass().getSimpleName() + "." + result.getMethod().getMethodName()
                    + "-" + System.currentTimeMillis();
            Path shot = hp.currentPage().screenshot(com.sallamat.core.Config.outputDir(name).resolve("failure.png"));
            result.setAttribute(SCREENSHOT, shot.toString());
            System.out.println("📸 Screenshot: " + shot);
        } catch (RuntimeException ignored) {
            // البراوزر اتقفل
        }
    }

    public static final String SCREENSHOT = "screenshot";

    private static ExtentReports extent;
    private static final Map<String, ExtentTest> TESTS = new ConcurrentHashMap<>();

    private static synchronized ExtentReports extent() {
        if (extent == null) {
            Path file = Paths.get("target", "reports", "Sallamat-Selenium-Report.html").toAbsolutePath();
            ExtentSparkReporter spark = new ExtentSparkReporter(file.toString());
            spark.config().setDocumentTitle("Sallamat Selenium Automation");
            spark.config().setReportName("Sallamat – Selenium WebDriver + TestNG");
            spark.config().setTheme(Theme.STANDARD);
            spark.config().setEncoding("UTF-8");
            extent = new ExtentReports();
            extent.attachReporter(spark);
            extent.setSystemInfo("Browser", "Chrome");
            extent.setSystemInfo("Base URL", "https://demo.sallamaat.com");
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                synchronized (ReportListener.class) {
                    extent.flush();
                }
            }));
            System.out.println("📊 Report: " + file);
        }
        return extent;
    }

    private static String key(ITestResult r) {
        return r.getMethod().getQualifiedName() + Arrays.toString(r.getParameters()) + "@" + System.identityHashCode(r);
    }

    private ExtentTest test(ITestResult r) {
        return TESTS.computeIfAbsent(key(r), k -> {
            String name = r.getMethod().getDescription() != null ? r.getMethod().getDescription() : r.getMethod().getMethodName();
            if (r.getParameters().length > 0) {
                name += " [" + Arrays.stream(r.getParameters()).map(String::valueOf).collect(Collectors.joining(", ")) + "]";
            }
            return extent().createTest(name).assignCategory(r.getTestClass().getRealClass().getSimpleName());
        });
    }

    @Override
    public void onTestStart(ITestResult result) {
        test(result);
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        ExtentTest t = test(result);
        notes(result, t);
        t.pass("Passed");
    }

    @Override
    public void onTestFailure(ITestResult result) {
        ExtentTest t = test(result);
        notes(result, t);
        t.fail(result.getThrowable());
        String base64 = screenshot(result);
        if (base64 != null) t.fail("Screenshot", MediaEntityBuilder.createScreenCaptureFromBase64String(base64).build());
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        ExtentTest t = test(result);
        t.skip(result.getThrowable() != null ? result.getThrowable().getMessage() : "Skipped");
    }

    @Override
    public void onFinish(ITestContext context) {
        synchronized (ReportListener.class) {
            extent().flush();
        }
    }

    /** الـ notes اللي التيست كتبها بـ Reporter.log */
    private static void notes(ITestResult result, ExtentTest t) {
        for (String line : Reporter.getOutput(result)) t.info(line);
    }

    private static String screenshot(ITestResult result) {
        Object saved = result.getAttribute(SCREENSHOT);
        try {
            if (saved != null) return Base64.getEncoder().encodeToString(Files.readAllBytes(Paths.get(saved.toString())));
            if (result.getInstance() instanceof HasPage hp) {
                Page p = hp.currentPage();
                if (p != null) {
                    String b64 = ((TakesScreenshot) p.driver()).getScreenshotAs(OutputType.BASE64);
                    result.setAttribute(SCREENSHOT + ".base64", b64);
                    return b64;
                }
            }
        } catch (IOException | RuntimeException ignored) {
            // البراوزر اتقفل
        }
        return null;
    }
}
