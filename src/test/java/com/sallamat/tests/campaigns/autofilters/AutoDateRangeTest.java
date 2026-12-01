package com.sallamat.tests.campaigns.autofilters;

import com.sallamat.base.AutoListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.pages.AutoCampaignsListPage;
import com.sallamat.utils.TestUtils;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

// ============================================================
//  الحملات التلقائية – فلتر "نطاق التاريخ"  – auto-filters/05-date-range.spec.ts
//  من أول الشهر الحالي لحد النهارده – على عمود "تاريخ الإنشاء"
// ============================================================
public class AutoDateRangeTest extends AutoListTest {

    @Test(description = "date range from the 1st of this month until today")
    public void dateRangeThisMonth() {
        String from = TestUtils.firstOfMonth();
        String to = TestUtils.today();

        ApiResponse res = autoList.selectDateRange(from, to);
        assertEquals(res.status(), 200);
        String url = res.decodedUrl();
        assertTrue(url.contains("filter[date][from]=" + from), url);
        assertTrue(url.contains("filter[date][to]=" + to), url);
        autoList.filterTrigger("نطاق التاريخ").shouldContainText(from + " - " + to);

        autoList.printTable("Date " + from + " ➜ " + to);
        for (String d : autoList.getColumnValues(AutoCampaignsListPage.COLUMN.CREATED_AT)) {
            String day = d.substring(0, Math.min(10, d.length()));
            assertTrue(day.compareTo(from) >= 0 && day.compareTo(to) <= 0, "Row date " + d + " is outside " + from + " ➜ " + to);
        }
    }
}
