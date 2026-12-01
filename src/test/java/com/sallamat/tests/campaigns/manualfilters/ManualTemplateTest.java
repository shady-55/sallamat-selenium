package com.sallamat.tests.campaigns.manualfilters;

import com.sallamat.base.ManualListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Waits;
import com.sallamat.pages.ManualCampaignsListPage.COLUMN;
import org.testng.annotations.Test;

import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

// ============================================================
//  الحملات اليدوية – فلتر "القالب"  – manual-filters/03-template.spec.ts
// ============================================================
public class ManualTemplateTest extends ManualListTest {

    private static final String TEMPLATE = "fffffffffffff";

    @Test(description = "template = fffffffffffff shows only its campaigns")
    public void filterByTemplate() {
        ApiResponse res = manualList.selectFilter("القالب", TEMPLATE);
        assertEquals(res.status(), 200);
        manualList.filterTrigger("القالب").shouldContainText(TEMPLATE);

        manualList.printTable("Template = " + TEMPLATE);
        boolean hasRows = manualList.expectAllRows(COLUMN.TEMPLATE, TEMPLATE);
        assertTrue(hasRows, "Expected campaigns using template \"" + TEMPLATE + "\"");
    }

    @Test(description = "template filter search box narrows the options")
    public void templateSearchNarrowsOptions() {
        manualList.openFilter("القالب");
        manualList.openPopover.locator("input").fill(TEMPLATE);
        manualList.openPopover.locator("span").first().shouldBeVisible();
        // القائمة بتتفلتر بعد الكتابة بشوية ➜ نستنى لحد ما كل الاختيارات تحتوي على اسم القالب
        List<String> options = Waits.poll("options narrowed to " + TEMPLATE, 10000, manualList::popoverTexts,
                list -> !list.isEmpty() && list.stream().allMatch(o -> o.contains(TEMPLATE)));
        manualList.closeFilter();

        assertTrue(options.size() > 0);
        for (String o : options) assertTrue(o.contains(TEMPLATE), "Option \"" + o + "\" does not contain " + TEMPLATE);
    }
}
