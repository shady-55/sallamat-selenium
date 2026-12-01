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
//  الحملات اليدوية – فلتر "حالة القالب"  – manual-filters/04-template-status.spec.ts
// ============================================================
public class ManualTemplateStatusTest extends ManualListTest {

    static final List<String> TEMPLATE_STATUSES = List.of("معتمد", "قيد الانتظار", "متوقف مؤقتا", "مرفوض", "معطل");

    @Test(description = "template status filter lists all expected options")
    public void templateStatusOptions() {
        assertEquals(manualList.getFilterOptions("حالة القالب"), TEMPLATE_STATUSES);
    }

    @DataProvider
    public Object[][] templateStatuses() {
        return TEMPLATE_STATUSES.stream().map(s -> new Object[]{s}).toArray(Object[][]::new);
    }

    @Test(description = "template status = ", dataProvider = "templateStatuses")
    public void filterByTemplateStatus(String status) {
        ApiResponse res = manualList.selectFilter("حالة القالب", status);
        assertEquals(res.status(), 200);
        manualList.filterTrigger("حالة القالب").shouldContainText(status);

        manualList.printTable("Template status = " + status);
        boolean hasRows = manualList.expectAllRows(COLUMN.TEMPLATE_STATUS, status);
        if (!hasRows) TestUtils.note("No campaigns with template status \"" + status + "\"");
    }
}
