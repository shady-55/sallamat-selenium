package com.sallamat.tests.campaigns.manualfilters;

import com.sallamat.base.ManualListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Json;
import com.sallamat.core.Waits;
import com.sallamat.pages.ManualCampaignsListPage.COLUMN;
import org.testng.annotations.Test;

import java.util.List;
import java.util.stream.Collectors;

import static com.sallamat.pages.CampaignsListPage.campaignsFrom;
import static com.sallamat.utils.TestUtils.sortedAsc;
import static com.sallamat.utils.TestUtils.sortedDesc;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

// ============================================================
//  الحملات اليدوية – "الترتيب الزمني"  – manual-filters/07-sorting.spec.ts
//  الترتيب بيتم على تاريخ الإنشاء (created_at) من الـ API
// ============================================================
public class ManualSortingTest extends ManualListTest {

    private static List<String> createdAt(ApiResponse res) {
        return campaignsFrom(res).stream().map(c -> Json.text(c, "created_at")).collect(Collectors.toList());
    }

    @Test(description = "oldest to newest sorts by created_at ascending")
    public void oldestToNewest() {
        ApiResponse res = manualList.selectFilter("الترتيب الزمني", "من الأقدم إلى الأحدث");
        assertEquals(res.status(), 200);
        assertTrue(res.decodedUrl().matches(".*sort=created_at.*"), res.decodedUrl());
        manualList.filterTrigger("الترتيب الزمني").shouldContainText("من الأقدم إلى الأحدث");

        List<String> dates = createdAt(res);
        System.out.println("created_at (asc): " + dates);
        assertTrue(dates.size() > 0);
        assertEquals(dates, sortedAsc(dates));
        manualList.printTable("Oldest ➜ Newest");
    }

    @Test(description = "newest to oldest is the default and sorts by created_at descending")
    public void newestToOldestIsDefault() {
        // الترتيب الافتراضي لما الصفحة تفتح
        manualList.filterTrigger("الترتيب الزمني").shouldContainText("من الأحدث إلى الأقدم");

        ApiResponse res = manualList.initialResponse;
        assertEquals(res.status(), 200);
        assertTrue(res.decodedUrl().matches(".*sort=-created_at.*"), res.decodedUrl());

        List<String> dates = createdAt(res);
        System.out.println("created_at (desc): " + dates);
        assertTrue(dates.size() > 0);
        assertEquals(dates, sortedDesc(dates));
        manualList.printTable("Newest ➜ Oldest");
    }

    @Test(description = "switching back to newest to oldest restores the original order")
    public void switchingBackRestoresOrder() {
        List<String> original = manualList.getColumnValues(COLUMN.NAME);

        manualList.selectFilter("الترتيب الزمني", "من الأقدم إلى الأحدث");
        Waits.pollNotEquals("names order", () -> manualList.getColumnValues(COLUMN.NAME), original);

        // الرجوع للأحدث: الصفحة بتستخدم الداتا المتخزنة (مفيش request جديد)
        manualList.openFilter("الترتيب الزمني");
        manualList.popoverOption("من الأحدث إلى الأقدم").click();
        manualList.closeFilter();

        manualList.filterTrigger("الترتيب الزمني").shouldContainText("من الأحدث إلى الأقدم");
        Waits.pollEquals("names order", () -> manualList.getColumnValues(COLUMN.NAME), original);
    }
}
