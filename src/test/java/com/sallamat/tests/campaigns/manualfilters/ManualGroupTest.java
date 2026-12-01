package com.sallamat.tests.campaigns.manualfilters;

import com.sallamat.base.ManualListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.pages.ManualCampaignsListPage.COLUMN;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

// ============================================================
//  الحملات اليدوية – فلتر "المجموعة"  – manual-filters/05-group.spec.ts
// ============================================================
public class ManualGroupTest extends ManualListTest {

    private static final String GROUP = "shady";

    @Test(description = "group = shady shows only its campaigns")
    public void filterByGroup() {
        ApiResponse res = manualList.selectFilter("المجموعة", GROUP);
        assertEquals(res.status(), 200);
        assertTrue(res.decodedUrl().contains("filter[group_ids][]"), res.decodedUrl());
        manualList.filterTrigger("المجموعة").shouldContainText(GROUP);

        manualList.printTable("Group = " + GROUP);
        boolean hasRows = manualList.expectAllRows(COLUMN.GROUP, GROUP);
        assertTrue(hasRows, "Expected campaigns in group \"" + GROUP + "\"");
    }
}
