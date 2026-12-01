package com.sallamat.base;

import com.sallamat.pages.CustomersListPage;
import org.testng.annotations.BeforeMethod;

import java.util.regex.Pattern;

/**
 * بديل fixture "customersList" (customersList.fixture.ts):
 * - نفس الـ session (login مرة واحدة للكلاس)
 * - فتح صفحة العملاء من غير فلاتر قبل كل تيست
 * - طباعة API العملاء في التيرمنال – نتيجة أكشن التيست بس
 */
public abstract class CustomersListTest extends SharedSessionTest {

    protected CustomersListPage customersList;

    @BeforeMethod(alwaysRun = true)
    public void openCustomersList() {
        customersList = new CustomersListPage(page);
        customersList.open();
        customersList.enableApiLogging(Pattern.compile("/api/customers\\?"), false);
    }
}
