package com.sallamat.tests.auth;

import com.sallamat.base.BaseTest;
import com.sallamat.core.TestData;
import com.sallamat.pages.LoginPage;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import static org.testng.Assert.assertTrue;

/** login.spec.ts */
public class LoginTest extends BaseTest {

    private LoginPage loginPage;

    @BeforeMethod
    public void openLogin() {
        loginPage = new LoginPage(page);
        loginPage.navigate();
    }

    @Test(description = "login page loads with title and form")
    public void loginPageLoads() {
        assertTrue(page.title().contains("سلامات"), "Title should contain سلامات but was: " + page.title());
        loginPage.expectLoginFormVisible();
    }

    @Test(description = "login with valid credentials")
    public void loginWithValidCredentials() {
        loginPage.login(TestData.validUser().email(), TestData.validUser().password());
        loginPage.expectLoggedIn();
    }

    @Test(description = "login with wrong password stays on login page")
    public void loginWithWrongPassword() {
        loginPage.login(TestData.invalidUser().email(), TestData.invalidUser().password());
        loginPage.expectStillOnLogin();
    }

    @Test(description = "login with empty fields stays on login page")
    public void loginWithEmptyFields() {
        loginPage.clickLogin();
        loginPage.expectStillOnLogin();
    }
}
