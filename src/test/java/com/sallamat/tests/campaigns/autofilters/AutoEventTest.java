package com.sallamat.tests.campaigns.autofilters;

import com.fasterxml.jackson.databind.JsonNode;
import com.sallamat.base.AutoListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Json;
import com.sallamat.pages.AutoCampaignsListPage;
import com.sallamat.utils.TestUtils;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;

import static com.sallamat.pages.CampaignsListPage.campaignsFrom;
import static org.testng.Assert.assertEquals;

// ============================================================
//  الحملات التلقائية – فلتر "الحدث"  – auto-filters/03-event.spec.ts
//  تيست لكل حدث: كل الصفوف لازم الحدث بتاعها = الحدث المختار
// ============================================================
public class AutoEventTest extends AutoListTest {

    @Test(description = "event filter lists all expected options")
    public void eventFilterOptions() {
        List<String> expected = new ArrayList<>(AutoCampaignsListPage.EVENTS);
        expected.addAll(AutoCampaignsListPage.ORDER_STATUSES);
        List<String> options = autoList.getFilterOptions("الحدث");
        System.out.println("Event options: " + options);
        org.testng.Reporter.log("Event options: " + options);
        assertEquals(options, expected);
    }

    @DataProvider
    public Object[][] events() {
        return AutoCampaignsListPage.EVENTS.stream().map(e -> new Object[]{e}).toArray(Object[][]::new);
    }

    @Test(description = "event = ", dataProvider = "events")
    public void filterByEvent(String event) {
        ApiResponse res = autoList.selectFilter("الحدث", event);
        assertEquals(res.status(), 200);
        autoList.filterTrigger("الحدث").shouldContainText(event);

        // الـ API
        for (JsonNode c : campaignsFrom(res)) {
            assertEquals(Json.text(c, "event_name"), event, "\"" + Json.text(c, "name") + "\" has event \"" + Json.text(c, "event_name") + "\"");
        }

        // الجدول
        autoList.printTable("Event = " + event);
        boolean hasRows = autoList.expectAllRows(AutoCampaignsListPage.COLUMN.EVENT, event);
        if (!hasRows) TestUtils.note("No campaigns with event \"" + event + "\"");
    }
}
