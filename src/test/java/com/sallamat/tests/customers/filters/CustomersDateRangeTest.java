package com.sallamat.tests.customers.filters;

import com.fasterxml.jackson.databind.JsonNode;
import com.sallamat.base.CustomersListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Json;
import com.sallamat.core.Page;
import com.sallamat.pages.CustomersListPage;
import com.sallamat.pages.CustomersListPage.COLUMN;
import com.sallamat.utils.TestUtils;
import org.testng.annotations.Test;

import java.util.List;

import static com.sallamat.pages.CustomersListPage.customersFrom;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

// ============================================================
//  العملاء – فلتر "تاريخ آخر تعديل"  – customers/filters/03-date-range.spec.ts
//  الـ API: filter[updated_at][from] / filter[updated_at][to]
// ============================================================
public class CustomersDateRangeTest extends CustomersListTest {

    private static String day(String s) {
        return s.substring(0, Math.min(10, s.length()));
    }

    @Test(description = "date range from the 1st of this month until today")
    public void dateRangeThisMonth() {
        String from = TestUtils.firstOfMonth();
        String to = TestUtils.today();

        ApiResponse res = customersList.selectDateRange(from, to);
        assertEquals(res.status(), 200);
        String url = CustomersListPage.decodeUrl(res.url());
        assertTrue(url.contains("filter[updated_at][from]=" + from), url);
        assertTrue(url.contains("filter[updated_at][to]=" + to), url);
        customersList.filterTrigger("تاريخ آخر تعديل").shouldContainText(from + " - " + to);

        customersList.printTable("Updated " + from + " ➜ " + to);
        for (JsonNode c : customersFrom(res)) {
            String d = day(Json.text(c, "updated_at"));
            assertTrue(d.compareTo(from) >= 0 && d.compareTo(to) <= 0,
                    "Customer #" + Json.text(c, "id") + " updated_at " + Json.text(c, "updated_at") + " is outside " + from + " ➜ " + to);
        }
        for (String d : customersList.getColumnValues(COLUMN.UPDATED_AT)) {
            String dd = day(d);
            assertTrue(dd.compareTo(from) >= 0 && dd.compareTo(to) <= 0, "Row date " + d + " is outside " + from + " ➜ " + to);
        }
    }

    @Test(description = "a single day shows only customers updated that day")
    public void singleDay() {
        // ناخد تاريخ آخر تعديل لأول عميل في الجدول ونفلتر بيه
        List<String> dates = customersList.getColumnValues(COLUMN.UPDATED_AT);
        assertFalse(dates.isEmpty(), "Table has no dates");
        String day = day(dates.get(0));
        assertTrue(day.matches("\\d{4}-\\d{2}-\\d{2}"), "Table has no dates: " + day);

        // اليوم ده لازم يكون في الشهر المعروض في الكاليندر (الشهر الحالي)
        TestUtils.skipIf(!day.substring(0, 7).equals(TestUtils.today().substring(0, 7)),
                "Latest customer date " + day + " is not in the current month");

        // أول ضغطة على يوم = من/إلى نفس اليوم
        customersList.openFilter("تاريخ آخر تعديل");
        Page.ResponseWaiter res = customersList.waitForListApi("filter[updated_at][from]=" + day + "&filter[updated_at][to]=" + day);
        customersList.openPopover.locator("td[data-day='" + day + "'] button").click();
        ApiResponse response = res.get();
        customersList.closeFilter();

        assertEquals(response.status(), 200);
        List<JsonNode> customers = customersFrom(response);
        assertTrue(customers.size() > 0);
        for (JsonNode c : customers) {
            assertEquals(day(Json.text(c, "updated_at")), day, "Customer #" + Json.text(c, "id"));
        }
        customersList.printTable("Updated on " + day);
    }
}
