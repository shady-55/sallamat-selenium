package com.sallamat.tests.campaigns.autofilters;

import com.sallamat.base.AutoListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Waits;
import org.testng.annotations.Test;

import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

// ============================================================
//  الحملات التلقائية – مربع البحث (ابحث باسم الحملة)  – auto-filters/01-search.spec.ts
// ============================================================
public class AutoSearchTest extends AutoListTest {

    @Test(description = "search by an existing campaign name shows only matching campaigns")
    public void searchByExistingName() {
        // ناخد اسم أول حملة في الجدول ونبحث بجزء منه
        List<String> names = autoList.getNames();
        assertFalse(names.isEmpty() || names.get(0).isEmpty(), "Table has no campaigns to search for");
        String keyword = names.get(0).substring(0, Math.min(12, names.get(0).length()));

        ApiResponse res = autoList.search(keyword);
        assertEquals(res.status(), 200);

        Waits.poll("rows > 0", 10000, autoList::getRowsCount, n -> n > 0);
        for (String name : autoList.getNames()) {
            assertTrue(name.toLowerCase().contains(keyword.toLowerCase()), "\"" + name + "\" does not contain \"" + keyword + "\"");
        }
        autoList.printTable("Search \"" + keyword + "\"");
    }

    @Test(description = "search by a name that does not exist shows no campaigns")
    public void searchByMissingName() {
        ApiResponse res = autoList.search("no_such_campaign_" + System.currentTimeMillis());
        assertEquals(res.status(), 200);
        Waits.pollEquals("rows", autoList::getRowsCount, 0);
    }

    @Test(description = "clearing the search shows all campaigns again")
    public void clearingSearchRestoresAll() {
        int before = autoList.getRowsCount();
        autoList.search("no_such_campaign_" + System.currentTimeMillis());
        Waits.pollEquals("rows", autoList::getRowsCount, 0);

        autoList.clearSearch();
        Waits.pollEquals("rows", autoList::getRowsCount, before);
    }
}
