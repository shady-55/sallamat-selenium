package com.sallamat.pages;

import com.sallamat.core.Config;
import com.sallamat.core.Loc;
import com.sallamat.core.Page;

import java.nio.file.Path;

public class AdPage extends BasePage {

    // ============= Locators =============
    public final Loc adBoxLink;          // صندوق الإعلان (السيدبار)
    public final Loc createAdButton;     // إنشاء إعلان
    public final Loc firstOption;        // أول div جوه الـ main
    public final Loc nextStepButton;     // الخطوة القادمة
    public final Loc launchAdButton;     // إطلاق الإعلان
    public final Loc imageUploadArea;    // صورة الإعلان – نفس اللوكيتور main/div[1]
    public final Loc imageFileInput;     // الـ <input type="file"> بتاع "صورة الإعلان" جوه main/div[1]
    public final Loc imageDropZone;      // مربع "اضغط هنا لرفع الصورة" تحت "صورة الإعلان"

    // ============= Constructor =============
    public AdPage(Page page) {
        super(page);
        this.adBoxLink = page.locator("//p[contains(text(),'صندوق الإعلان')]");
        this.createAdButton = page.locator("//button[contains(text(),'إنشاء إعلان')]");
        this.firstOption = page.locator("//body/div[@dir='rtl']/main[@class='min-h-screen bg-primary-foreground']/div[1]");
        this.nextStepButton = page.locator("//button[contains(text(),'الخطوة القادمة')]");
        this.launchAdButton = page.locator("//button[contains(text(),'إطلاق الإعلان')]");
        // رفع الصورة بيتم في نفس الإيلمنت main/div[1]
        this.imageUploadArea = this.firstOption;
        // في div[1] فيه مربعين رفع – المطلوب هو اللي تحت label "صورة الإعلان *"
        this.imageFileInput = this.imageUploadArea
                .locator("xpath=.//*[contains(text(),'صورة الإعلان')]/following::input[@type='file'][1]").first();
        this.imageDropZone = this.imageUploadArea
                .locator("xpath=.//*[contains(text(),'صورة الإعلان')]/following::*[contains(text(),'اضغط هنا لرفع الصورة')][1]").first();
    }

    // ============= Actions =============

    /** فتح صندوق الإعلان من السيدبار */
    public void openAdBox() {
        adBoxLink.shouldBeVisible(15000);
        adBoxLink.click();
    }

    /** الضغط على إنشاء إعلان */
    public void clickCreateAd() {
        createAdButton.shouldBeVisible(15000);
        createAdButton.click();
    }

    /** الضغط على أول div في الـ main */
    public void selectFirstOption() {
        firstOption.shouldBeVisible(15000);
        firstOption.click();
    }

    /**
     * رفع صورة الإعلان في الإيلمنت main/div[1] (PNG/JPG، حتى 2MB، 800x600).
     * الرفع بيتم في مربع "صورة الإعلان *" (التاني) مش المربع الأول.
     * Selenium مش بيدعم File Chooser ➜ بنرفع على الـ <input type="file"> مباشرة
     * (لو مش لاقيه بعد الـ label بناخد أول input file جوه المربع).
     */
    public void uploadImage(Path filePath) {
        Path absolutePath = filePath.toAbsolutePath();
        imageUploadArea.shouldBeVisible(15000);
        imageDropZone.shouldBeVisible(15000);
        imageDropZone.scrollIntoViewIfNeeded();

        Loc input = imageFileInput.count() > 0 ? imageFileInput : imageUploadArea.locator("input[type='file']").last();
        input.setInputFiles(absolutePath);

        // التأكد إن مربع "صورة الإعلان" اتملى (النص "اضغط هنا" اختفى)
        try {
            imageDropZone.shouldBeHidden(15000);
        } catch (AssertionError e) {
            System.out.println("⚠️  مربع صورة الإعلان لسه ظاهر – راجع إن الصورة اترفعت");
        }

        // استنى الصورة تترفع قبل "الخطوة القادمة"
        page.waitForNetworkIdle();
        System.out.println("🖼️  Uploaded image: " + absolutePath);
    }

    /** الخطوة القادمة */
    public void clickNextStep() {
        nextStepButton.shouldBeVisible(15000);
        nextStepButton.shouldBeEnabled(15000);
        nextStepButton.click();
        // استنى الخطوة اللي بعدها تحمّل قبل الضغطة الجاية
        page.waitForNetworkIdle();
    }

    /** إطلاق الإعلان */
    public void launchAd() {
        launchAdButton.shouldBeVisible(15000);
        launchAdButton.shouldBeEnabled(15000);
        launchAdButton.click();
    }

    /**
     * Flow كامل:
     * صندوق الإعلان ➜ إنشاء إعلان ➜ div[1] ➜ رفع صورة في div[1] ➜
     * الخطوة القادمة ×4 ➜ إطلاق الإعلان
     */
    public void createAd(Path imagePath, int nextSteps) {
        openAdBox();
        clickCreateAd();

        selectFirstOption();
        uploadImage(imagePath);

        for (int i = 1; i <= nextSteps; i++) {
            System.out.println("➡️  الخطوة القادمة (" + i + "/" + nextSteps + ")");
            clickNextStep();
        }

        launchAd();
    }

    public void createAd() {
        createAd(Config.asset("ad-image.png"), 4);
    }
}
