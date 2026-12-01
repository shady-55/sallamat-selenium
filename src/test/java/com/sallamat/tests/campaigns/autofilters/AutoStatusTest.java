package com.sallamat.tests.campaigns.autofilters;

import com.fasterxml.jackson.databind.JsonNode;
import com.sallamat.base.AutoListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Json;
import com.sallamat.pages.AutoCampaignsListPage;
import com.sallamat.pages.AutoCampaignsListPage.StatusInfo;
import com.sallamat.utils.TestUtils;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;

import static com.sallamat.pages.CampaignsListPage.campaignsFrom;
import static org.testng.Assert.assertEquals;

// ============================================================
//  الحملات التلقائية – فلتر "الحالة"  – auto-filters/02-status.spec.ts
//  عمود الحالة في الجدول عبارة عن زرار:
//    مفعلة ➜ "إيقاف"   |   غير مفعلة / متوقفة ➜ "تشغيل"
//  فبنتأكد من الحالة الحقيقية من الـ API (status) + نص الزرار في الجدول
// ============================================================
public class AutoStatusTest extends AutoListTest {

    @Test(description = "status filter lists all expected options")
    public void statusFilterOptions() {
        assertEquals(autoList.getFilterOptions("الحالة"), new ArrayList<>(AutoCampaignsListPage.STATUS.keySet()));
    }

    @DataProvider
    public Object[][] statuses() {
        return AutoCampaignsListPage.STATUS.keySet().stream().map(s -> new Object[]{s}).toArray(Object[][]::new);
    }

    @Test(description = "status = ", dataProvider = "statuses")
    public void filterByStatus(String status) {
        StatusInfo info = AutoCampaignsListPage.STATUS.get(status);

        ApiResponse res = autoList.selectFilter("الحالة", status);
        assertEquals(res.status(), 200);
        autoList.filterTrigger("الحالة").shouldContainText(status);

        // الـ API: كل الحملات حالتها = الحالة المختارة
        for (JsonNode c : campaignsFrom(res)) {
            assertEquals(Json.text(c, "status"), info.api(), "\"" + Json.text(c, "name") + "\" has status \"" + Json.text(c, "status") + "\"");
        }

        // الجدول: كل الصفوف عليها نفس الزرار
        autoList.printTable("Status = " + status + " (" + info.api() + ")");
        boolean hasRows = autoList.expectAllRows(AutoCampaignsListPage.COLUMN.STATUS, info.button());
        if (!hasRows) TestUtils.note("No campaigns with status \"" + status + "\"");
    }
}
