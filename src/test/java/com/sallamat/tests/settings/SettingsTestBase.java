package com.sallamat.tests.settings;

import com.sallamat.base.BaseTest;
import com.sallamat.core.TestData;
import com.sallamat.pages.LoginPage;
import com.sallamat.pages.SettingsPage;
import org.testng.annotations.BeforeMethod;

/** نفس الـ beforeEach بتاع كل ملفات change-password: لوجين ➜ الإعدادات */
public abstract class SettingsTestBase extends BaseTest {

    protected LoginPage loginPage;
    protected SettingsPage settingsPage;

    @BeforeMethod
    public void loginAndOpenSettings() {
        loginPage = new LoginPage(page);
        settingsPage = new SettingsPage(page);

        // طباعة الـ APIs في التيرمنال – الداتا اللي التيست عملها بس
        settingsPage.enableApiLogging();

        loginPage.navigate();
        loginPage.login(TestData.validUser().email(), TestData.validUser().password());
        loginPage.expectLoggedIn();

        settingsPage.navigate();
    }
}
