package com.sallamat.pages;

import com.sallamat.core.Page;

import java.util.Map;

/**
 * صفحة قائمة الحملات اليدوية: مربع البحث + الفلاتر
 * (الحالة / القالب / حالة القالب / المجموعة / نطاق التاريخ / الترتيب الزمني) + الجدول.
 * كل المنطق المشترك موجود في CampaignsListPage.
 */
public class ManualCampaignsListPage extends CampaignsListPage {

    public static final String URL = "https://demo.sallamaat.com/manual-campaigns";

    /** أعمدة جدول الحملات اليدوية (رقم الـ td – بيبدأ من 1) */
    public static final class COLUMN {
        public static final int NAME = 2;             // اسم الحملة
        public static final int SEND_DATE = 3;        // تاريخ الإرسال
        public static final int CUSTOMERS_COUNT = 4;  // عدد العملاء
        public static final int STATUS = 5;           // الحالة
        public static final int STATUS_ACTION = 6;    // إجراء الحالة
        public static final int TEMPLATE = 7;         // القالب
        public static final int TEMPLATE_STATUS = 8;  // حالة القالب
        public static final int GROUP = 9;            // المجموعة
        private COLUMN() {}
    }

    public ManualCampaignsListPage(Page page) {
        super(page, new Config(URL, "/api/campaign?", "البحث باسم الحملة...", COLUMN.NAME));
    }

    @Override
    protected Map<String, Integer> tableColumns() {
        return columns("name", COLUMN.NAME, "date", COLUMN.SEND_DATE, "status", COLUMN.STATUS,
                "template", COLUMN.TEMPLATE, "templateStatus", COLUMN.TEMPLATE_STATUS, "group", COLUMN.GROUP);
    }
}
