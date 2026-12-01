package com.sallamat.tests.customers.filters;

import com.fasterxml.jackson.databind.JsonNode;
import com.sallamat.base.CustomersListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Json;
import com.sallamat.core.Waits;
import com.sallamat.pages.CustomersListPage.COLUMN;
import com.sallamat.utils.TestUtils;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.List;

import static com.sallamat.pages.CustomersListPage.customersFrom;
import static com.sallamat.pages.CustomersListPage.normalizeArabic;
import static org.testng.Assert.assertEquals;

// ============================================================
//  العملاء – فلتر "النوع" (ذكر / أنثى)  – customers/filters/05-gender.spec.ts
//  الـ API: filter[gender]=<gender>
//  ملحوظة: الفلتر مكتوب "أنثى" والجدول بيعرض "انثي" ➜ بنقارن بعد توحيد الحروف
// ============================================================
public class CustomersGenderTest extends CustomersListTest {

    static final List<String> GENDERS = List.of("ذكر", "أنثى");

    @Test(description = "gender filter lists all expected options")
    public void genderOptions() {
        customersList.filterTrigger("النوع").shouldContainText("النوع");
        assertEquals(customersList.getFilterOptions("النوع"), GENDERS);
    }

    @DataProvider
    public Object[][] genders() {
        return GENDERS.stream().map(g -> new Object[]{g}).toArray(Object[][]::new);
    }

    @Test(description = "gender = ", dataProvider = "genders")
    public void filterByGender(String gender) {
        ApiResponse res = customersList.selectFilter("النوع", gender, "filter[gender]=" + gender);
        assertEquals(res.status(), 200);
        customersList.filterTrigger("النوع").shouldContainText(gender);

        List<JsonNode> customers = customersFrom(res);
        Waits.pollEquals("rows", customersList::getRowsCount, customers.size());
        customersList.printTable("Gender = " + gender);

        if (customers.isEmpty()) TestUtils.note("No customers with gender \"" + gender + "\"");
        for (JsonNode c : customers) {
            assertEquals(normalizeArabic(Json.text(c, "gender")), normalizeArabic(gender),
                    "Customer #" + Json.text(c, "id") + " gender \"" + Json.text(c, "gender") + "\"");
        }
        List<String> shown = customersList.getColumnValues(COLUMN.GENDER);
        for (int i = 0; i < shown.size(); i++) {
            assertEquals(normalizeArabic(shown.get(i)), normalizeArabic(gender),
                    "Row " + (i + 1) + ": expected \"" + gender + "\" but got \"" + shown.get(i) + "\"");
        }
    }
}
