package com.sallamat.pages;

import com.fasterxml.jackson.databind.JsonNode;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Json;
import com.sallamat.core.Loc;
import com.sallamat.core.Page;
import org.openqa.selenium.Keys;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.testng.Assert.assertTrue;

public class WhatsAppWidgetPage extends BasePage {

    /**
     * قيم الفورم – بنقراها في الأول عشان نرجّعها في آخر التيست.
     * (في fillForm: أي حقل null بيفضل زي ما هو)
     */
    public static class WidgetFormValues {
        public Boolean active;
        public String phone;
        public String mainTitle;
        public String welcomeMessage;
        public String defaultMessage;
        public String position;        // left | right
        public String iconSize;
        public String bottomOffset;
        public String headerColor;
        public Boolean onScroll;
        public Boolean onIdle;
        public String idleSeconds;
    }

    /**
     * إعدادات الودجت زي ما الـ API بيرجّعها (GET /api/whatsapp-widget):
     * is_active, whatsapp_phone, icon_position, icon_size, icon_pending (إزاحة من الأسفل),
     * background_color_header, icon_logo, text_header (العنوان الرئيسي), welcome_message,
     * default_message, show_chat (عند التمرير), open_chat (عند الخمول), after_open_chat_seconds
     */
    public static JsonNode widgetData(JsonNode body) {
        JsonNode data = body.path("data");
        return data.isArray() ? data.path(0) : data;
    }

    //============= variables =============
    public final String url = "https://demo.sallamaat.com/whatsapp-widget";
    public final Pattern apiUrl = Pattern.compile("/api/whatsapp-widget(\\?|$)");
    public final String successMessage = "تم حفظ إعدادات ودجت واتساب بنجاح";

    //============= locators ==============
    // إعدادات الودجت
    public final Loc activeSwitch;          // تفعيل واتس اب ودجت
    public final Loc phoneInput;            // رقم واتس اب
    // محتوى الرسائل
    public final Loc mainTitleInput;        // العنوان الرئيسي
    public final Loc welcomeMessageInput;   // رسالة الترحيب
    public final Loc defaultMessageInput;   // الرساله الافتراضيه
    // تخصيص المظهر
    public final Loc positionRightButton;   // موقع الايقونه – يمين (أول زرار في RTL)
    public final Loc positionLeftButton;    // موقع الايقونه – شمال (تاني زرار في RTL)
    public final Loc iconSizeInput;         // حجم الايقونه (40 – 120)
    public final Loc bottomOffsetInput;     // إزاحة الايقونه من الأسفل (0 – 300)
    public final Loc headerColorInput;      // لون خلفية الشريط العلوي (#HEX)
    public final Loc logoFileInput;         // صورة شعار الايقونه ( اختياري ) – PNG / JPG
    public final Loc logoPreviewImage;      // الصورة اللي ظاهرة في مربع الشعار
    public final Loc removeLogoButton;      // حذف الملف (X الحمرا)
    // التفاعل مع الودجت
    public final Loc onScrollSwitch;        // عند التمرير
    public final Loc onIdleSwitch;          // عند الخمول
    public final Loc idleSecondsInput;      // بعد عدد ثواني
    public final Loc saveButton;            // حفظ
    // المعاينة (الشمال)
    public final Loc previewTitle;
    public final Loc previewWelcome;
    public final Loc previewDefault;
    public final Loc previewToggleButton;   // أيقونة الواتساب في المعاينة

