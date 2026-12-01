package com.sallamat.base;

import com.sallamat.pages.ManualCampaignsListPage;
import org.testng.annotations.BeforeMethod;

import java.util.regex.Pattern;

/**
 * بديل fixture "manualList" (campaignsList.fixture.ts):
 * - نفس الـ session (login مرة واحدة للكلاس)
 * - فتح صفحة الحملات اليدوية من غير فلاتر قبل كل تيست
 * - طباعة API القائمة في التيرمنال – نتيجة أكشن التيست بس، مش تحميل الصفحة
 */
public abstract class ManualListTest extends SharedSessionTest {

    protected ManualCampaignsListPage manualList;

    @BeforeMethod(alwaysRun = true)
    public void openManualList() {
        manualList = new ManualCampaignsListPage(page);
        manualList.open();
        // اللوجينج بيبدأ بعد فتح الصفحة ➜ بيتطبع بس نتيجة الأكشن (فلتر / بحث / ترتيب)
        manualList.enableApiLogging(Pattern.compile(Pattern.quote(manualList.config.api())), false);
    }
}
