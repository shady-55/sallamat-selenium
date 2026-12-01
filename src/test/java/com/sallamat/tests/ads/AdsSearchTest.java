package com.sallamat.tests.ads;

import com.sallamat.base.AdsListTest;
import com.sallamat.core.Waits;
import com.sallamat.pages.AdsListPage.AdCard;
import org.testng.annotations.Test;

import java.util.List;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

// ============================================================
//  الإعلانات – مربع البحث (ابحث عن إعلان......)  – ads/filters/01-search.spec.ts
// ============================================================
public class AdsSearchTest extends AdsListTest {

    @Test(description = "search by an existing ad title shows only matching ads")
    public void searchByExistingTitle() {
        List<AdCard> cards = adsList.getCards();
        assertFalse(cards.isEmpty() || cards.get(0).title().isEmpty(), "No ads to search for");
        String keyword = cards.get(0).title().replaceAll("[^\\p{L}\\p{N}\\s]", "").trim();
        keyword = keyword.substring(0, Math.min(10, keyword.length())).trim();

        adsList.search(keyword);
        adsList.searchInput.shouldHaveValue(keyword);
        Waits.poll("cards count > 0", 10000, adsList::getCardsCount, n -> n > 0);
        for (AdCard ad : adsList.getCards()) {
            assertTrue(ad.title().contains(keyword), "Ad \"" + ad.title() + "\" does not match \"" + keyword + "\"");
        }
        adsList.printCards("Search \"" + keyword + "\"");
    }

    @Test(description = "search by a title that does not exist shows no ads")
    public void searchByMissingTitle() {
        adsList.search("no_such_ad_" + System.currentTimeMillis());
        Waits.pollEquals("cards count", adsList::getCardsCount, 0);
    }
}