    //============= constructor ===========
    public WhatsAppWidgetPage(Page page) {
        super(page);
        this.activeSwitch = switchFor("تفعيل واتس اب ودجت");
        this.phoneInput = page.locator("//input[@id='phoneNumber-input']");
        this.mainTitleInput = page.locator("//input[@id='mainTitle-input']");
        this.welcomeMessageInput = page.locator("//textarea[@id='welcomeMessage-textarea']");
        this.defaultMessageInput = page.locator("//input[@id='defaultMessage-input']");

        Loc positionButtons = page.locator("//p[normalize-space()='موقع الايقونه']/following-sibling::div[1]/button");
        this.positionRightButton = positionButtons.nth(0);
        this.positionLeftButton = positionButtons.nth(1);
        this.iconSizeInput = page.locator("//input[@id='iconSize-input']");
        this.bottomOffsetInput = page.locator("//input[@id='bottomOffset-input']");
        this.headerColorInput = page.locator("//p[normalize-space()='لون خلفية الشريط العلوي']/following-sibling::div[1]//input");
        this.logoFileInput = page.locator("//input[@id='logoUrl-file']");
        // الصورة نفسها بس – مش أيقونات مربع الرفع الفاضي
        this.logoPreviewImage = page.locator("//label[@for='logoUrl-file']//img[contains(@alt,'شعار')]");
        this.removeLogoButton = page.locator("//label[@for='logoUrl-file']//button[@aria-label='حذف الملف']");

        this.onScrollSwitch = switchFor("عند التمرير");
        this.onIdleSwitch = switchFor("عند الخمول");
        this.idleSecondsInput = page.locator("//input[@id='idleDelaySeconds-input']");
        this.saveButton = page.locator("//form//button[@type='submit']");

        // صندوق الودجت في المعاينة (أقرب div[dir=rtl] لزرار الإغلاق – مش الـ root بتاع الصفحة)
        Loc preview = page.locator("//button[@aria-label='Close widget']/ancestor::div[@dir='rtl'][1]");
        this.previewTitle = preview.locator("xpath=./div[1]//span").first();
        this.previewWelcome = preview.locator("xpath=./div[2]/div").first();
        this.previewDefault = preview.locator("xpath=.//button[@aria-label='Send default message']/preceding-sibling::div").first();
        this.previewToggleButton = page.locator("//button[@aria-label='Toggle WhatsApp Widget']");
    }

    private Loc switchFor(String title) {
        return page.locator("//p[normalize-space()='" + title + "']/parent::div/following-sibling::button[@role='switch']");
    }

    //============= actions ===============
    public void navigate() {
        page.navigate(url);
        phoneInput.shouldBeVisible(15000);
        // الفورم بيتملى من الـ API بعد ما الصفحة تفتح
        mainTitleInput.shouldNotHaveValue("", 15000);
    }

    public boolean isSwitchOn(Loc sw) {
        return "true".equals(sw.getAttribute("aria-checked"));
    }

    /** يقلب السويتش لو مش على الحالة المطلوبة */
    public void setSwitch(Loc sw, boolean on) {
        sw.shouldBeVisible(15000);
        if (isSwitchOn(sw) != on) sw.click();
        sw.shouldHaveAttribute("aria-checked", String.valueOf(on));
    }

    public void setPosition(String position) {
        ("left".equals(position) ? positionLeftButton : positionRightButton).click();
    }

    public String getPosition() {
        // الزرار المختار عليه border أخضر
        String cls = positionLeftButton.getAttribute("class");
        boolean leftSelected = cls != null && Pattern.compile("border-\\[#3DAE49\\]", Pattern.CASE_INSENSITIVE).matcher(cls).find();
        return leftSelected ? "left" : "right";
    }

    public void setHeaderColor(String hex) {
        headerColorInput.fill(hex);
        headerColorInput.press(Keys.TAB);
    }

    /** رفع صورة شعار الأيقونة (PNG / JPG). لو فيه شعار قديم ➜ بنمسحه الأول بالـ X */
    public void uploadLogo(Path filePath) {
        Path absolutePath = filePath.toAbsolutePath();
        if (removeLogoButton.isVisible()) {
            removeLogoButton.click();
            logoPreviewImage.shouldBeHidden(10000);
        }
        logoFileInput.setInputFiles(absolutePath);
        rememberUpload(absolutePath);
        logoPreviewImage.shouldBeVisible(15000);
        System.out.println("🖼️  Uploaded logo: " + absolutePath);
    }

