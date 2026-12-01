package com.sallamat.pages;

import com.sallamat.core.ApiResponse;
import com.sallamat.core.Loc;
import com.sallamat.core.Page;

import java.util.List;
import java.util.regex.Pattern;

public class SettingsPage extends BasePage {
    //============= variables =============
    public final String url = "https://demo.sallamaat.com/settings";

    //============= locators ==============
    public final Loc settingsTab;            // الإعدادات (التاب اللي فوق)
    public final Loc changePasswordButton;   // تغيير كلمة السر
    public final Loc changePasswordDialog;   // بوب أب "تغيير كلمة السر"
    public final Loc oldPasswordInput;       // كلمة المرور الحالية
    public final Loc newPasswordInput;       // كلمة المرور الجديدة
    public final Loc confirmPasswordInput;   // تأكيد كلمة المرور
    public final Loc confirmButton;          // تأكيد
    public final Loc cancelButton;           // إلغاء

    //============= constructor ===========
    public SettingsPage(Page page) {
        super(page);
        this.settingsTab = page.locator("//a[contains(.,'الإعدادات')]").first();
        this.changePasswordButton = page.getByRole("button", "تغيير كلمة السر");
        this.changePasswordDialog = page.getByRole("dialog", "تغيير كلمة السر");
        this.oldPasswordInput = changePasswordDialog.locator("//input[@id='old_password-password']");
        this.newPasswordInput = changePasswordDialog.locator("//input[@id='password-password']");
        this.confirmPasswordInput = changePasswordDialog.locator("//input[@id='password_confirmation-password']");
        this.confirmButton = changePasswordDialog.getByRole("button", "تأكيد", true);
        this.cancelButton = changePasswordDialog.getByRole("button", "إلغاء", true);
    }

    //============= actions ===============
    public void navigate() {
        page.navigate(url);
        changePasswordButton.shouldBeVisible(15000);
    }

    /** فتح بوب أب تغيير كلمة السر */
    public void openChangePasswordDialog() {
        changePasswordButton.shouldBeVisible(15000);
        changePasswordButton.click();
        changePasswordDialog.shouldBeVisible(15000);
    }

    /** ملء الحقول التلاتة (اللي بيتبعت null بيتساب فاضي) */
    public void fillChangePasswordForm(String oldPassword, String newPassword, String confirmPassword) {
        if (oldPassword != null) oldPasswordInput.fill(oldPassword);
        if (newPassword != null) newPasswordInput.fill(newPassword);
        if (confirmPassword != null) confirmPasswordInput.fill(confirmPassword);
    }

    public void clickConfirm() {
        confirmButton.shouldBeEnabled(15000);
        confirmButton.click();
    }

    public void clickCancel() {
        cancelButton.click();
    }

    /**
     * Flow كامل: تغيير كلمة السر ➜ بوب أب ➜ الحالية + الجديدة + التأكيد ➜ تأكيد
     * بيرجع الـ Response بتاع الـ API عشان التيست يتأكد من الـ status
     */
    public ApiResponse changePassword(String oldPassword, String newPassword, String confirmPassword) {
        openChangePasswordDialog();
        fillChangePasswordForm(oldPassword, newPassword, confirmPassword);
        Pattern password = Pattern.compile("password", Pattern.CASE_INSENSITIVE);
        Page.ResponseWaiter waiter = page.expectResponse(
                r -> password.matcher(r.url()).find() && !List.of("GET", "HEAD", "OPTIONS").contains(r.method()),
                15000, "change password API");
        clickConfirm();
        return waiter.get();
    }

    public ApiResponse changePassword(String oldPassword, String newPassword) {
        return changePassword(oldPassword, newPassword, newPassword);
    }

    //============= assertions ============
    public void expectDialogClosed() {
        changePasswordDialog.shouldBeHidden(15000);
    }

    public void expectDialogStillOpen() {
        changePasswordDialog.shouldBeVisible();
    }

    /** الحقل عليه خطأ validation (aria-invalid="true") */
    public void expectFieldInvalid(Loc input) {
        input.shouldHaveAttribute("aria-invalid", "true", 10000);
    }
}
