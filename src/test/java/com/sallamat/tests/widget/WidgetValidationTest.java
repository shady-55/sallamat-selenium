package com.sallamat.tests.widget;

import com.fasterxml.jackson.databind.JsonNode;
import com.sallamat.core.Waits;
import com.sallamat.pages.WhatsAppWidgetPage.WidgetFormValues;
import org.testng.annotations.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotEquals;

// ============================================================
//  واتساب ودجت – تستات من غير حفظ:
//    02-main-title-validation / 03-phone-validation / 07-live-preview
// ============================================================
public class WidgetValidationTest extends WidgetTestBase {

    /** بيراقب لو اتبعت POST /api/whatsapp-widget */
    private AtomicBoolean watchSaveRequest() {
        AtomicBoolean sent = new AtomicBoolean(false);
        page.onRequest(r -> {
            if (widgetPage.apiUrl.matcher(r.url()).find() && "POST".equals(r.method())) sent.set(true);
        });
        return sent;
    }

    // 02 – العنوان الرئيسي = "abc" ➜ "العنوان الرئيسي لا يمكن أن يقل عن 5 أحرف" ومفيش request
    @Test(description = "Main title shorter than 5 characters shows validation error")
    public void mainTitleTooShort() {
        AtomicBoolean saveRequestSent = watchSaveRequest();

        WidgetFormValues v = values();
        v.mainTitle = "abc";
        widgetPage.fillForm(v);
        widgetPage.saveButton.click();

        widgetPage.expectFieldError(widgetPage.mainTitleInput, "العنوان الرئيسي لا يمكن أن يقل عن 5 أحرف");
        Waits.sleep(1000);
        page.net().pull();
        assertFalse(saveRequestSent.get(), "الفورم اتبعت رغم إن العنوان غلط");
    }

    // 03 – رقم الواتساب فاضي ➜ خطأ على حقل الرقم ومفيش request
    @Test(description = "Empty WhatsApp phone shows validation error")
    public void emptyPhone() {
        AtomicBoolean saveRequestSent = watchSaveRequest();

        WidgetFormValues v = values();
        v.phone = "";
        widgetPage.fillForm(v);
        widgetPage.saveButton.click();

        widgetPage.expectFieldError(widgetPage.phoneInput, null);
        Waits.sleep(1000);
        page.net().pull();
        assertFalse(saveRequestSent.get(), "الفورم اتبعت والرقم فاضي");
    }

    // 07 – المعاينة بتتحدث لايف (من غير حفظ) ➜ بعد الريفريش القيم القديمة لسه زي ما هي
    @Test(description = "Preview updates live while typing (without saving)")
    public void livePreview() {
        String stamp = String.valueOf(System.currentTimeMillis()).substring(8);
        WidgetFormValues typed = values();
        typed.mainTitle = "معاينة " + stamp;
        typed.welcomeMessage = "ترحيب للمعاينة " + stamp;
        typed.defaultMessage = "افتراضية للمعاينة " + stamp;

        widgetPage.previewToggleButton.shouldBeVisible();
        widgetPage.fillForm(typed);

        widgetPage.previewTitle.shouldHaveText(typed.mainTitle);
        widgetPage.previewWelcome.shouldHaveText(typed.welcomeMessage);
        widgetPage.previewDefault.shouldHaveText(typed.defaultMessage);

        // من غير حفظ ➜ بعد الريفريش القيم القديمة لسه زي ما هي
        JsonNode saved = widgetPage.reloadAndGetSaved();
        assertNotEquals(saved.path("text_header").asText(), typed.mainTitle);
        widgetPage.mainTitleInput.shouldHaveValue(saved.path("text_header").asText());
    }
}
