package com.sallamat.base;

import com.sallamat.pages.AutoCampaignsListPage;
import org.testng.annotations.BeforeMethod;

import java.util.regex.Pattern;

/**
 * بديل fixture "autoList" (campaignsList.fixture.ts):
 * - نفس الـ session (login مرة واحدة للكلاس)
 * - فتح صفحة الحملات التلقائية من غير فلاتر قبل كل تيست
 * - طباعة API القائمة في التيرمنال – نتيجة أكشن التيست بس
 */
public abstract class AutoListTest extends SharedSessionTest {

    protected AutoCampaignsListPage autoList;

    @BeforeMethod(alwaysRun = true)
    public void openAutoList() {
        autoList = new AutoCampaignsListPage(page);
        autoList.open();
        autoList.enableApiLogging(Pattern.compile(Pattern.quote(autoList.config.api())), false);
    }
}
