package com.sallamat.tests.campaigns.autofilters;

import com.sallamat.base.AutoListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.pages.AutoCampaignsListPage;
import com.sallamat.utils.TestUtils;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;

// ============================================================
//  الحملات التلقائية – فلتر "حالة القالب"  – auto-filters/04-template-status.spec.ts
//  (لاحظ: "متوقف مؤقتاً" هنا بالتنوين – في الحملات اليدوية من غير تنوين)
// ============================================================
public class AutoTemplateStatusTest extends AutoListTest {

    @Test(description = "template status filter lists all expected options")
    public void templateStatusOptions() {
        assertEquals(autoList.getFilterOptions("حالة القالب"), AutoCampaignsListPage.TEMPLATE_STATUSES);
    }

    @DataProvider
    public Object[][] templateStatuses() {
        return AutoCampaignsListPage.TEMPLATE_STATUSES.stream().map(s -> new Object[]{s}).toArray(Object[][]::new);
    }

    @Test(description = "template status = ", dataProvider = "templateStatuses")
    public void filterByTemplateStatus(String status) {
        ApiResponse res = autoList.selectFilter("حالة القالب", status);
        assertEquals(res.status(), 200);
        autoList.filterTrigger("حالة القالب").shouldContainText(status);

        autoList.printTable("Template status = " + status);
        boolean hasRows = autoList.expectAllRows(AutoCampaignsListPage.COLUMN.TEMPLATE_STATUS, status);
        if (!hasRows) TestUtils.note("No campaigns with template status \"" + status + "\"");
    }
}
