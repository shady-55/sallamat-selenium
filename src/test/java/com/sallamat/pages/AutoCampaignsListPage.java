package com.sallamat.pages;

import com.sallamat.core.Page;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * صفحة قائمة الحملات التلقائية: مربع البحث + الفلاتر
 * (الحالة / الحدث / حالة القالب / نطاق التاريخ / الترتيب الزمني) + الجدول.
 * كل المنطق المشترك موجود في CampaignsListPage.
 */
public class AutoCampaignsListPage extends CampaignsListPage {

    public static final String URL = "https://demo.sallamaat.com/automated-campaigns";

    /** أعمدة جدول الحملات التلقائية (رقم الـ td – بيبدأ من 1) */
    public static final class COLUMN {
        public static final int SERIAL = 2;           // الرقم التسلسلي
        public static final int NAME = 3;             // اسم الحملة
        public static final int STATUS = 4;           // الحالة (زرار تشغيل / إيقاف)
        public static final int CUSTOMERS_COUNT = 5;  // عدد العملاء
        public static final int EVENT = 6;            // الحدث
        public static final int TEMPLATE = 7;         // القالب
        public static final int TEMPLATE_STATUS = 8;  // حالة القالب
        public static final int CREATED_AT = 9;       // تاريخ الإنشاء
        private COLUMN() {}
    }

    /**
     * فلتر "الحالة" ➜ قيمة status في الـ API + نص الزرار اللي بيظهر في عمود الحالة.
     * الحملة المفعّلة بيظهر عليها "إيقاف" (عشان توقفها)، والباقي "تشغيل".
     */
    public record StatusInfo(String api, String button) {}

    public static final Map<String, StatusInfo> STATUS = new LinkedHashMap<>();
    static {
        STATUS.put("مفعلة", new StatusInfo("active", "إيقاف"));
        STATUS.put("غير مفعلة", new StatusInfo("inactive", "تشغيل"));
        STATUS.put("متوقفة", new StatusInfo("stopped", "تشغيل"));
    }

    /** اختيارات فلتر "حالة القالب" (لاحظ: "متوقف مؤقتاً" بالتنوين هنا – في اليدوية من غير تنوين) */
    public static final List<String> TEMPLATE_STATUSES = List.of("معتمد", "قيد الانتظار", "مرفوض", "متوقف مؤقتاً", "معطل");

    /** اختيارات فلتر "الحدث" */
    public static final List<String> EVENTS = List.of("تم إنشاء عميل", "إنشاء سلة مشتريات متروكة", "تم إنشاء طلب", "تحديث حالة الطلب");

    /** حالات الطلب اللي بتظهر في قائمة الحدث تحت "تحديث حالة الطلب" */
    public static final List<String> ORDER_STATUSES = List.of(
            "بإنتظار الدفع", "بإنتظار المراجعة", "قيد التنفيذ", "تم التنفيذ", "جاري التوصيل",
            "تم التوصيل", "تم الشحن", "ملغي", "مسترجع", "قيد الإسترجاع", "طلب عرض سعر");

    public AutoCampaignsListPage(Page page) {
        super(page, new Config(URL, "/api/automated-campaigns?", "ابحث باسم الحملة ...", COLUMN.NAME));
    }

    @Override
    protected Map<String, Integer> tableColumns() {
        return columns("name", COLUMN.NAME, "status", COLUMN.STATUS, "event", COLUMN.EVENT,
                "template", COLUMN.TEMPLATE, "templateStatus", COLUMN.TEMPLATE_STATUS, "createdAt", COLUMN.CREATED_AT);
    }
}
