package com.sallamat.tests.widget;

import com.fasterxml.jackson.databind.JsonNode;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Config;
import com.sallamat.pages.WhatsAppWidgetPage;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.nio.file.Path;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotEquals;

// ============================================================
//  واتساب ودجت – رفع صورة شعار الأيقونة  – whatsapp-widget/08-logo-upload.spec.ts
//  Flow: حذف الشعار الحالي (X) ➜ رفع صورة جديدة ➜ المعاينة بتتغير ➜ حفظ ➜ ريفريش ➜ icon_logo اتغيّر
//  ⚠️ بيغيّر الشعار فعلًا ➜ في الآخر بيرفع نسخة من الشعار الأصلي تاني
//     (نفس الصورة – بس الـ URL على السيرفر بيبقى جديد)
// ============================================================
public class WidgetLogoUploadTest extends WidgetTestBase {

    private final Path newLogo = Config.asset("sample.png");
    private String originalLogoUrl;
    private Path originalLogoFile;

    @Override
    protected boolean restoreAfter() {
        return true;
    }

    /** بيشتغل بعد loginAndOpenWidget بتاع الـ base (TestNG بيشغّل @BeforeMethod بتاع الأب الأول) */
    @BeforeMethod
    public void backupOriginalLogo() {
        // نسخة من الشعار الأصلي عشان نرجّعه في الآخر
        originalLogoUrl = widgetPage.logoPreviewImage.isVisible() ? widgetPage.logoPreviewImage.getAttribute("src") : null;
        originalLogoFile = originalLogoUrl != null ? widgetPage.downloadLogo(originalLogoUrl, outputDir()) : null;
    }

    /** بيشتغل قبل restoreOriginal بتاع الـ base ➜ بيرجّع الشعار + باقي الإعدادات وبعدين يلغي الـ restore العادي */
    @AfterMethod
    public void restoreLogo() {
        if (original == null) return;
        widgetPage.navigate();
        if (originalLogoFile != null) widgetPage.uploadLogo(originalLogoFile);
        widgetPage.fillForm(original);
        widgetPage.saveAndExpectSuccess();
        System.out.println("↩️  الشعار الأصلي رجع");
        original = null;
    }

    @Test(description = "Upload icon logo successfully")
    public void uploadIconLogo() {
        widgetPage.uploadLogo(newLogo);

        // المعاينة بتعرض الصورة الجديدة قبل الحفظ
        String previewSrc = widgetPage.previewToggleButton.locator("img").getAttribute("src");
        assertNotEquals(previewSrc, originalLogoUrl, "المعاينة لسه بتعرض الشعار القديم");

        ApiResponse response = widgetPage.saveAndExpectSuccess();
        String uploadedUrl = WhatsAppWidgetPage.widgetData(response.json()).path("icon_logo").asText("");
        assertFalse(uploadedUrl.isEmpty(), "الـ Response مفيهوش icon_logo");
        assertNotEquals(uploadedUrl, originalLogoUrl);

        // بعد الريفريش ➜ الشعار الجديد هو المحفوظ والظاهر
        JsonNode saved = widgetPage.reloadAndGetSaved();
        assertEquals(saved.path("icon_logo").asText(), uploadedUrl);
        widgetPage.logoPreviewImage.shouldHaveAttribute("src", uploadedUrl);
        System.out.println("✅ الشعار الجديد: " + uploadedUrl);
    }
}
