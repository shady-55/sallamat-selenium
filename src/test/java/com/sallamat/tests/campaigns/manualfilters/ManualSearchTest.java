package com.sallamat.tests.campaigns.manualfilters;

import com.sallamat.base.ManualListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Waits;
import com.sallamat.pages.ManualCampaignsListPage.COLUMN;
import org.testng.annotations.Test;

import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

// ============================================================
//  الحملات اليدوية – مربع البحث (البحث باسم الحملة)  – manual-filters/01-search.spec.ts
// ============================================================
public class ManualSearchTest extends ManualListTest {

    @Test(description = "search by an existing campaign name shows only matching campaigns")
    public void searchByExistingName() {
        List<String> names = manualList.getColumnValues(COLUMN.NAME);
        assertFalse(names.isEmpty() || names.get(0).isEmpty(), "Table has no campaigns to search for");
        String keyword = names.get(0).substring(0, Math.min(12, names.get(0).length()));

        ApiResponse res = manualList.search(keyword);
        assertEquals(res.status(), 200);

        Waits.poll("rows > 0", 10000, manualList::getRowsCount, n -> n > 0);
        for (String name : manualList.getColumnValues(COLUMN.NAME)) {
            assertTrue(name.toLowerCase().contains(keyword.toLowerCase()), "\"" + name + "\" does not contain \"" + keyword + "\"");
        }
        manualList.printTable("Search \"" + keyword + "\"");
    }

    @Test(description = "search by a name that does not exist shows no campaigns")
    public void searchByMissingName() {
        ApiResponse res = manualList.search("no_such_campaign_" + System.currentTimeMillis());
        assertEquals(res.status(), 200);
        Waits.pollEquals("rows", manualList::getRowsCount, 0);
    }

    @Test(description = "clearing the search shows all campaigns again")
    public void clearingSearchRestoresAll() {
        int before = manualList.getRowsCount();
        manualList.search("no_such_campaign_" + System.currentTimeMillis());
        Waits.pollEquals("rows", manualList::getRowsCount, 0);

        manualList.clearSearch();
        Waits.pollEquals("rows", manualList::getRowsCount, before);
    }
}
