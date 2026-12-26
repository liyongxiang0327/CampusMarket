package com.liyx.campusmarket;

import static org.junit.Assert.*;

import com.liyx.campusmarket.util.FormatUtils;
import com.liyx.campusmarket.util.SecurityUtils;

import org.junit.Test;

public class MarketLogicUnitTest {

    @Test
    public void validateProduct_acceptsLegalInput() {
        assertNull(FormatUtils.validateProduct("蓝牙耳机", "159.90", "数码电子"));
    }

    @Test
    public void validateProduct_rejectsIllegalInput() {
        assertNotNull(FormatUtils.validateProduct("", "10", "教材书籍"));
        assertNotNull(FormatUtils.validateProduct("台灯", "-5", "生活用品"));
        assertNotNull(FormatUtils.validateProduct("台灯", "0", "生活用品"));
        assertNotNull(FormatUtils.validateProduct("台灯", "abc", "生活用品"));
        assertNotNull(FormatUtils.validateProduct("台灯", "12.345", "生活用品"));
        assertNotNull(FormatUtils.validateProduct("台灯", "12", "全部"));
    }

    @Test
    public void phoneValidation_matchesMainlandFormat() {
        assertTrue(FormatUtils.isValidPhone("13800001234"));
        assertFalse(FormatUtils.isValidPhone("12345678901"));
        assertFalse(FormatUtils.isValidPhone("1380000123"));
    }

    @Test
    public void moneyFormat_keepsTwoDecimals() {
        assertEquals("32.50", FormatUtils.formatMoney(32.5));
        assertEquals("10.01", FormatUtils.formatMoney(10.006));
    }

    @Test
    public void passwordHash_isDeterministicAndNotPlaintext() {
        String h1 = SecurityUtils.hashPassword("123456");
        String h2 = SecurityUtils.hashPassword("123456");
        assertEquals(h1, h2);
        assertEquals(64, h1.length());
        assertNotEquals("123456", h1);
        assertNotEquals(h1, SecurityUtils.hashPassword("123457"));
    }
}
