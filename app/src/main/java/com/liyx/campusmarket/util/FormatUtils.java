package com.liyx.campusmarket.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Pattern;

public final class FormatUtils {
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private FormatUtils() {}

    public static String formatMoney(double value) {
        return new BigDecimal(String.valueOf(value))
                .setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public static String formatTime(long timestamp) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(new Date(timestamp));
    }

    public static boolean isValidPhone(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone.trim()).matches();
    }

    /** 返回 null 表示校验通过，否则返回具体错误提示。 */
    public static String validateProduct(String name, String priceText, String category) {
        if (name == null || name.trim().isEmpty()) {
            return "商品名称不能为空";
        }
        if (name.trim().length() < 2 || name.trim().length() > 40) {
            return "商品名称长度应为 2~40 个字";
        }
        if (priceText == null || priceText.trim().isEmpty()) {
            return "商品价格不能为空";
        }
        try {
            double price = Double.parseDouble(priceText.trim());
            if (Double.isNaN(price) || Double.isInfinite(price) || price <= 0 || price > 1000000) {
                return "价格必须大于 0 且不超过 1000000";
            }
            BigDecimal bd = new BigDecimal(priceText.trim());
            if (bd.scale() > 2) {
                return "价格最多保留两位小数";
            }
        } catch (NumberFormatException e) {
            return "价格格式不正确，请输入数字";
        }
        if (category == null || category.trim().isEmpty() || "全部".equals(category)) {
            return "请选择有效的商品分类";
        }
        return null;
    }
}
