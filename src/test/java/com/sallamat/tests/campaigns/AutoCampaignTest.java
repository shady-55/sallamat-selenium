package com.sallamat.tests.campaigns;

import com.sallamat.base.BaseTest;
import com.sallamat.core.Json;
import com.sallamat.core.TestData;
import com.sallamat.pages.AutoCampaignPage;
import com.sallamat.pages.LoginPage;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;

// ============================================================
//  إنشاء حملة تلقائية (autoCampaign.spec.ts)
//  Flow: تسجيل دخول ➜ الحملات التلقائية ➜ إنشاء حملة تلقائية ➜ الاسم ➜ الوصف ➜
//        العنصر (p) ➜ القالب fffffffffffff + الشيك بوكس ➜ التالي ➜ تفعيل الحملة
// ============================================================
public class AutoCampaignTest extends BaseTest {

    private AutoCampaignPage autoCampaignPage;

    @BeforeMethod
    public void login() {
        LoginPage loginPage = new LoginPage(page);
        autoCampaignPage = new AutoCampaignPage(page);

        // طباعة الـ APIs في التيرمنال – الداتا اللي التيست عملها بس
        autoCampaignPage.enableApiLogging();

        loginPage.navigate();
        loginPage.login(TestData.validUser().email(), TestData.validUser().password());
        loginPage.expectLoggedIn();
    }

    @Test(description = "Create auto campaign successfully")
    public void createAutoCampaignSuccessfully() {
        AutoCampaignPage.Result result = autoCampaignPage.createAutoCampaign(
                null, "Automated auto-campaign description", AutoCampaignPage.DEFAULT_TEMPLATE_NAME);

        System.out.println("📋 Campaign data: " + Json.compact(AutoCampaignPage.asMap(result)));
        assertEquals(result.templateName(), "fffffffffffff");
    }
}
