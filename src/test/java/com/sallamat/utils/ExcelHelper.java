package com.sallamat.utils;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** ملف الإكسل بتاع رفع العملاء (Apache POI بدل exceljs) */
public final class ExcelHelper {

    private ExcelHelper() {}

    public record CustomerRow(String name, String phone, String localPhone, String countryCode, String email, String gender) {
        /** phone = 9665XXXXXXXX | localPhone = 5XXXXXXXX (9 أرقام) | countryCode = 966 */
        String field(String key) {
            return switch (key) {
                case "name" -> name;
                case "phone" -> phone;
                case "localPhone" -> localPhone;
                case "countryCode" -> countryCode;
                case "email" -> email;
                case "gender" -> gender;
                default -> "";
            };
        }
    }

    public record FillResult(List<String> headers, List<Map<String, String>> rows) {}

    /** بيربط اسم العمود بالحقل (عربي أو إنجليزي) */
    static String matchField(String header) {
        String h = header.toLowerCase().trim();
        // عمود كود الدولة لازم يتشيك قبل الهاتف
        if (h.matches(".*(كود|رمز|مفتاح|دولة|country|code|dial).*")) return "countryCode";
        if (h.matches(".*(هاتف|جوال|موبايل|phone|mobile).*")) return "phone";
        if (h.matches(".*(بريد|ايميل|إيميل|email|mail).*")) return "email";
        if (h.matches(".*(اسم|name|جهة).*")) return "name";
        if (h.matches(".*(نوع|جنس|gender).*")) return "gender";
        if (h.matches(".*(مدينة|city).*")) return "city";
        if (h.matches(".*(ملاحظ|note).*")) return "notes";
        return null;
    }

    // بادئات موبايل سعودية صحيحة
    private static final String[] SA_MOBILE_PREFIXES = {"50", "53", "54", "55", "56", "58", "59"};
    // نفس القيم اللي في الـ dropdown بتاع عمود "النوع" في القالب (بالظبط: "انثي" بالياء)
    public static final String[] GENDERS = {"ذكر", "انثي"};

    /** عملاء بأرقام موبايل سعودية صحيحة ومختلفة كل رن */
    public static List<CustomerRow> generateCustomers(int count) {
        String stamp = String.valueOf(System.currentTimeMillis());
        stamp = stamp.substring(stamp.length() - 6);
        Random rnd = new Random();
        List<CustomerRow> out = new ArrayList<>();
        for (int i = 1; i <= count; i++) {
            String prefix = SA_MOBILE_PREFIXES[rnd.nextInt(SA_MOBILE_PREFIXES.length)];
            String rest = String.valueOf(1_000_000 + rnd.nextInt(8_999_999));   // 7 أرقام
            String local = prefix + rest;
            out.add(new CustomerRow("Auto Customer " + stamp + "_" + i, "966" + local, local, "966",
                    "auto.customer." + stamp + "." + i + "@example.com", GENDERS[rnd.nextInt(GENDERS.length)]));
        }
        return out;
    }

    /**
     * بيفتح القالب اللي اتنزل، يقرا الهيدر، ويملى الصفوف من الصف التاني بالداتا حسب اسم كل عمود،
     * ويحفظه في outputPath.
     */
    public static FillResult fillCustomersTemplate(Path templatePath, Path outputPath, List<CustomerRow> customers) {
        try (InputStream in = Files.newInputStream(templatePath); Workbook wb = WorkbookFactory.create(in)) {
            Sheet sheet = wb.getSheetAt(0);
            if (sheet == null) throw new IllegalStateException("No worksheet found in " + templatePath);

            DataFormatter fmt = new DataFormatter();
            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            if (headerRow == null) throw new IllegalStateException("Excel template has no header row");
            int headerIndex = headerRow.getRowNum();

            List<Integer> cols = new ArrayList<>();
            List<String> titles = new ArrayList<>();
            List<String> fields = new ArrayList<>();
            for (Cell cell : headerRow) {
                String title = fmt.formatCellValue(cell).trim();
                if (title.isEmpty()) continue;
                cols.add(cell.getColumnIndex());
                titles.add(title);
                fields.add(matchField(title));
            }
            if (titles.isEmpty()) throw new IllegalStateException("Excel template has no header row");

            // مسح أي صفوف مثال تحت الهيدر
            for (int r = sheet.getLastRowNum(); r > headerIndex; r--) {
                Row row = sheet.getRow(r);
                if (row != null) sheet.removeRow(row);
            }

            // لو في عمود منفصل لكود الدولة ➜ الهاتف من غير الكود (5XXXXXXXX)
            if (fields.contains("countryCode")) {
                for (int i = 0; i < fields.size(); i++) if ("phone".equals(fields.get(i))) fields.set(i, "localPhone");
            }

            List<Map<String, String>> written = new ArrayList<>();
            for (int i = 0; i < customers.size(); i++) {
                Row row = sheet.getRow(headerIndex + 1 + i);
                if (row == null) row = sheet.createRow(headerIndex + 1 + i);
                Map<String, String> record = new LinkedHashMap<>();
                for (int c = 0; c < cols.size(); c++) {
                    String field = fields.get(c);
                    String value = field == null ? "" : customers.get(i).field(field);
                    if (value == null) value = "";
                    Cell cell = row.getCell(cols.get(c));
                    if (cell == null) cell = row.createCell(cols.get(c));
                    cell.setCellValue(value);
                    record.put(titles.get(c), value);
                }
                written.add(record);
            }

            Files.createDirectories(outputPath.getParent());
            try (OutputStream out = Files.newOutputStream(outputPath)) {
                wb.write(out);
            }
            return new FillResult(titles, written);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
