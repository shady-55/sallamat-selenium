package com.sallamat.pages;

import com.sallamat.core.Loc;
import com.sallamat.core.Page;

import java.nio.file.Paths;
import java.util.regex.Pattern;

public class ManualCampaignPage extends BasePage {
    // ============= Constants =============
    // اسم القالب اللي التست دايمًا بيختاره (لازم يطابق الاسم الظاهر في الكارت بالظبط)
    public static final String DEFAULT_TEMPLATE_NAME = "fffffffffffff";

    // ============= Locators =============
    public final Loc manualCampaignsLink;
    public final Loc createManualCampaignButton;
    public final Loc campaignNameInput;
    public final Loc nextButton;
    public final Loc audienceCheckboxes;
    public final Loc templatePreviewButtons;
    public final Loc templateCards;
    public final Loc createCampaignButton;

    // ============= Constructor =============
    public ManualCampaignPage(Page page) {
        super(page);
        this.manualCampaignsLink = page.locator("//p[contains(text(),'الحملات اليدوية')]");
        this.createManualCampaignButton = page.locator("//span[contains(text(),'إنشاء حملة يدوية')]");
        this.campaignNameInput = page.locator("#name-input");
        this.nextButton = page.getByRole("button", "التالي", true);

        // الجمهور: أي checkbox في الخطوة (هنختار أول واحد)
        this.audienceCheckboxes = page.getByRole("checkbox");

        // زر "معاينة القالب": hasText بيدور في كل النص الداخلي + regex يتجاهل اختلاف المسافات
        this.templatePreviewButtons = page.locator("button", Pattern.compile("معاينة\\s*القالب"));

        // كارت القالب: أقرب عنصر أب للزر بيحتوي على h3
        this.templateCards = page.locator("xpath=//button[contains(normalize-space(.),'معاينة القالب')]/ancestor::*[.//h3][1]");

        // زر "إنشاء الحملة" بس (exact) - بدون "حفظ كمسودة"
        this.createCampaignButton = page.getByRole("button", "إنشاء الحملة", true);
    }

    // ============= Actions =============
    public void openManualCampaigns() {
        manualCampaignsLink.shouldBeVisible();
        manualCampaignsLink.click();
    }

    public void clickCreateManualCampaign() {
        createManualCampaignButton.shouldBeVisible();
        createManualCampaignButton.click();
    }

    public void fillCampaignName(String name) {
        campaignNameInput.shouldBeVisible();
        campaignNameInput.fill(name);
    }

    public void clickNext() {
        nextButton.shouldBeVisible();
        nextButton.shouldBeEnabled();
        nextButton.click();
    }

    // لو مبعتش اسم: يختار أول جمهور متاح
    public String selectAudience(String audienceName) {
        if (audienceName != null) {
            Loc byName = page.getByText(audienceName, true).first();
            byName.shouldBeVisible(15000);
            byName.click();
            return audienceName;
        }
        Loc first = audienceCheckboxes.first();
        first.shouldBeAttached(15000);
        first.check();
        return "first available audience";
    }

    // يختار القالب بالاسم (الافتراضي: DEFAULT_TEMPLATE_NAME) ويرجّع اسمه
    public String selectTemplate(String templateName) {
        // استنى الخطوة تتحمل (القوالب غالبًا بتيجي من API)
        page.waitForNetworkIdle();

        try {
            // تأكد إن أزرار المعاينة ظهرت = إحنا فعلًا في خطوة القوالب
            templatePreviewButtons.first().shouldBeVisible(20000);
        } catch (AssertionError e) {
            page.screenshot(Paths.get("target", "debug-template-step.png").toAbsolutePath());
            throw e;
        }

        // الكارت اللي عنوانه (h3) = اسم القالب بالظبط (مش مجرد جزء منه)
        Loc card = templateCards
                .filterHas(page.locator("h3", Pattern.compile("^\\s*" + templateName.replaceAll("[.*+?^${}()|\\[\\]\\\\]", "\\\\$0") + "\\s*$")))
                .first();

        try {
            card.shouldBeVisible(15000);
        } catch (AssertionError e) {
            throw new AssertionError("Template \"" + templateName + "\" was not found in the templates list", e);
        }

        // لو القالب بعيد في الليست، اسحب لحد ما يظهر
        card.scrollIntoViewIfNeeded();

        String name = card.locator("h3").first().innerText().trim();

        // اختيار القالب
        card.locator("h3").first().click();
        return name;
    }

    public void clickCreateCampaign() {
        createCampaignButton.shouldBeVisible(20000);
        createCampaignButton.shouldBeEnabled();
        createCampaignButton.click();
    }

    // ============= Assertions =============
    public void expectCampaignNameVisible() {
        campaignNameInput.shouldBeVisible();
    }

    public void expectCreateCampaignVisible() {
        createCampaignButton.shouldBeVisible(20000);
    }
}
