package com.sallamat.tests.customers.filters;

import com.fasterxml.jackson.databind.JsonNode;
import com.sallamat.base.CustomersListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Json;
import com.sallamat.core.Waits;
import com.sallamat.pages.CustomersListPage;
import com.sallamat.utils.TestUtils;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.List;

import static com.sallamat.pages.CustomersListPage.customersFrom;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotEquals;

// ============================================================
//  العملاء – فلتر "العملاء" (نوع العميل / مصدره)  – customers/filters/02-customer-type.spec.ts
//  الـ API: filter[type]=<type>  (مثلًا "عملاء ملف إكسل" ➜ "استيراد العملاء")
//  تيست لكل اختيار: كل العملاء اللي راجعين لازم الـ type بتاعهم = قيمة الفلتر
// ============================================================
public class CustomerTypeTest extends CustomersListTest {

    static final List<String> TYPES = List.of("السلات المتروكة", "العملاء", "عملاء الإعلان", "عملاء ملف إكسل");

    @Test(description = "customer type filter defaults to \"الكل\" and lists all expected options")
    public void customerTypeOptions() {
        customersList.filterTrigger("العملاء").shouldContainText("الكل");
        assertEquals(customersList.getFilterOptions("العملاء"), TYPES);
    }

    @DataProvider
    public Object[][] types() {
        return TYPES.stream().map(t -> new Object[]{t}).toArray(Object[][]::new);
    }

    @Test(description = "customer type = ", dataProvider = "types")
    public void filterByType(String type) {
        ApiResponse res = customersList.selectFilter("العملاء", type, "filter[type]=");
        assertEquals(res.status(), 200);
        customersList.filterTrigger("العملاء").shouldContainText(type);

        // قيمة الفلتر اللي اتبعتت للـ API
        String apiType = res.queryParam("filter[type]") == null ? "" : res.queryParam("filter[type]");
        System.out.println("\"" + type + "\" ➜ filter[type] = \"" + apiType + "\"");
        assertNotEquals(apiType, "");
        Waits.poll("page URL has filter[type]", 10000, () -> CustomersListPage.decodeUrl(page.url()),
                u -> u.contains("filter[type]=" + apiType));

        List<JsonNode> customers = customersFrom(res);
        Waits.pollEquals("rows", customersList::getRowsCount, customers.size());
        customersList.printTable("Customer type = " + type);

        if (customers.isEmpty()) TestUtils.note("No customers of type \"" + type + "\"");
        for (JsonNode c : customers) {
            assertEquals(Json.text(c, "type"), apiType, "Customer #" + Json.text(c, "id") + " has type \"" + Json.text(c, "type") + "\"");
        }
    }
}
