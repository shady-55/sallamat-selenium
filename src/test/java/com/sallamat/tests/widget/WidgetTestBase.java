package com.sallamat.tests.widget;

import com.sallamat.base.BaseTest;
import com.sallamat.core.TestData;
import com.sallamat.pages.LoginPage;
import com.sallamat.pages.WhatsAppWidgetPage;
import com.sallamat.pages.WhatsAppWidgetPage.WidgetFormValues;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

/**
 * نفس الـ beforeEach / afterEach بتاع ملفات whatsapp-widget:
 * لوجين ➜ واتساب ودجت ➜ قراية القيم الأصلية،
 * وفي الآخر (حتى لو التيست فشل) ➜ رجوع الإعدادات الأصلية – لو التيست بيغيّرها (restoreAfter = true)
 */
public abstract class WidgetTestBase extends BaseTest {

    protected WhatsAppWidgetPage widgetPage;
    protected WidgetFormValues original;

    /** التستات اللي بتحفظ إعدادات لازم ترجّعها */
    protected boolean restoreAfter() {
        return false;
    }

    @BeforeMethod
    public void loginAndOpenWidget() {
        LoginPage loginPage = new LoginPage(page);
        widgetPage = new WhatsAppWidgetPage(page);

        // طباعة الـ APIs في التيرمنال – الداتا اللي التيست عملها بس
        widgetPage.enableApiLogging();

        loginPage.navigate();
        loginPage.login(TestData.validUser().email(), TestData.validUser().password());
        loginPage.expectLoggedIn();

        widgetPage.navigate();
        original = restoreAfter() ? widgetPage.readForm() : null;
    }

    @AfterMethod
    public void restoreOriginal() {
        // رجوع الإعدادات الأصلية – حتى لو التيست فشل
        if (original != null) widgetPage.restore(original);
        original = null;
    }

    protected static WidgetFormValues values() {
        return new WidgetFormValues();
    }
}