    /** نسخة من الشعار الحالي على الجهاز – عشان نقدر نرفعه تاني في الآخر ونرجّع الأصلي */
    public Path downloadLogo(String logoUrl, Path destDir) {
        byte[] body = page.httpGet(logoUrl);
        String fileName = Path.of(URI.create(logoUrl).getPath()).getFileName().toString();
        String ext = fileName.contains(".") ? fileName.substring(fileName.lastIndexOf('.')) : ".png";
        try {
            Files.createDirectories(destDir);
            Path dest = destDir.resolve("original-logo" + ext);
            Files.write(dest, body);
            return dest;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** قراية كل قيم الفورم الحالية */
    public WidgetFormValues readForm() {
        WidgetFormValues v = new WidgetFormValues();
        v.active = isSwitchOn(activeSwitch);
        v.phone = phoneInput.inputValue();
        v.mainTitle = mainTitleInput.inputValue();
        v.welcomeMessage = welcomeMessageInput.inputValue();
        v.defaultMessage = defaultMessageInput.inputValue();
        v.position = getPosition();
        v.iconSize = iconSizeInput.inputValue();
        v.bottomOffset = bottomOffsetInput.inputValue();
        v.headerColor = headerColorInput.inputValue();
        v.onScroll = isSwitchOn(onScrollSwitch);
        v.onIdle = isSwitchOn(onIdleSwitch);
        v.idleSeconds = idleSecondsInput.isVisible() ? idleSecondsInput.inputValue() : "";
        return v;
    }

    /** ملء الفورم بقيم (اللي null بيفضل زي ما هو) */
    public void fillForm(WidgetFormValues values) {
        if (values.active != null) setSwitch(activeSwitch, values.active);
        if (values.phone != null) phoneInput.fill(values.phone);
        if (values.mainTitle != null) mainTitleInput.fill(values.mainTitle);
        if (values.welcomeMessage != null) welcomeMessageInput.fill(values.welcomeMessage);
        if (values.defaultMessage != null) defaultMessageInput.fill(values.defaultMessage);
        if (values.position != null) setPosition(values.position);
        if (values.iconSize != null) iconSizeInput.fill(values.iconSize);
        if (values.bottomOffset != null) bottomOffsetInput.fill(values.bottomOffset);
        if (values.headerColor != null) setHeaderColor(values.headerColor);
        if (values.onScroll != null) setSwitch(onScrollSwitch, values.onScroll);
        if (values.onIdle != null) setSwitch(onIdleSwitch, values.onIdle);
        if (values.idleSeconds != null && !values.idleSeconds.isEmpty() && idleSecondsInput.isVisible()) {
            idleSecondsInput.fill(values.idleSeconds);
        }
    }

    /** حفظ ➜ بيرجّع الـ Response بتاع POST /api/whatsapp-widget */
    public ApiResponse save() {
        saveButton.shouldBeEnabled(15000);
        Page.ResponseWaiter waiter = page.expectResponse(
                r -> apiUrl.matcher(r.url()).find() && "POST".equals(r.method()), 20000, "POST /api/whatsapp-widget");
        saveButton.click();
        return waiter.get();
    }

    /** حفظ + التأكد من النجاح (status + رسالة "تم حفظ إعدادات ودجت واتساب بنجاح") */
    public ApiResponse saveAndExpectSuccess() {
        ApiResponse response = save();
        assertTrue(response.status() < 400, "حفظ الودجت فشل – status " + response.status());
        page.getByText(successMessage).first().shouldBeVisible(10000);
        return response;
    }

    /** ريفريش للصفحة ➜ بيرجّع الإعدادات المحفوظة فعلًا من الـ API (data) */
    public JsonNode reloadAndGetSaved() {
        // الصفحة ساعات بتطلب الإعدادات مرتين وقت الريفريش – بناخد أول response نقدر نقرا الـ body بتاعه
        Page.ResponseWaiter waiter = page.expectResponse(r -> {
            if (!apiUrl.matcher(r.url()).find() || !"GET".equals(r.method())) return false;
            return Json.parse(r.text()) != null;
        }, 20000, "GET /api/whatsapp-widget");
        page.reload();
        JsonNode saved = widgetData(waiter.get().json());
        mainTitleInput.shouldNotHaveValue("", 15000);
        return saved;
    }

    /** رجوع القيم الأصلية + حفظ (بيتنادى في آخر التستات اللي بتغيّر الإعدادات) */
    public void restore(WidgetFormValues original) {
        navigate();
        fillForm(original);
        saveAndExpectSuccess();
        System.out.println("↩️  إعدادات الودجت رجعت للقيم الأصلية");
    }

    //============= assertions ============
    /** خطأ validation على الحقل + رسالة الخطأ (اختياري) */
    public void expectFieldError(Loc input, String message) {
        input.shouldHaveAttribute("aria-invalid", "true", 10000);
        if (message != null) {
            input.locator("xpath=ancestor::*[@data-slot='field'][1]").shouldContainText(message);
        }
    }
}
