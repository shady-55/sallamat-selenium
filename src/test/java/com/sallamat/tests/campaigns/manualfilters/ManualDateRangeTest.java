package com.sallamat.tests.campaigns.manualfilters;

import com.sallamat.base.ManualListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.pages.ManualCampaignsListPage.COLUMN;
import com.sallamat.utils.TestUtils;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

// ============================================================
//  الحملات اليدوية – فلتر "نطاق التاريخ"  – manual-filters/06-date-range.spec.ts
//  من أول الشهر الحالي لحد النهارده
// ============================================================
public class ManualDateRangeTest extends ManualListTest {

    @Test(description = "date range from the 1st of this month until today")
    public void dateRangeThisMonth() {
        String from = TestUtils.firstOfMonth();
        String to = TestUtils.today();

        ApiResponse res = manualList.selectDateRange(from, to);
        assertEquals(res.status(), 200);
        String url = res.decodedUrl();
        assertTrue(url.contains("filter[date][from]=" + from), url);
        assertTrue(url.contains("filter[date][to]=" + to), url);
        manualList.filterTrigger("نطاق التاريخ").shouldContainText(from + " - " + to);

        manualList.printTable("Date " + from + " ➜ " + to);
        for (String d : manualList.getColumnValues(COLUMN.SEND_DATE)) {
            String day = d.substring(0, Math.min(10, d.length()));
            assertTrue(day.compareTo(from) >= 0 && day.compareTo(to) <= 0, "Row date " + d + " is outside " + from + " ➜ " + to);
        }
    }
}
