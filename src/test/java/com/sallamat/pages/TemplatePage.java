package com.sallamat.pages;

import com.sallamat.core.Loc;
import com.sallamat.core.Page;
import com.sallamat.core.Waits;

import java.nio.file.Path;

public class TemplatePage extends BasePage {

    public enum AttachmentType { IMAGE, FILE, VIDEO, NONE }

    /** بيانات القالب اللي اتعمل */
    public record Created(String name, String header, String body, String footer, AttachmentType type) {}

    // ============= Locators =============
    public final Loc templatesLink;          // القوالب (السيدبار)
    public final Loc createTemplateButton;   // إنشاء قالب جديد
    public final Loc templateNameInput;
    public final Loc messageBodyTextarea;    // نص الرسالة (content-textarea)
    public final Loc headerTextInput;        // نص الهيدر (يظهر بعد اختيار "نص")
    public final Loc footerTextInput;
    public final Loc toggle;                 // التوجل (التفعيل التلقائي) – value='on'
    public final Loc textButton;             // نص
    public final Loc imageButton;            // صورة
    public final Loc videoButton;            // فيديو
    public final Loc fileButton;             // ملف
    public final Loc fileInput;              // <input type="file"> المخفي
    public final Loc submitButton;           // إرسال للمراجعة

    // ============= Constructor =============
    public TemplatePage(Page page) {
        super(page);
        this.templatesLink = page.getByRole("tab", "القوالب");
        this.createTemplateButton = page.locator("//span[@class='text-sm font-semibold']");
        this.templateNameInput = page.locator("//input[@id='name-input']");
        this.messageBodyTextarea = page.locator("//textarea[@id='content-textarea']");
        this.headerTextInput = page.locator("//input[@id='header_text-input']");
        this.footerTextInput = page.locator("//input[@id='footer_text-input']");
        this.toggle = page.locator("//button[@value='on']").first();
        // أزرار نوع المرفق بالترتيب الظاهر في الصفحة (RTL): نص | صورة | فيديو | ملف
        this.textButton = page.locator("//button[normalize-space(text())='نص']");
        this.imageButton = page.locator("//button[contains(text(),'صورة')]");
        this.videoButton = page.locator("//button[contains(text(),'فيديو')]");
        this.fileButton = page.locator("//button[normalize-space(text())='ملف']");
        this.fileInput = page.locator("input[type='file']");
        this.submitButton = page.locator("//button[contains(normalize-space(.),'إرسال للمراجعة')]");
    }

    // ============= Actions =============

    /** التنقل لصفحة القوالب */
    public void openTemplates() {
        templatesLink.shouldBeVisible(45000);
        // الكليك ممكن يضيع لو حصل قبل ما الصفحة تتهيأ (hydration) ➜ نعيده لحد ما صفحة القوالب تظهر
        Waits.toPass(60000, () -> {
            templatesLink.click();
            createTemplateButton.shouldBeVisible(8000);
        });
    }

    public void clickCreateTemplate() {
        createTemplateButton.shouldBeVisible(15000);
        createTemplateButton.click();
    }

    public void fillTemplateName(String name) {
        templateNameInput.shouldBeVisible(15000);
        templateNameInput.fill(name);
    }

    public void fillHeaderText(String header) {
        headerTextInput.shouldBeVisible(10000);
        headerTextInput.fill(header);
        headerTextInput.shouldHaveValue(header);
    }

    public void fillFooterText(String footer) {
        footerTextInput.shouldBeVisible(10000);
        footerTextInput.fill(footer);
    }

    public void fillMessageBody(String body) {
        messageBodyTextarea.shouldBeVisible(10000);
        messageBodyTextarea.fill(body);
        messageBodyTextarea.shouldHaveValue(body);
    }

    /** تفعيل التوجل – لو متفعّل بالفعل (aria-checked=true أو data-state=checked) ما بنضغطش تاني */
    public void activateToggle() {
        toggle.shouldBeVisible(10000);
        boolean isAlreadyOn = "true".equals(toggle.getAttribute("aria-checked")) || "checked".equals(toggle.getAttribute("data-state"));
        if (!isAlreadyOn) toggle.click();
    }

    /** اختيار نوع المرفق + رفع الملف لو موجود */
    public void selectAttachmentType(AttachmentType type, Path filePath) {
        Loc button = switch (type) {
            case NONE -> textButton;
            case IMAGE -> imageButton;
            case VIDEO -> videoButton;
            case FILE -> fileButton;
        };
        button.shouldBeVisible(10000);
        button.click();
        if (type == AttachmentType.NONE) return;   // بدون رفع ملف
        if (filePath != null) uploadFile(filePath);
    }

    /** رفع ملف عبر الـ <input type="file"> المخفي */
    public void uploadFile(Path filePath) {
        fileInput.setInputFiles(filePath.toAbsolutePath());
    }

    /** إرسال للمراجعة */
    public void submitTemplate() {
        submitButton.shouldBeVisible(10000);
        submitButton.shouldBeEnabled();
        submitButton.click();
    }

    /**
     * Flow كامل:
     * فتح القوالب ➜ إنشاء ➜ كتابة الاسم ➜ تفعيل التوجل ➜
     * اختيار نوع المرفق ➜ رفع الملف (لو موجود) ➜ كتابة المحتوى ➜ كتابة الفوتر
     * (اللي بيتبعت null بياخد القيمة الافتراضية)
     */
    public Created createTemplate(AttachmentType type, Path filePath, String name, String header, String body, String footer) {
        if (name == null) name = "Auto Template " + System.currentTimeMillis() + "_" + (int) (Math.random() * 9999);
        if (header == null) header = "Automated Header";
        if (body == null) body = "Automated template content";
        if (footer == null) footer = "Automated footer";

        openTemplates();
        clickCreateTemplate();
        fillTemplateName(name);

        // تفعيل التوجل قبل اختيار نوع المرفق
        activateToggle();

        // اختيار النوع + رفع الملف
        selectAttachmentType(type, filePath);

        // في حالة "نص" لازم نملى حقل الهيدر قبل الإرسال
        if (type == AttachmentType.NONE) fillHeaderText(header);

        fillMessageBody(body);
        fillFooterText(footer);

        return new Created(name, header, body, footer, type);
    }

    // ============= Assertions =============

    public void expectTemplateNameVisible() {
        templateNameInput.shouldBeVisible();
    }

    public void expectSubmitVisible() {
        submitButton.shouldBeVisible(10000);
    }
}
