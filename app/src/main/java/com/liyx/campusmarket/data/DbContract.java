package com.liyx.campusmarket.data;

/**
 * 数据库表名与列名常量。
 * 注意：order 是 SQL 保留关键字，统一使用双引号包裹后的表名 ORDER_TABLE。
 */
public final class DbContract {
    private DbContract() {}

    public static final String DB_NAME = "campus_market.db";
    public static final int DB_VERSION = 1;

    public static final String USER = "user";
    public static final String PRODUCT = "product";
    public static final String CART = "cart";
    public static final String ORDER_TABLE = "\"order\"";
    public static final String ORDER_ITEM = "order_item";
}
