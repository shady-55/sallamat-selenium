package com.sallamat.tests.templates;

import com.sallamat.base.BaseTest;
import com.sallamat.core.Config;
import com.sallamat.core.TestData;
import com.sallamat.pages.LoginPage;
import com.sallamat.pages.TemplatePage;
import com.sallamat.pages.TemplatePage.AttachmentType;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

// ============================================================
//  إنشاء قالب – نص / صورة / فيديو / ملف
//  (createTemplate.text / .image / .video / .file .spec.ts)
//  Flow: تسجيل دخول ➜ القوالب ➜ إنشاء ➜ اسم ➜ تفعيل التوجل ➜ النوع ➜ (رفع) ➜ محتوى ➜ فوتر ➜ إرسال
// ============================================================
public class CreateTemplateTest extends BaseTest {

    private TemplatePage templatePage;

    @BeforeMethod
    public void login() {
        LoginPage loginPage = new LoginPage(page);
        templatePage = new TemplatePage(page);

        // طباعة الـ APIs في التيرمنال – الداتا اللي التيست عملها بس (الأكشن + العناصر الجديدة)
        templatePage.enableApiLogging();

        loginPage.navigate();
        loginPage.login(TestData.validUser().email(), TestData.validUser().password());
        loginPage.expectLoggedIn();
    }

    @Test(description = "Create template with text only successfully")
    public void createTextTemplate() {
        templatePage.createTemplate(AttachmentType.NONE, null, null,
                "Automated Text Header", "Automated Text Content", "Automated Text Footer");
        templatePage.expectSubmitVisible();
        templatePage.submitTemplate();
    }

    @Test(description = "Create template with image successfully")
    public void createImageTemplate() {
        templatePage.createTemplate(AttachmentType.IMAGE, Config.asset("sample.png"), null,
                null, "Automated Image Content", "Automated Image Footer");
        templatePage.expectSubmitVisible();
        templatePage.submitTemplate();
    }

    @Test(description = "Create template with video successfully")
    public void createVideoTemplate() {
        templatePage.createTemplate(AttachmentType.VIDEO, Config.asset("sample.mp4"), null,
                null, "Automated Video Content", "Automated Video Footer");
        templatePage.expectSubmitVisible();
        templatePage.submitTemplate();
    }

    @Test(description = "Create template with file (PDF) successfully")
    public void createFileTemplate() {
        templatePage.createTemplate(AttachmentType.FILE, Config.asset("sample.pdf"), null,
                null, "Automated File Content", "Automated File Footer");
        templatePage.expectSubmitVisible();
        templatePage.submitTemplate();
    }
}
