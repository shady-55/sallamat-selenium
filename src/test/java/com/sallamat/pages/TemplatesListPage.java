package com.sallamat.pages;

import com.sallamat.core.Loc;
import com.sallamat.core.Page;
import com.sallamat.core.Waits;
import org.openqa.selenium.Keys;

import java.util.regex.Pattern;

/**
 * صفحة "القوالب" (قائمة القوالب):
 * مربع البحث + كارت لكل قالب فيه: الاسم، معاينة القالب، تعديل القالب، وسلة حذف حمرا.
 * - "معاينة القالب" ➜ نافذة "تفاصيل القالب" (قراءة فقط)
 * - "تعديل القالب" ➜ صفحة /templates/edit-template/<id> فيها "إرسال للمراجعة"
 * - السلة الحمرا ➜ نافذة تأكيد "حذف القالب" ➜ "تأكيد الحذف"
 */
public class TemplatesListPage extends BasePage {

    // ============= Locators =============
    public final Loc templatesLink;        // القوالب (السيدبار)
    public final Loc searchInput;          // البحث باسم القالب...
    public final Loc previewDialog;        // تفاصيل القالب
    public final Loc deleteDialog;         // حذف القالب
    public final Loc confirmDeleteButton;  // تأكيد الحذف

    // حقول صفحة التعديل (نفس ids صفحة الإنشاء)
    public final Loc headerInput;
    public final Loc bodyTextarea;
    public final Loc footerInput;
    public final Loc submitButton;

    public TemplatesListPage(Page page) {
        super(page);
        this.templatesLink = page.getByRole("tab", "القوالب");
        this.searchInput = page.locator("input[placeholder^='البحث باسم القالب']");
        this.previewDialog = page.getByRole("dialog", "تفاصيل القالب");
        this.deleteDialog = page.getByRole("dialog", "حذف القالب");
        this.confirmDeleteButton = deleteDialog.getByRole("button", "تأكيد الحذف");

        this.headerInput = page.locator("#header_text-input");
        this.bodyTextarea = page.locator("#content-textarea");
        this.footerInput = page.locator("#footer_text-input");
        this.submitButton = page.getByRole("button", "إرسال للمراجعة");
    }

    /** كارت القالب باسمه (أقرب div حوالين الاسم فيه زرار "معاينة القالب") */
    public Loc card(String name) {
        return page.locator("xpath=//h3[normalize-space(text())='" + name + "']/ancestor::div[.//button[contains(normalize-space(),'معاينة القالب')]][1]");
    }

    public Loc previewButton(String name) {
        return card(name).getByRole("button", "معاينة القالب");
    }

    public Loc editLink(String name) {
        return card(name).getByRole("link", "تعديل القالب");
    }

    /** السلة الحمرا: الزرار الوحيد اللي من غير نص (غير السويتش) في الكارت */
    public Loc deleteButton(String name) {
        return card(name).locator("xpath=.//button[not(@role='switch')][not(normalize-space())]");
    }

    // ============= Navigation =============

    /** يضغط "القوالب" في السيدبار ويستنى مربع البحث */
    public void openFromSidebar() {
        templatesLink.shouldBeVisible(45000);
        Waits.toPass(60000, () -> {
            templatesLink.click();
            searchInput.shouldBeVisible(8000);
        });
        page.waitForNetworkIdle();
    }

    // ============= Search =============

    public void search(String text) {
        searchInput.fill(text);
        page.waitForNetworkIdle();
        System.out.println("🔎 Search \"" + text + "\"");
    }

    /** يدوّر على القالب باسمه (يعيد البحث لو لسه ما ظهرش) ويستنى الكارت */
    public void findTemplate(String name) {
        Waits.toPass(60000, () -> {
            search(name);
            card(name).shouldBeVisible(5000);
        });
    }

    // ============= Preview =============

    /** معاينة القالب ➜ نافذة التفاصيل (قراءة فقط) */
    public void openPreview(String name) {
        previewButton(name).click();
        previewDialog.shouldBeVisible(15000);
        System.out.println("👁️ Preview [" + name + "]");
    }

    public void closePreview() {
        page.press(Keys.ESCAPE);
        previewDialog.shouldBeHidden(10000);
    }

    // ============= Edit =============

    /** تعديل القالب ➜ صفحة التعديل */
    public void openEdit(String name) {
        editLink(name).click();
        page.waitForURL(Pattern.compile("/templates/edit-template/\\d+"), 30000);
        bodyTextarea.shouldBeVisible(30000);
        System.out.println("✏️ Edit [" + name + "]");
    }

    /** يعدّل الهيدر / المحتوى / الفوتر (اللي مش null بس) */
    public void editFields(String header, String body, String footer) {
        if (header != null) headerInput.fill(header);
        if (body != null) bodyTextarea.fill(body);
        if (footer != null) footerInput.fill(footer);
    }

    /** إرسال للمراجعة */
    public void submitForReview() {
        submitButton.shouldBeEnabled(10000);
        submitButton.click();
    }

    // ============= Delete =============

    /** السلة الحمرا ➜ نافذة التأكيد (من غير ما يأكّد) */
    public void clickDelete(String name) {
        deleteButton(name).click();
        deleteDialog.shouldBeVisible(10000);
    }

    /** السلة ➜ تأكيد الحذف */
    public void deleteTemplate(String name) {
        clickDelete(name);
        confirmDeleteButton.click();
        deleteDialog.shouldBeHidden(30000);
        System.out.println("🗑️ Deleted [" + name + "]");
    }
}
