package com.sallamat.tests.customers.filters;

import com.fasterxml.jackson.databind.JsonNode;
import com.sallamat.base.CustomersListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Json;
import com.sallamat.core.Waits;
import com.sallamat.pages.CustomersListPage;
import com.sallamat.pages.CustomersListPage.COLUMN;
import org.testng.annotations.Test;

import java.util.List;

import static com.sallamat.pages.CustomersListPage.customersFrom;
import static com.sallamat.pages.CustomersListPage.fullName;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

// ============================================================
//  العملاء – مربع البحث (ابحث باسم العميل أو رقم الهاتف)  – customers/filters/01-search.spec.ts
//  الـ API: filter[search]=<text>
// ============================================================
public class CustomersSearchTest extends CustomersListTest {

    private static String digits(String s) {
        return s.replaceAll("\\D", "");
    }

    @Test(description = "search by an existing customer name shows only matching customers")
    public void searchByName() {
        // ناخد اسم أول عميل في الجدول ونبحث بجزء منه
        List<String> names = customersList.getColumnValues(COLUMN.NAME);
        assertFalse(names.isEmpty() || names.get(0).isEmpty(), "Table has no customers to search for");
        String keyword = names.get(0).substring(0, Math.min(10, names.get(0).length())).trim();

        ApiResponse res = customersList.search(keyword);
        assertEquals(res.status(), 200);

        List<JsonNode> customers = customersFrom(res);
        assertTrue(customers.size() > 0);
        for (JsonNode c : customers) {
            assertTrue(fullName(c).toLowerCase().contains(keyword.toLowerCase()),
                    "Customer #" + Json.text(c, "id") + " does not match \"" + keyword + "\"");
        }

        Waits.pollEquals("rows", customersList::getRowsCount, customers.size());
        for (String name : customersList.getColumnValues(COLUMN.NAME)) {
            assertTrue(name.toLowerCase().contains(keyword.toLowerCase()), name);
        }
        customersList.printTable("Search \"" + keyword + "\"");
    }

    @Test(description = "search by an existing phone number shows that customer")
    public void searchByPhone() {
        // رقم الهاتف في الجدول بالشكل "+966 5xxxxxxxx" ➜ بنبحث بالرقم من غير كود الدولة
        List<String> phones = customersList.getColumnValues(COLUMN.PHONE);
        String first = phones.isEmpty() ? "" : phones.get(0);
        String[] parts = first.split(" ");
        String mobile = digits(parts[parts.length - 1]);
        assertFalse(mobile.isEmpty(), "Table has no phone numbers to search for");

        ApiResponse res = customersList.search(mobile);
        assertEquals(res.status(), 200);

        List<JsonNode> customers = customersFrom(res);
        assertTrue(customers.size() > 0);
        for (JsonNode c : customers) {
            assertTrue(Json.text(c, "mobile").contains(mobile), "Customer #" + Json.text(c, "id") + " phone does not match");
        }

        Waits.pollEquals("rows", customersList::getRowsCount, customers.size());
        for (String phone : customersList.getColumnValues(COLUMN.PHONE)) {
            assertTrue(digits(phone).contains(mobile), phone);
        }
        customersList.printTable("Search phone \"" + mobile + "\"");
    }

    @Test(description = "search text is kept in the page URL")
    public void searchKeptInUrl() {
        customersList.search("Auto");
        Waits.poll("URL contains filter[search]=Auto", 10000,
                () -> CustomersListPage.decodeUrl(page.url()), u -> u.contains("filter[search]=Auto"));
        customersList.searchInput.shouldHaveValue("Auto");
    }

    @Test(description = "search by a name that does not exist shows no customers")
    public void searchByMissingName() {
        ApiResponse res = customersList.search("no_such_customer_" + System.currentTimeMillis());
        assertEquals(res.status(), 200);
        assertEquals(customersFrom(res).size(), 0);
        Waits.pollEquals("rows", customersList::getRowsCount, 0);
    }

    @Test(description = "clearing the search shows all customers again")
    public void clearingSearchRestoresAll() {
        List<String> before = customersList.getColumnValues(COLUMN.NAME);
        customersList.search("no_such_customer_" + System.currentTimeMillis());
        Waits.pollEquals("rows", customersList::getRowsCount, 0);

        customersList.clearSearch();
        Waits.poll("rows > 0", 10000, customersList::getRowsCount, n -> n > 0);
        // أول صفوف الجدول ترجع زي ما كانت
        List<String> expected = before.subList(0, Math.min(5, before.size()));
        Waits.pollEquals("first rows", () -> {
            List<String> now = customersList.getColumnValues(COLUMN.NAME);
            return now.subList(0, Math.min(5, now.size()));
        }, expected);
    }
}
