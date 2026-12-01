package com.sallamat.tests.settings;

import com.sallamat.core.ApiResponse;
import com.sallamat.core.TestData;
import org.testng.annotations.Test;

import static org.testng.Assert.assertTrue;

// ============================================================
//  تغيير كلمة السر – الحالات السلبية (من غير ما الباسوورد يتغيّر):
//    02-empty-fields / 03-mismatch-confirmation / 04-wrong-current-password / 05-cancel
// ============================================================
public class ChangePasswordValidationTest extends SettingsTestBase {

    private static final String NEW_PASSWORD = "Qa@Temp123456";

    // 02 – الحقول فاضية ➜ "هذا الحقل مطلوب" والبوب أب يفضل مفتوح
    @Test(description = "Empty fields show required validation")
    public void emptyFieldsShowRequired() {
        settingsPage.openChangePasswordDialog();
        settingsPage.clickConfirm();

        // الموقع بيعرض الخطأ على أول حقل فاضي بس (كلمة المرور الحالية)
        settingsPage.expectFieldInvalid(settingsPage.oldPasswordInput);
        settingsPage.changePasswordDialog.getByText("هذا الحقل مطلوب").first().shouldBeVisible();
        settingsPage.expectDialogStillOpen();
    }

    // 03 – التأكيد مش مطابق ➜ خطأ على حقل التأكيد والبوب أب يفضل مفتوح
    @Test(description = "Mismatched confirmation shows validation error")
    public void mismatchedConfirmation() {
        settingsPage.openChangePasswordDialog();
        settingsPage.fillChangePasswordForm(TestData.validUser().password(), NEW_PASSWORD, NEW_PASSWORD + "x");
        settingsPage.clickConfirm();

        settingsPage.expectFieldInvalid(settingsPage.confirmPasswordInput);
        settingsPage.expectDialogStillOpen();
    }

    // 04 – الباسوورد الحالي غلط ➜ السيرفر يرفض (422) والبوب أب يفضل مفتوح
    @Test(description = "Wrong current password is rejected")
    public void wrongCurrentPassword() {
        ApiResponse response = settingsPage.changePassword("Wrong@Pass999", NEW_PASSWORD);
        assertTrue(response.status() >= 400, "السيرفر قبل باسوورد حالي غلط! status " + response.status());
        settingsPage.expectDialogStillOpen();
    }

    // 05 – إلغاء ➜ البوب أب يتقفل ومفيش تغيير
    @Test(description = "Cancel closes the dialog without changes")
    public void cancelClosesDialog() {
        settingsPage.openChangePasswordDialog();
        settingsPage.fillChangePasswordForm(TestData.validUser().password(), NEW_PASSWORD, NEW_PASSWORD);
        settingsPage.clickCancel();

        settingsPage.expectDialogClosed();
    }
}
