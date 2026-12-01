package com.sallamat.pages;

import com.sallamat.core.Loc;
import com.sallamat.core.Page;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class CustomersPage extends BasePage {

    // ============= Locators =============
    public final Loc customersLink;        // العملاء (التاب فوق)
    public final Loc manualUploadButton;   // رفع البيانات يدويًا
    public final Loc uploadDialog;         // البوب أب "رفع البيانات يدويًا"
    public final Loc downloadTemplateLink; // اضغط للتنزيل
    public final Loc uploadArea;           // اضغط لرفع ملف إكسل ...
    public final Loc fileInput;            // <input type="file"> جوه البوب أب
    public final Loc confirmButton;        // تأكيد
    public final Loc cancelButton;         // إلغاء

    // ============= Constructor =============
    public CustomersPage(Page page) {
        super(page);
        this.customersLink = page.locator("//p[normalize-space()='العملاء']").first();
        this.manualUploadButton = page.locator("//button[contains(normalize-space(.),'رفع البيانات')]").first();
        this.uploadDialog = page.locator("//*[@role='dialog'][.//*[contains(text(),'رفع البيانات')]]").first();
        this.downloadTemplateLink = page.locator("//*[contains(text(),'اضغط للتنزيل')]").first();
        this.uploadArea = page.locator("//*[contains(text(),'اضغط لرفع ملف')]").first();
        this.fileInput = page.locator("input[type='file']").first();
        this.confirmButton = page.locator("//button[normalize-space()='تأكيد']").first();
        this.cancelButton = page.locator("//button[normalize-space()='إلغاء']").first();
    }

    // ============= Actions =============

    /** فتح العملاء */
    public void openCustomers() {
        customersLink.shouldBeVisible(15000);
        customersLink.click();
        page.waitForNetworkIdle();
    }

    /** الضغط على رفع البيانات يدويًا */
    public void clickManualUpload() {
        manualUploadButton.shouldBeVisible(15000);
        manualUploadButton.click();
        downloadTemplateLink.shouldBeVisible(15000);
    }

    /** اضغط للتنزيل ➜ تنزيل ملف الإكسل وحفظه في saveDir. بيرجّع مسار الملف */
    public Path downloadTemplate(Path saveDir) {
        Path downloaded = page.waitForDownload(downloadTemplateLink::click, 30000);
        try {
            Files.createDirectories(saveDir);
            Path savePath = saveDir.resolve(downloaded.getFileName().toString());
            Files.copy(downloaded, savePath, StandardCopyOption.REPLACE_EXISTING);
            System.out.println("⬇️  Downloaded template: " + savePath);
            return savePath;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** رفع ملف الإكسل المتعبّي (Selenium مش بيدعم File Chooser ➜ على الـ input مباشرة) */
    public void uploadFile(Path filePath) {
        Path absolutePath = filePath.toAbsolutePath();
        fileInput.setInputFiles(absolutePath);
        rememberUpload(absolutePath);

        // اسم الملف بيظهر في البوب أب بعد الرفع
        try {
            page.getByText(absolutePath.getFileName().toString()).first().shouldBeVisible(10000);
        } catch (AssertionError e) {
            System.out.println("⚠️  اسم الملف ما ظهرش في البوب أب – راجع إن الرفع تم");
        }
        System.out.println("⬆️  Uploaded file: " + absolutePath);
    }

    /** تأكيد */
    public void confirm() {
        confirmButton.shouldBeEnabled(15000);
        confirmButton.click();
        page.waitForNetworkIdle();
    }

    // ============= Assertions =============

    /** التأكد إن العميل ظهر في الجدول */
    public void expectCustomerVisible(String name) {
        page.getByText(name).first().shouldBeVisible(20000);
    }
}
