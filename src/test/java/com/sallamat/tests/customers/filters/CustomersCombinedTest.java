package com.sallamat.tests.customers.filters;

import com.fasterxml.jackson.databind.JsonNode;
import com.sallamat.base.CustomersListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Json;
import com.sallamat.core.Page;
import com.sallamat.core.Waits;
import com.sallamat.pages.CustomersListPage;
import org.testng.annotations.Test;

import java.util.List;

import static com.sallamat.pages.CustomersListPage.customersFrom;
import static com.sallamat.pages.CustomersListPage.fullName;
import static com.sallamat.pages.CustomersListPage.normalizeArabic;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

// ============================================================
//  العملاء – أكتر من فلتر مع بعض (بحث + النوع + العملاء)  – customers/filters/07-combined.spec.ts
//  كل فلتر جديد بيتضاف على اللي قبله في نفس الـ request
// ============================================================
public class CustomersCombinedTest extends CustomersListTest {

    @Test(description = "search + gender + customer type are sent together")
    public void combinedFilters() {
        customersList.search("Auto");
        customersList.selectFilter("النوع", "أنثى", "filter[gender]=أنثى");
        ApiResponse res = customersList.selectFilter("العملاء", "عملاء ملف إكسل", "filter[type]=");
        assertEquals(res.status(), 200);

        String url = CustomersListPage.decodeUrl(res.url());
        System.out.println("Combined request: " + url);
        assertTrue(url.contains("filter[search]=Auto"), url);
        assertTrue(url.contains("filter[gender]=أنثى"), url);
        String apiType = res.queryParam("filter[type]");
        assertFalse(apiType == null || apiType.isEmpty(), "filter[type] is empty");

        List<JsonNode> customers = customersFrom(res);
        Waits.pollEquals("rows", customersList::getRowsCount, customers.size());
        customersList.printTable("Search \"Auto\" + أنثى + عملاء ملف إكسل");
        for (JsonNode c : customers) {
            assertTrue(fullName(c).toLowerCase().contains("auto"));
            assertEquals(normalizeArabic(Json.text(c, "gender")), normalizeArabic("أنثى"));
            assertEquals(Json.text(c, "type"), apiType);
        }
    }

    @Test(description = "filters are restored from the URL after reload")
    public void filtersRestoredAfterReload() {
        customersList.selectFilter("النوع", "ذكر", "filter[gender]=ذكر");
        customersList.selectFilter("الترتيب الزمني", "من الأقدم إلى الأحدث", "sort=updated_at");

        Page.ResponseWaiter res = customersList.waitForListApi("filter[gender]=ذكر");
        page.reload();
        String url = CustomersListPage.decodeUrl(res.get().url());
        System.out.println("After reload: " + url);
        assertTrue(url.matches(".*sort=updated_at.*"), url);

        customersList.filterTrigger("النوع").shouldContainText("ذكر");
        customersList.filterTrigger("الترتيب الزمني").shouldContainText("من الأقدم إلى الأحدث");
    }
}
