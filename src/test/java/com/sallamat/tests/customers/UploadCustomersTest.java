package com.sallamat.tests.customers;

import com.sallamat.base.BaseTest;
import com.sallamat.core.TestData;
import com.sallamat.pages.CustomersPage;
import com.sallamat.pages.LoginPage;
import com.sallamat.utils.ConsoleTable;
import com.sallamat.utils.ExcelHelper;
import com.sallamat.utils.ExcelHelper.CustomerRow;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.nio.file.Path;
import java.util.List;

// ============================================================
//  رفع بيانات العملاء يدويًا (Excel)  – uploadCustomers.spec.ts
//  Flow: تسجيل دخول ➜ العملاء ➜ رفع البيانات يدويًا ➜ اضغط للتنزيل ➜
//        ملى الملف بالداتا ➜ رفع الملف ➜ تأكيد ➜ التأكد إن العملاء ظهروا
// ============================================================
public class UploadCustomersTest extends BaseTest {

    private CustomersPage customersPage;

    @BeforeMethod
    public void login() {
        LoginPage loginPage = new LoginPage(page);
        customersPage = new CustomersPage(page);

        // طباعة الـ APIs: تحميل القالب ➜ رفع الملف ➜ العملاء الجدد بس من قائمة العملاء
        customersPage.enableApiLogging();

        loginPage.navigate();
        loginPage.login(TestData.validUser().email(), TestData.validUser().password());
        loginPage.expectLoggedIn();
    }

    @Test(description = "Upload customers Excel file successfully")
    public void uploadCustomersExcel() {
        // 1) العملاء ➜ رفع البيانات يدويًا
        customersPage.openCustomers();
        customersPage.clickManualUpload();

        // 2) اضغط للتنزيل ➜ ملف الإكسل الفاضي
        Path templatePath = customersPage.downloadTemplate(outputDir());

        // 3) ملى الملف بالداتا
        List<CustomerRow> customers = ExcelHelper.generateCustomers(3);
        Path filledPath = outputDir().resolve("customers-filled-" + System.currentTimeMillis() + ".xlsx");
        ExcelHelper.FillResult result = ExcelHelper.fillCustomersTemplate(templatePath, filledPath, customers);

        System.out.println("\n📄 Excel headers: " + result.headers());
        System.out.println("📝 Data written to Excel:");
        ConsoleTable.print(result.rows());

        // 4) رفع الملف ➜ تأكيد
        customersPage.uploadFile(filledPath);
        customersPage.confirm();

        // 5) التأكد إن أول عميل ظهر في الجدول
        customersPage.expectCustomerVisible(customers.get(0).name());
    }
}
