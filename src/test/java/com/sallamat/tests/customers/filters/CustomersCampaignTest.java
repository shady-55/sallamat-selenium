package com.sallamat.tests.customers.filters;

import com.fasterxml.jackson.databind.JsonNode;
import com.sallamat.base.CustomersListTest;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Json;
import com.sallamat.core.Waits;
import com.sallamat.pages.CustomersListPage;
import com.sallamat.utils.TestUtils;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;

import static com.sallamat.pages.CustomersListPage.customersFrom;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

// ============================================================
//  العملاء – فلتر "الحملات"  – customers/filters/04-campaign.spec.ts
//  الحملات بتيجي من API منفصل، اختيار واحد أو أكتر (checkbox) ➜ حفظ
//  الـ API: filter[campaign_ids][]=<id>
// ============================================================
public class CustomersCampaignTest extends CustomersListTest {

    @Test(description = "campaign filter defaults to \"اختر الحملة\" and lists the campaigns")
    public void campaignFilterOptions() {
        customersList.filterTrigger("الحملات").shouldContainText("اختر الحملة");
        List<String> options = customersList.getFilterOptions("الحملات");
        System.out.println("Campaigns: " + options);
        assertTrue(options.size() > 0);
    }

    @Test(description = "filter by a campaign sends its id and shows its name")
    public void filterByOneCampaign() {
        // الحملة اللي هنختارها: آخر حملة لعميل موجود في الجدول (لو فيه) – وإلا أول حملة في القائمة
        List<JsonNode> loaded = new ArrayList<>();
        for (ApiResponse r : customersList.initialResponses) loaded.addAll(customersFrom(r));
        JsonNode withCampaign = loaded.stream()
                .filter(c -> !Json.text(c.path("last_campaign"), "name").isEmpty()).findFirst().orElse(null);
        String campaign = withCampaign != null
                ? Json.text(withCampaign.path("last_campaign"), "name")
                : customersList.getFilterOptions("الحملات").get(0);
        assertFalse(campaign == null || campaign.isEmpty(), "No campaigns to filter by");

        ApiResponse res = customersList.selectCampaigns(List.of(campaign));
        assertEquals(res.status(), 200);

        List<String> ids = res.queryParams("filter[campaign_ids][]");
        System.out.println("Campaign \"" + campaign + "\" ➜ ids " + ids);
        assertEquals(ids.size(), 1);
        if (withCampaign != null) assertEquals(ids.get(0), Json.text(withCampaign.path("last_campaign"), "id"));
        Waits.poll("page URL has filter[campaign_ids][]", 10000, () -> CustomersListPage.decodeUrl(page.url()),
                u -> u.contains("filter[campaign_ids][]="));
        customersList.filterTrigger("الحملات").shouldContainText(campaign);

        List<JsonNode> customers = customersFrom(res);
        Waits.pollEquals("rows", customersList::getRowsCount, customers.size());
        customersList.printTable("Campaign = " + campaign);

        if (withCampaign != null) {
            // فيه عميل آخر حملة ليه هي دي ➜ النتيجة لازم ما تبقاش فاضية
            assertTrue(customers.size() > 0, "Customer #" + Json.text(withCampaign, "id") + " was in campaign \"" + campaign + "\"");
        } else if (customers.isEmpty()) {
            TestUtils.note("No customers in campaign \"" + campaign + "\"");
        }
    }

    @Test(description = "filter by two campaigns sends both ids")
    public void filterByTwoCampaigns() {
        List<String> options = new ArrayList<>(new LinkedHashSet<>(customersList.getFilterOptions("الحملات")));
        TestUtils.skipIf(options.size() < 2, "Need at least 2 campaigns");
        List<String> picked = options.subList(0, 2);

        ApiResponse res = customersList.selectCampaigns(picked);
        assertEquals(res.status(), 200);
        List<String> ids = res.queryParams("filter[campaign_ids][]");
        System.out.println("Campaigns " + picked + " ➜ ids " + ids);
        assertEquals(ids.size(), 2);
        assertEquals(new HashSet<>(ids).size(), 2);
        customersList.printTable("Campaigns = " + String.join(", ", picked));
    }
}
