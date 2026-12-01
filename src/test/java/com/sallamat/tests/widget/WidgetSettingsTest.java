package com.sallamat.tests.widget;

import com.fasterxml.jackson.databind.JsonNode;
import com.sallamat.pages.WhatsAppWidgetPage.WidgetFormValues;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;

// ============================================================
//  واتساب ودجت – التستات اللي بتحفظ إعدادات:
//    01-update-content / 04-appearance / 05-interaction / 06-deactivate
//  ⚠️ بتغيّر إعدادات الأكونت فعلًا ➜ وفي الآخر بترجّعها للقيم الأصلية (@AfterMethod)
// ============================================================
public class WidgetSettingsTest extends WidgetTestBase {

    @Override
    protected boolean restoreAfter() {
        return true;
    }

    // 01 – العنوان الرئيسي + رسالة الترحيب + الرسالة الافتراضية ➜ حفظ ➜ ريفريش ➜ محفوظة
    @Test(description = "Update messages content successfully")
    public void updateMessagesContent() {
        String stamp = String.valueOf(System.currentTimeMillis()).substring(8);
        WidgetFormValues newContent = values();
        newContent.mainTitle = "QA عنوان " + stamp;
        newContent.welcomeMessage = "QA رسالة ترحيب " + stamp;
        newContent.defaultMessage = "QA رسالة افتراضية " + stamp;

        widgetPage.fillForm(newContent);
        widgetPage.saveAndExpectSuccess();

        JsonNode saved = widgetPage.reloadAndGetSaved();
        assertEquals(saved.path("text_header").asText(), newContent.mainTitle);
        assertEquals(saved.path("welcome_message").asText(), newContent.welcomeMessage);
        assertEquals(saved.path("default_message").asText(), newContent.defaultMessage);

        // الفورم بعد الريفريش فيه القيم الجديدة
        widgetPage.mainTitleInput.shouldHaveValue(newContent.mainTitle);
        widgetPage.welcomeMessageInput.shouldHaveValue(newContent.welcomeMessage);
        widgetPage.defaultMessageInput.shouldHaveValue(newContent.defaultMessage);
    }

    // 04 – موقع الايقونه (عكس الحالي) + حجم + إزاحة + لون ➜ حفظ ➜ ريفريش ➜ محفوظة
    @Test(description = "Update appearance (position, size, offset, color) successfully")
    public void updateAppearance() {
        WidgetFormValues appearance = values();
        appearance.position = "left".equals(original.position) ? "right" : "left";
        appearance.iconSize = "80".equals(original.iconSize) ? "90" : "80";            // من 40 لـ 120
        appearance.bottomOffset = "40".equals(original.bottomOffset) ? "50" : "40";    // من 0 لـ 300
        appearance.headerColor = "#1E88E5".equalsIgnoreCase(original.headerColor) ? "#E53935" : "#1E88E5";

        widgetPage.fillForm(appearance);
        widgetPage.saveAndExpectSuccess();

        JsonNode saved = widgetPage.reloadAndGetSaved();
        assertEquals(saved.path("icon_position").asText(), appearance.position);
        assertEquals(saved.path("icon_size").asText(), appearance.iconSize);
        assertEquals(saved.path("icon_pending").asText(), appearance.bottomOffset);
        assertEquals(saved.path("background_color_header").asText().toUpperCase(), appearance.headerColor);

        // الفورم بعد الريفريش فيه القيم الجديدة
        assertEquals(widgetPage.getPosition(), appearance.position);
        widgetPage.iconSizeInput.shouldHaveValue(appearance.iconSize);
        widgetPage.bottomOffsetInput.shouldHaveValue(appearance.bottomOffset);
    }

    // 05 – عند التمرير (عكس الحالي) + عند الخمول ON + بعد عدد ثواني ➜ حفظ ➜ ريفريش ➜ محفوظة
    @Test(description = "Update interaction settings (on scroll, on idle, idle seconds) successfully")
    public void updateInteraction() {
        WidgetFormValues interaction = values();
        interaction.onScroll = !original.onScroll;
        interaction.onIdle = true;
        interaction.idleSeconds = "12".equals(original.idleSeconds) ? "15" : "12";

        widgetPage.fillForm(interaction);
        widgetPage.idleSecondsInput.shouldHaveValue(interaction.idleSeconds);
        widgetPage.saveAndExpectSuccess();

        JsonNode saved = widgetPage.reloadAndGetSaved();
        assertEquals(saved.path("show_chat").asBoolean(), (boolean) interaction.onScroll);
        assertEquals(saved.path("open_chat").asBoolean(), true);
        assertEquals(saved.path("after_open_chat_seconds").asText(), interaction.idleSeconds);

        // الفورم بعد الريفريش فيه القيم الجديدة
        widgetPage.onScrollSwitch.shouldHaveAttribute("aria-checked", String.valueOf(interaction.onScroll));
        widgetPage.onIdleSwitch.shouldHaveAttribute("aria-checked", "true");
        widgetPage.idleSecondsInput.shouldHaveValue(interaction.idleSeconds);
    }

    // 06 – تفعيل واتس اب ودجت = OFF ➜ حفظ ➜ ريفريش ➜ is_active = false
    @Test(description = "Deactivate widget successfully")
    public void deactivateWidget() {
        widgetPage.setSwitch(widgetPage.activeSwitch, false);
        widgetPage.saveAndExpectSuccess();

        JsonNode saved = widgetPage.reloadAndGetSaved();
        assertFalse(saved.path("is_active").asBoolean());
        widgetPage.activeSwitch.shouldHaveAttribute("aria-checked", "false");
    }
}
