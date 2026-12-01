package com.sallamat.tests.ads;

import com.sallamat.base.AdsListTest;
import com.sallamat.core.Waits;
import com.sallamat.pages.AdsListPage.AdCard;
import com.sallamat.pages.AdsListPage.AdsTab;
import org.testng.annotations.Test;

import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

// ============================================================
//  الإعلانات – التابات: "الكل" / "مفعّلة" / "غير مفعّلة"
//  (ads/filters/02-all + 03-active + 04-inactive)
// ============================================================
public class AdsTabsTest extends AdsListTest {

    // ---------- 02-all ----------

    @Test(description = "\"الكل\" shows active and inactive ads together")
    public void allShowsActiveAndInactive() {
        adsList.selectTab(AdsTab.ALL);
        Waits.poll("cards count > 0", 10000, adsList::getCardsCount, n -> n > 0);
        List<AdCard> all = adsList.getCards();

        // العدد = المفعّلة + غير المفعّلة
        adsList.selectTab(AdsTab.ACTIVE);
        int activeCount = adsList.getCards().size();
        adsList.selectTab(AdsTab.INACTIVE);
        int inactiveCount = adsList.getCards().size();

        assertEquals(all.stream().filter(AdCard::active).count(), activeCount);
        assertEquals(all.stream().filter(a -> !a.active()).count(), inactiveCount);
        assertEquals(all.size(), activeCount + inactiveCount);
        adsList.selectTab(AdsTab.ALL);
        adsList.printCards("Tab الكل");
    }

    @Test(description = "going back to \"الكل\" restores the full list")
    public void backToAllRestoresList() {
        List<AdCard> before = adsList.getCards();
        adsList.selectTab(AdsTab.INACTIVE);
        adsList.selectTab(AdsTab.ALL);
        Waits.pollEquals("cards count", adsList::getCardsCount, before.size());
        assertEquals(adsList.getCards(), before);
    }

    // ---------- 03-active ----------

    @Test(description = "\"مفعّلة\" shows only active ads")
    public void activeShowsOnlyActive() {
        long expected = adsList.getCards().stream().filter(AdCard::active).count();

        adsList.selectTab(AdsTab.ACTIVE);
        Waits.pollEquals("cards count", adsList::getCardsCount, (int) expected);
        for (AdCard ad : adsList.getCards()) {
            assertTrue(ad.active(), "Ad \"" + ad.title() + "\" (" + ad.date() + ") is not active");
        }
        adsList.printCards("Tab مفعّلة");
    }

    // ---------- 04-inactive ----------

    @Test(description = "\"غير مفعّلة\" shows only inactive ads")
    public void inactiveShowsOnlyInactive() {
        long expected = adsList.getCards().stream().filter(a -> !a.active()).count();

        adsList.selectTab(AdsTab.INACTIVE);
        Waits.pollEquals("cards count", adsList::getCardsCount, (int) expected);
        for (AdCard ad : adsList.getCards()) {
            assertFalse(ad.active(), "Ad \"" + ad.title() + "\" (" + ad.date() + ") is active");
        }
        adsList.printCards("Tab غير مفعّلة");
    }
}
