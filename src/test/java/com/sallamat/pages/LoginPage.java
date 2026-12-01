package com.sallamat.pages;

import com.sallamat.core.Loc;
import com.sallamat.core.Page;

import java.util.regex.Pattern;

import static org.testng.Assert.assertTrue;

public class LoginPage extends BasePage {
    //============= variables =============
    public final String url = "https://demo.sallamaat.com/auth?step=login";

    //============= locators ==============
    public final Loc emailInput;
    public final Loc passwordInput;
    public final Loc loginButton;

    //============= constructor ===========
    public LoginPage(Page page) {
        super(page);
        this.emailInput = page.locator("//input[@id='email-input']");
        this.passwordInput = page.locator("//input[@id='password-password']");
        this.loginButton = page.getByRole("button", "تسجيل الدخول");
    }

    //============= actions ===============
    public void navigate() {
        page.navigate(url);
    }

    public void fillEmail(String email) {
        emailInput.fill(email);
    }

    public void fillPassword(String password) {
        passwordInput.fill(password);
    }

    public void clickLogin() {
        loginButton.click();
    }

    public void login(String email, String password) {
        fillEmail(email);
        fillPassword(password);
        clickLogin();
    }

    //============= assertions ============
    public void expectLoginFormVisible() {
        emailInput.shouldBeVisible();
        passwordInput.shouldBeVisible();
        loginButton.shouldBeVisible();
    }

    // نجاح اللوجين = اختفاء فورم اللوجين (مش بنعتمد على شكل الـ URL)
    public void expectLoggedIn() {
        emailInput.shouldBeHidden(15000);
        loginButton.shouldBeHidden(15000);
    }

    public void expectStillOnLogin() {
        assertTrue(Pattern.compile("auth").matcher(page.url()).find(), "URL should contain 'auth' but was " + page.url());
        emailInput.shouldBeVisible();
        loginButton.shouldBeVisible();
    }
}
