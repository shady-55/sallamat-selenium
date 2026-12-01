package com.sallamat.tests.ads;

import com.sallamat.base.BaseTest;
import com.sallamat.core.Config;
import com.sallamat.core.TestData;
import com.sallamat.pages.AdPage;
import com.sallamat.pages.LoginPage;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

// ============================================================
//  إنشاء إعلان (createAd.spec.ts)
//  Flow: تسجيل دخول ➜ صندوق الإعلان ➜ إنشاء إعلان ➜ div[1] ➜ رفع صورة ➜
//        الخطوة القادمة ×4 ➜ إطلاق الإعلان
// ============================================================
public class CreateAdTest extends BaseTest {

    private AdPage adPage;

    @BeforeMethod
    public void login() {
        LoginPage loginPage = new LoginPage(page);
        adPage = new AdPage(page);

        // طباعة الـ APIs في التيرمنال – الداتا اللي التيست عملها بس (الأكشن + العناصر الجديدة)
        adPage.enableApiLogging();

        loginPage.navigate();
        loginPage.login(TestData.validUser().email(), TestData.validUser().password());
        loginPage.expectLoggedIn();
    }

    @Test(description = "Create ad successfully")
    public void createAdSuccessfully() {
        // الصورة اللي هتترفع في main/div[1] قبل أول "الخطوة القادمة"
        adPage.createAd(Config.asset("ad-image.png"), 4);
    }
}
