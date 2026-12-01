package com.sallamat.tests.settings;

import com.sallamat.core.ApiResponse;
import com.sallamat.core.Loc;
import com.sallamat.core.TestData;
import org.testng.annotations.Test;

import static org.testng.Assert.assertTrue;

// ============================================================
//  تغيير كلمة السر – تغيير ناجح  – change-password/01-change-password.spec.ts
//  Flow: تسجيل دخول ➜ الإعدادات ➜ تغيير كلمة السر ➜
//        الحالية (من testdata.json) + الجديدة + التأكيد ➜ تأكيد ➜ نجاح
//
//  ⚠️ بيغيّر باسوورد الأكونت فعلًا ➜ وفي الآخر بيرجّعه للقديم عشان باقي التستات تفضل شغالة
// ============================================================
public class ChangePasswordTest extends SettingsTestBase {

    private final String originalPassword = TestData.validUser().password();
    // باسوورد جديد كل رن (حروف كبيرة + صغيرة + رقم + رمز)
    private final String newPassword = "Qa@Temp" + String.valueOf(System.currentTimeMillis()).substring(7);

    private static void step(int n, String title) {
        System.out.println("\n══════════ الخطوة " + n + "/3: " + title + " ══════════");
    }

    @Test(description = "Change password successfully")
    public void changePasswordSuccessfully() {
        // 1) تغيير الباسوورد: القديم ➜ الجديد
        step(1, "تغيير الباسوورد (القديم ➜ الجديد)");
        ApiResponse response = settingsPage.changePassword(originalPassword, newPassword);
        assertTrue(response.status() < 400, "تغيير كلمة السر فشل – status " + response.status());
        settingsPage.expectDialogClosed();
        System.out.println("✅ الباسوورد اتغيّر بنجاح (" + response.status() + ")");

        // 2) الموقع بيقفل الـ session بعد التغيير ➜ لوجين بالباسوورد الجديد
        //    (الـ 401 "غير مصرح" هنا متوقعة ➜ مش بنطبعها)
        step(2, "لوجين بالباسوورد الجديد");
        settingsPage.muteApiLogging();
        loginPage.navigate();
        boolean sessionClosed;
        try {
            loginPage.emailInput.waitFor(Loc.State.VISIBLE, 8000);
            sessionClosed = true;
        } catch (AssertionError e) {
            sessionClosed = false;
        }
        if (sessionClosed) {
            loginPage.login(TestData.validUser().email(), newPassword);
            loginPage.expectLoggedIn();
            System.out.println("✅ الـ session اتقفلت بعد التغيير (متوقع) ➜ اللوجين بالباسوورد الجديد نجح");
        } else {
            System.out.println("ℹ️  الـ session لسه شغالة بعد التغيير");
        }
        settingsPage.navigate();
        settingsPage.unmuteApiLogging();

        // 3) رجوع الباسوورد القديم عشان باقي التستات تفضل شغالة
        step(3, "رجوع الباسوورد القديم (الجديد ➜ القديم)");
        ApiResponse revert = settingsPage.changePassword(newPassword, originalPassword);
        assertTrue(revert.status() < 400, "⚠️ رجوع الباسوورد القديم فشل – الباسوورد الحالي: " + newPassword);
        settingsPage.expectDialogClosed();
        System.out.println("🔐 الباسوورد رجع للقديم (" + revert.status() + ")\n");
    }
}
