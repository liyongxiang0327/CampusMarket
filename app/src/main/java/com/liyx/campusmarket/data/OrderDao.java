package com.liyx.campusmarket.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.liyx.campusmarket.data.model.CartItem;
import com.liyx.campusmarket.data.model.OrderItem;
import com.liyx.campusmarket.data.model.OrderRecord;
import com.liyx.campusmarket.util.FormatUtils;
import com.liyx.campusmarket.util.NotifyHelper;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class OrderDao {
    private final DBHelper helper;
    private final Context appContext;

    public OrderDao(Context context) {
        this.helper = DBHelper.getInstance(context);
        this.appContext = context.getApplicationContext();
    }

    /** 事务下单：写 order、写 order_item 快照、标记商品已售出、清理购物车，要么全成要么全回滚。 */
    public long createOrder(long userId, List<CartItem> items, String receiver, String phone, String address) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("没有可结算的商品");
        }
        if (receiver == null || receiver.trim().isEmpty()) {
            throw new IllegalArgumentException("收货人不能为空");
        }
        if (!FormatUtils.isValidPhone(phone)) {
            throw new IllegalArgumentException("联系电话格式不正确");
        }
        if (address == null || address.trim().length() < 4) {
            throw new IllegalArgumentException("收货地址至少填写 4 个字（如宿舍楼号）");
        }

        BigDecimal total = BigDecimal.ZERO;
        for (CartItem item : items) {
            if (!"在售".equals(item.productStatus)) {
                throw new IllegalArgumentException("商品「" + item.productName + "」已售出或下架");
            }
            total = total.add(BigDecimal.valueOf(item.price).multiply(BigDecimal.valueOf(item.quantity)));
        }

        SQLiteDatabase db = helper.getWritableDatabase();
        db.beginTransaction();
        long orderId;
        try {
            String orderNo = "LYX" + new SimpleDateFormat("yyyyMMddHHmmss", Locale.CHINA)
                    .format(new Date()) + (100 + (int) (System.currentTimeMillis() % 900));
            ContentValues cv = new ContentValues();
            cv.put("order_no", orderNo);
            cv.put("user_id", userId);
            cv.put("receiver", receiver.trim());
            cv.put("phone", phone.trim());
            cv.put("address", address.trim());
            cv.put("total_amount", total.doubleValue());
            cv.put("status", "待收货");
            cv.put("created_at", System.currentTimeMillis());
            orderId = db.insertOrThrow(DbContract.ORDER_TABLE, null, cv);

            for (CartItem item : items) {
                ContentValues ic = new ContentValues();
                ic.put("order_id", orderId);
                ic.put("product_id", item.productId);
                ic.put("product_name", item.productName);
                ic.put("price_snapshot", item.price);
                ic.put("quantity", item.quantity);
                ic.put("cover_snapshot", item.coverPath);
                db.insertOrThrow(DbContract.ORDER_ITEM, null, ic);

                db.execSQL("UPDATE product SET status='已售出' WHERE id=? AND status='在售'",
                        new Object[]{item.productId});
                if (item.id > 0) {
                    db.delete(DbContract.CART, "id=?", new String[]{String.valueOf(item.id)});
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        NotifyHelper.notifyDataChanged(appContext, "order");
        NotifyHelper.notifyDataChanged(appContext, "product");
        NotifyHelper.notifyDataChanged(appContext, "cart");
        return orderId;
    }

    public List<OrderRecord> getOrdersByUser(long userId) {
        List<OrderRecord> list = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT * FROM \"order\" WHERE user_id=? ORDER BY id DESC",
                new String[]{String.valueOf(userId)})) {
            while (c.moveToNext()) {
                OrderRecord o = readOrder(c);
                o.items = getOrderItems(o.id);
                list.add(o);
            }
        }
        return list;
    }

    public OrderRecord getOrderById(long orderId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT * FROM \"order\" WHERE id=?", new String[]{String.valueOf(orderId)})) {
            if (!c.moveToFirst()) return null;
            OrderRecord o = readOrder(c);
            o.items = getOrderItems(o.id);
            return o;
        }
    }

    public List<OrderItem> getOrderItems(long orderId) {
        List<OrderItem> list = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT * FROM order_item WHERE order_id=? ORDER BY id",
                new String[]{String.valueOf(orderId)})) {
            while (c.moveToNext()) {
                OrderItem it = new OrderItem();
                it.id = c.getLong(c.getColumnIndexOrThrow("id"));
                it.orderId = c.getLong(c.getColumnIndexOrThrow("order_id"));
                it.productId = c.getLong(c.getColumnIndexOrThrow("product_id"));
                it.productName = c.getString(c.getColumnIndexOrThrow("product_name"));
                it.priceSnapshot = c.getDouble(c.getColumnIndexOrThrow("price_snapshot"));
                it.quantity = c.getInt(c.getColumnIndexOrThrow("quantity"));
                it.coverSnapshot = c.getString(c.getColumnIndexOrThrow("cover_snapshot"));
                list.add(it);
            }
        }
        return list;
    }

    public int updateOrderStatus(long orderId, String status) {
        ContentValues cv = new ContentValues();
        cv.put("status", status);
        int rows = helper.getWritableDatabase().update(DbContract.ORDER_TABLE, cv, "id=?",
                new String[]{String.valueOf(orderId)});
        if (rows > 0) NotifyHelper.notifyDataChanged(appContext, "order");
        return rows;
    }

    private OrderRecord readOrder(Cursor c) {
        OrderRecord o = new OrderRecord();
        o.id = c.getLong(c.getColumnIndexOrThrow("id"));
        o.orderNo = c.getString(c.getColumnIndexOrThrow("order_no"));
        o.userId = c.getLong(c.getColumnIndexOrThrow("user_id"));
        o.receiver = c.getString(c.getColumnIndexOrThrow("receiver"));
        o.phone = c.getString(c.getColumnIndexOrThrow("phone"));
        o.address = c.getString(c.getColumnIndexOrThrow("address"));
        o.totalAmount = c.getDouble(c.getColumnIndexOrThrow("total_amount"));
        o.status = c.getString(c.getColumnIndexOrThrow("status"));
        o.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        return o;
    }
}
