package com.sallamat.base;

import com.sallamat.pages.AdsListPage;
import com.sallamat.pages.CustomersListPage;
import org.testng.annotations.BeforeMethod;

import java.util.regex.Pattern;

/**
 * بديل fixture "adsList" (adsList.fixture.ts):
 * - نفس الـ session (login مرة واحدة للكلاس)
 * - فتح أي صفحة داخلية ➜ الضغط على "صندوق الإعلان" في السيدبار ➜ التيست
 * - طباعة API الإعلانات في التيرمنال
 */
public abstract class AdsListTest extends SharedSessionTest {

    protected AdsListPage adsList;

    @BeforeMethod(alwaysRun = true)
    public void openAdsList() {
        // 1) صفحة داخلية (اليوزر داخل بالفعل)
        page.navigate(CustomersListPage.URL);
        // 2) الضغط على تاب الإعلانات
        adsList = new AdsListPage(page);
        adsList.openFromSidebar();
        adsList.enableApiLogging(Pattern.compile("advert|announce|/ads?(/|\\?|$)", Pattern.CASE_INSENSITIVE), false);
    }
}
