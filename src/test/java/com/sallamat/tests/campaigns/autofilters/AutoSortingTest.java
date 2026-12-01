package com.sallamat.tests.campaigns.autofilters;

import com.sallamat.base.AutoListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Json;
import com.sallamat.core.Waits;
import org.testng.annotations.Test;

import java.util.List;
import java.util.stream.Collectors;

import static com.sallamat.pages.CampaignsListPage.campaignsFrom;
import static com.sallamat.utils.TestUtils.sortedAsc;
import static com.sallamat.utils.TestUtils.sortedDesc;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

// ============================================================
//  الحملات التلقائية – "الترتيب الزمني"  – auto-filters/06-sorting.spec.ts
//  الترتيب بيتم على تاريخ الإنشاء (created_at) من الـ API
// ============================================================
public class AutoSortingTest extends AutoListTest {

    private static List<String> createdAt(ApiResponse res) {
        return campaignsFrom(res).stream().map(c -> Json.text(c, "created_at")).collect(Collectors.toList());
    }

    @Test(description = "oldest to newest sorts by created_at ascending")
    public void oldestToNewest() {
        ApiResponse res = autoList.selectFilter("الترتيب الزمني", "من الأقدم إلى الأحدث");
        assertEquals(res.status(), 200);
        assertTrue(res.decodedUrl().matches(".*sort=created_at.*"), res.decodedUrl());
        autoList.filterTrigger("الترتيب الزمني").shouldContainText("من الأقدم إلى الأحدث");

        List<String> dates = createdAt(res);
        assertTrue(dates.size() > 0);
        assertEquals(dates, sortedAsc(dates));
        autoList.printTable("Oldest ➜ Newest");
    }

    @Test(description = "newest to oldest is the default and sorts by created_at descending")
    public void newestToOldestIsDefault() {
        autoList.filterTrigger("الترتيب الزمني").shouldContainText("من الأحدث إلى الأقدم");

        ApiResponse res = autoList.initialResponse;
        assertEquals(res.status(), 200);
        assertTrue(res.decodedUrl().matches(".*sort=-created_at.*"), res.decodedUrl());

        List<String> dates = createdAt(res);
        assertTrue(dates.size() > 0);
        assertEquals(dates, sortedDesc(dates));
        autoList.printTable("Newest ➜ Oldest");
    }

    @Test(description = "switching back to newest to oldest restores the original order")
    public void switchingBackRestoresOrder() {
        List<String> original = autoList.getNames();

        autoList.selectFilter("الترتيب الزمني", "من الأقدم إلى الأحدث");
        Waits.pollNotEquals("names order", autoList::getNames, original);

        // الرجوع للأحدث: الصفحة ممكن تستخدم الداتا المتخزنة (من غير request جديد)
        autoList.openFilter("الترتيب الزمني");
        autoList.popoverOption("من الأحدث إلى الأقدم").click();
        autoList.closeFilter();

        autoList.filterTrigger("الترتيب الزمني").shouldContainText("من الأحدث إلى الأقدم");
        Waits.pollEquals("names order", autoList::getNames, original);
    }
}
