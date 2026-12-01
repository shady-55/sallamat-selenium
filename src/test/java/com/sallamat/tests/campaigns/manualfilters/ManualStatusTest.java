package com.sallamat.tests.campaigns.manualfilters;

import com.sallamat.base.ManualListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.pages.ManualCampaignsListPage.COLUMN;
import com.sallamat.utils.TestUtils;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.List;

import static org.testng.Assert.assertEquals;

// ============================================================
//  الحملات اليدوية – فلتر "الحالة"  – manual-filters/02-status.spec.ts
//  تيست لكل حالة: كل الصفوف اللي بتظهر لازم حالتها = الحالة المختارة
// ============================================================
public class ManualStatusTest extends ManualListTest {

    static final List<String> STATUSES = List.of("مسودة", "مكتملة", "جاري الارسال", "متوقفة", "فشل الارسال", "مجدولة", "مؤجلة", "قيد الانتظار");

    @Test(description = "status filter lists all expected options")
    public void statusFilterOptions() {
        assertEquals(manualList.getFilterOptions("الحالة"), STATUSES);
    }

    @DataProvider
    public Object[][] statuses() {
        return STATUSES.stream().map(s -> new Object[]{s}).toArray(Object[][]::new);
    }

    @Test(description = "status = ", dataProvider = "statuses")
    public void filterByStatus(String status) {
        ApiResponse res = manualList.selectFilter("الحالة", status);
        assertEquals(res.status(), 200);
        manualList.filterTrigger("الحالة").shouldContainText(status);

        manualList.printTable("Status = " + status);
        boolean hasRows = manualList.expectAllRows(COLUMN.STATUS, status);
        if (!hasRows) TestUtils.note("No campaigns with status \"" + status + "\"");
    }
}
