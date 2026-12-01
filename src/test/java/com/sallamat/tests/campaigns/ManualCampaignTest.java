package com.sallamat.tests.campaigns;

import com.sallamat.base.BaseTest;
import com.sallamat.core.TestData;
import com.sallamat.pages.LoginPage;
import com.sallamat.pages.ManualCampaignPage;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;

/** manualCampaign.spec.ts */
public class ManualCampaignTest extends BaseTest {

    private ManualCampaignPage manualCampaignPage;

    @BeforeMethod
    public void login() {
        LoginPage loginPage = new LoginPage(page);
        manualCampaignPage = new ManualCampaignPage(page);

        loginPage.navigate();
        loginPage.login(TestData.validUser().email(), TestData.validUser().password());
        loginPage.expectLoggedIn();
    }

    @Test(description = "Create Manual Campaign Successfully")
    public void createManualCampaignSuccessfully() {
        String campaignName = "Auto Campaign " + System.currentTimeMillis() + "_" + (int) (Math.random() * 10000);
        String templateToSelect = ManualCampaignPage.DEFAULT_TEMPLATE_NAME;

        // طباعة الـ APIs في التيرمنال – الداتا اللي التيست عملها بس (الأكشن + العناصر الجديدة)
        manualCampaignPage.enableApiLogging();

        // Step 1: فتح الحملات اليدوية وإنشاء حملة
        manualCampaignPage.openManualCampaigns();
        manualCampaignPage.clickCreateManualCampaign();

        // Step 2: اسم الحملة
        manualCampaignPage.fillCampaignName(campaignName);
        manualCampaignPage.clickNext();

        // Step 3: اختيار أول جمهور متاح
        manualCampaignPage.selectAudience(null);
        manualCampaignPage.clickNext();

        // Step 4: اختيار القالب المحدد (دايمًا نفس القالب)
        String selectedTemplate = manualCampaignPage.selectTemplate(templateToSelect);
        assertEquals(selectedTemplate, templateToSelect);
        System.out.println("Selected template: " + selectedTemplate);
        manualCampaignPage.clickNext();

        // Step 5: إنشاء الحملة
        manualCampaignPage.clickCreateCampaign();

        // التحقق: اسم الحملة الجديدة يظهر في الصفحة
        page.getByText(campaignName).first().shouldBeVisible(15000);
    }
}
