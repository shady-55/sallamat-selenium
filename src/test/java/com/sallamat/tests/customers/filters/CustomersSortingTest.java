package com.sallamat.tests.customers.filters;

import com.sallamat.base.CustomersListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Json;
import com.sallamat.core.Waits;
import com.sallamat.pages.CustomersListPage;
import com.sallamat.pages.CustomersListPage.COLUMN;
import org.testng.annotations.Test;

import java.util.List;
import java.util.stream.Collectors;

import static com.sallamat.pages.CustomersListPage.customersFrom;
import static com.sallamat.utils.TestUtils.sortedAsc;
import static com.sallamat.utils.TestUtils.sortedDesc;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

// ============================================================
//  العملاء – "الترتيب الزمني"  – customers/filters/06-sorting.spec.ts
//  الترتيب بيتم على تاريخ آخر تعديل (updated_at)
//  الأقدم ➜ sort=updated_at  |  الأحدث (الافتراضي) ➜ sort=-updated_at
// ============================================================
public class CustomersSortingTest extends CustomersListTest {

    private static List<String> updatedAt(ApiResponse res) {
        return customersFrom(res).stream().map(c -> Json.text(c, "updated_at")).collect(Collectors.toList());
    }

    @Test(description = "sorting filter lists both options")
    public void sortingOptions() {
        assertEquals(customersList.getFilterOptions("الترتيب الزمني"), List.of("من الأقدم إلى الأحدث", "من الأحدث إلى الأقدم"));
    }

    @Test(description = "newest to oldest is the default and sorts by updated_at descending")
    public void newestToOldestIsDefault() {
        customersList.filterTrigger("الترتيب الزمني").shouldContainText("من الأحدث إلى الأقدم");

        assertFalse(customersList.initialResponses.isEmpty(), "Customers list was not loaded");
        ApiResponse res = customersList.initialResponses.get(0);
        assertEquals(res.status(), 200);
        assertTrue(CustomersListPage.decodeUrl(res.url()).matches(".*sort=-updated_at.*"), res.url());

        List<String> dates = updatedAt(res);
        System.out.println("updated_at (desc): " + dates);
        assertTrue(dates.size() > 0);
        assertEquals(dates, sortedDesc(dates));

        List<String> shown = customersList.getColumnValues(COLUMN.UPDATED_AT);
        assertEquals(shown, sortedDesc(shown));
        customersList.printTable("Newest ➜ Oldest");
    }

    @Test(description = "oldest to newest sorts by updated_at ascending")
    public void oldestToNewest() {
        ApiResponse res = customersList.selectFilter("الترتيب الزمني", "من الأقدم إلى الأحدث", "sort=updated_at");
        assertEquals(res.status(), 200);
        customersList.filterTrigger("الترتيب الزمني").shouldContainText("من الأقدم إلى الأحدث");

        List<String> dates = updatedAt(res);
        System.out.println("updated_at (asc): " + dates);
        assertTrue(dates.size() > 0);
        assertEquals(dates, sortedAsc(dates));

        Waits.poll("table sorted ascending", 10000, () -> customersList.getColumnValues(COLUMN.UPDATED_AT),
                shown -> !shown.isEmpty() && shown.equals(sortedAsc(shown)));
        customersList.printTable("Oldest ➜ Newest");
    }

    @Test(description = "switching back to newest to oldest restores the original order")
    public void switchingBackRestoresOrder() {
        List<String> original = customersList.getColumnValues(COLUMN.NAME);

        customersList.selectFilter("الترتيب الزمني", "من الأقدم إلى الأحدث", "sort=updated_at");
        Waits.pollNotEquals("names order", () -> customersList.getColumnValues(COLUMN.NAME), original);

        // الرجوع للأحدث: ممكن الصفحة تستخدم الداتا المتخزنة (من غير request جديد)
        customersList.openFilter("الترتيب الزمني");
        customersList.popoverOption("من الأحدث إلى الأقدم").click();
        customersList.closeFilter();

        customersList.filterTrigger("الترتيب الزمني").shouldContainText("من الأحدث إلى الأقدم");
        Waits.pollEquals("names order", () -> customersList.getColumnValues(COLUMN.NAME), original);
    }
}
