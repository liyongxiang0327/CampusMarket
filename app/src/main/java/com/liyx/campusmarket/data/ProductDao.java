package com.liyx.campusmarket.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.liyx.campusmarket.data.model.Product;
import com.liyx.campusmarket.util.FormatUtils;
import com.liyx.campusmarket.util.NotifyHelper;

import java.util.ArrayList;
import java.util.List;

public class ProductDao {
    private final DBHelper helper;
    private final Context appContext;

    public ProductDao(Context context) {
        this.helper = DBHelper.getInstance(context);
        this.appContext = context.getApplicationContext();
    }

    private ContentValues toValues(Product p) {
        String err = FormatUtils.validateProduct(p.name, String.valueOf(p.price), p.category);
        if (err != null) throw new IllegalArgumentException(err);
        ContentValues cv = new ContentValues();
        cv.put("name", p.name.trim());
        cv.put("price", p.price);
        cv.put("category", p.category);
        cv.put("condition_level", p.conditionLevel == null ? "95新" : p.conditionLevel);
        cv.put("description", p.description == null ? "" : p.description.trim());
        cv.put("cover_path", p.coverPath == null ? "" : p.coverPath);
        cv.put("seller_id", p.sellerId);
        cv.put("status", p.status == null ? "在售" : p.status);
        if (p.createdAt <= 0) p.createdAt = System.currentTimeMillis();
        cv.put("created_at", p.createdAt);
        return cv;
    }

    public long insertProduct(Product p) {
        long id = helper.getWritableDatabase().insertOrThrow(DbContract.PRODUCT, null, toValues(p));
        NotifyHelper.notifyDataChanged(appContext, "product");
        return id;
    }

    public int updateProduct(Product p) {
        int rows = helper.getWritableDatabase().update(DbContract.PRODUCT, toValues(p),
                "id=?", new String[]{String.valueOf(p.id)});
        if (rows > 0) NotifyHelper.notifyDataChanged(appContext, "product");
        return rows;
    }

    public int updateStatus(long productId, String status) {
        ContentValues cv = new ContentValues();
        cv.put("status", status);
        int rows = helper.getWritableDatabase().update(DbContract.PRODUCT, cv, "id=?",
                new String[]{String.valueOf(productId)});
        if (rows > 0) NotifyHelper.notifyDataChanged(appContext, "product");
        return rows;
    }

    public int deleteProduct(long productId) {
        int rows = helper.getWritableDatabase().delete(DbContract.PRODUCT, "id=?",
                new String[]{String.valueOf(productId)});
        if (rows > 0) {
            NotifyHelper.notifyDataChanged(appContext, "product");
            NotifyHelper.notifyDataChanged(appContext, "cart");
        }
        return rows;
    }

    public Product getById(long id) {
        String sql = "SELECT p.*, u.nickname AS seller_name, u.phone AS seller_phone "
                + "FROM product p LEFT JOIN user u ON p.seller_id = u.id WHERE p.id=?";
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql, new String[]{String.valueOf(id)})) {
            return c.moveToFirst() ? readProduct(c) : null;
        }
    }

    public List<Product> queryProducts(String keyword, String category, String sortMode,
                                       Long sellerId, String status) {
        StringBuilder sql = new StringBuilder(
                "SELECT p.*, u.nickname AS seller_name, u.phone AS seller_phone "
                        + "FROM product p LEFT JOIN user u ON p.seller_id = u.id WHERE 1=1 ");
        List<String> args = new ArrayList<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append("AND (p.name LIKE ? OR p.description LIKE ?) ");
            String kw = "%" + keyword.trim() + "%";
            args.add(kw);
            args.add(kw);
        }
        if (category != null && !category.isEmpty() && !"全部".equals(category)) {
            sql.append("AND p.category=? ");
            args.add(category);
        }
        if (status != null && !status.isEmpty()) {
            sql.append("AND p.status=? ");
            args.add(status);
        }
        if (sellerId != null) {
            sql.append("AND p.seller_id=? ");
            args.add(String.valueOf(sellerId));
        }
        if ("价格从低到高".equals(sortMode)) {
            sql.append("ORDER BY p.price ASC, p.id DESC");
        } else if ("价格从高到低".equals(sortMode)) {
            sql.append("ORDER BY p.price DESC, p.id DESC");
        } else {
            sql.append("ORDER BY p.id DESC");
        }
        List<Product> list = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]))) {
            while (c.moveToNext()) list.add(readProduct(c));
        }
        return list;
    }

    public long countOnSale() {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT COUNT(*) FROM product WHERE status='在售'", null)) {
            return c.moveToFirst() ? c.getLong(0) : 0L;
        }
    }

    private Product readProduct(Cursor c) {
        Product p = new Product();
        p.id = c.getLong(c.getColumnIndexOrThrow("id"));
        p.name = c.getString(c.getColumnIndexOrThrow("name"));
        p.price = c.getDouble(c.getColumnIndexOrThrow("price"));
        p.category = c.getString(c.getColumnIndexOrThrow("category"));
        p.conditionLevel = c.getString(c.getColumnIndexOrThrow("condition_level"));
        p.description = c.getString(c.getColumnIndexOrThrow("description"));
        p.coverPath = c.getString(c.getColumnIndexOrThrow("cover_path"));
        p.sellerId = c.getLong(c.getColumnIndexOrThrow("seller_id"));
        int nameIdx = c.getColumnIndex("seller_name");
        p.sellerName = nameIdx >= 0 ? c.getString(nameIdx) : "";
        int phoneIdx = c.getColumnIndex("seller_phone");
        p.sellerPhone = phoneIdx >= 0 ? c.getString(phoneIdx) : "";
        p.status = c.getString(c.getColumnIndexOrThrow("status"));
        p.createdAt = c.getLong(c.getColumnIndexOrThrow("created_at"));
        return p;
    }
}
