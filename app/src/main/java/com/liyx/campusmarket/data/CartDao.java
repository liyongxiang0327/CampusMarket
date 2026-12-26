package com.liyx.campusmarket.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

import com.liyx.campusmarket.data.model.CartItem;
import com.liyx.campusmarket.util.NotifyHelper;

import java.util.ArrayList;
import java.util.List;

public class CartDao {
    private final DBHelper helper;
    private final Context appContext;

    public CartDao(Context context) {
        this.helper = DBHelper.getInstance(context);
        this.appContext = context.getApplicationContext();
    }

    /** 返回 null 表示加入成功，否则返回不可加入的原因。 */
    public String addToCart(long userId, long productId) {
        String checkSql = "SELECT seller_id, status FROM product WHERE id=?";
        long sellerId;
        String status;
        try (Cursor c = helper.getReadableDatabase().rawQuery(checkSql, new String[]{String.valueOf(productId)})) {
            if (!c.moveToFirst()) return "商品不存在或已删除";
            sellerId = c.getLong(0);
            status = c.getString(1);
        }
        if (sellerId == userId) return "这是你自己发布的商品，无需购买";
        if (!"在售".equals(status)) return "该商品当前不可购买（" + status + "）";

        // 兼容 API 24 的旧版 SQLite：先查后改，避免使用 3.24+ 的 UPSERT 语法
        long existingId = -1;
        int oldQty = 0;
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id, quantity FROM cart WHERE user_id=? AND product_id=?",
                new String[]{String.valueOf(userId), String.valueOf(productId)})) {
            if (c.moveToFirst()) {
                existingId = c.getLong(0);
                oldQty = c.getInt(1);
            }
        }
        ContentValues cv = new ContentValues();
        if (existingId > 0) {
            cv.put("quantity", Math.min(99, oldQty + 1));
            cv.put("checked", 1);
            helper.getWritableDatabase().update(DbContract.CART, cv, "id=?",
                    new String[]{String.valueOf(existingId)});
        } else {
            cv.put("user_id", userId);
            cv.put("product_id", productId);
            cv.put("quantity", 1);
            cv.put("checked", 1);
            helper.getWritableDatabase().insertOrThrow(DbContract.CART, null, cv);
        }
        NotifyHelper.notifyDataChanged(appContext, "cart");
        return null;
    }

    public void changeQuantity(long cartId, int delta) {
        helper.getWritableDatabase().execSQL(
                "UPDATE cart SET quantity = MAX(1, MIN(99, quantity + ?)) WHERE id=?",
                new Object[]{delta, cartId});
        NotifyHelper.notifyDataChanged(appContext, "cart");
    }

    public void setChecked(long cartId, boolean checked) {
        ContentValues cv = new ContentValues();
        cv.put("checked", checked ? 1 : 0);
        helper.getWritableDatabase().update(DbContract.CART, cv, "id=?",
                new String[]{String.valueOf(cartId)});
        NotifyHelper.notifyDataChanged(appContext, "cart");
    }

    public void setAllChecked(long userId, boolean checked) {
        ContentValues cv = new ContentValues();
        cv.put("checked", checked ? 1 : 0);
        helper.getWritableDatabase().update(DbContract.CART, cv, "user_id=?",
                new String[]{String.valueOf(userId)});
        NotifyHelper.notifyDataChanged(appContext, "cart");
    }

    public int deleteCartItem(long cartId) {
        int rows = helper.getWritableDatabase().delete(DbContract.CART, "id=?",
                new String[]{String.valueOf(cartId)});
        if (rows > 0) NotifyHelper.notifyDataChanged(appContext, "cart");
        return rows;
    }

    public List<CartItem> getCartItems(long userId) {
        String sql = "SELECT c.id AS cid, c.user_id, c.quantity, c.checked, "
                + "p.id AS pid, p.name, p.price, p.cover_path, p.status "
                + "FROM cart c JOIN product p ON c.product_id = p.id "
                + "WHERE c.user_id=? ORDER BY c.id DESC";
        List<CartItem> list = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(userId)})) {
            while (c.moveToNext()) {
                CartItem item = new CartItem();
                item.id = c.getLong(c.getColumnIndexOrThrow("cid"));
                item.userId = c.getLong(c.getColumnIndexOrThrow("user_id"));
                item.quantity = c.getInt(c.getColumnIndexOrThrow("quantity"));
                item.checked = c.getInt(c.getColumnIndexOrThrow("checked")) == 1;
                item.productId = c.getLong(c.getColumnIndexOrThrow("pid"));
                item.productName = c.getString(c.getColumnIndexOrThrow("name"));
                item.price = c.getDouble(c.getColumnIndexOrThrow("price"));
                item.coverPath = c.getString(c.getColumnIndexOrThrow("cover_path"));
                item.productStatus = c.getString(c.getColumnIndexOrThrow("status"));
                list.add(item);
            }
        }
        return list;
    }

    public int countItems(long userId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT COALESCE(SUM(quantity),0) FROM cart WHERE user_id=?",
                new String[]{String.valueOf(userId)})) {
            return c.moveToFirst() ? c.getInt(0) : 0;
        }
    }
}
