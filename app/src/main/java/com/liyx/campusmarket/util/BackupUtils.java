package com.liyx.campusmarket.util;

import android.content.Context;
import android.database.Cursor;

import com.liyx.campusmarket.data.DBHelper;
import com.liyx.campusmarket.data.DbContract;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class BackupUtils {
    private BackupUtils() {}

    /** 将当前商品表导出为 JSON 文件，返回导出文件对象。 */
    public static File exportProducts(Context ctx) throws Exception {
        JSONArray arr = new JSONArray();
        try (Cursor c = DBHelper.getInstance(ctx).getReadableDatabase()
                .rawQuery("SELECT * FROM product ORDER BY id", null)) {
            int cols = c.getColumnCount();
            while (c.moveToNext()) {
                JSONObject obj = new JSONObject();
                for (int i = 0; i < cols; i++) {
                    String col = c.getColumnName(i);
                    if (c.getType(i) == Cursor.FIELD_TYPE_FLOAT) obj.put(col, c.getDouble(i));
                    else if (c.getType(i) == Cursor.FIELD_TYPE_INTEGER) obj.put(col, c.getLong(i));
                    else obj.put(col, c.getString(i));
                }
                arr.put(obj);
            }
        }
        JSONObject root = new JSONObject();
        root.put("app", "校园集市");
        root.put("author", "李勇翔 202434076224");
        root.put("exportedAt", FormatUtils.formatTime(System.currentTimeMillis()));
        root.put("products", arr);

        File dir = new File(ctx.getExternalFilesDir(null), "backup");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("无法创建备份目录");
        }
        File file = new File(dir, "market_backup.json");
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(root.toString(2).getBytes(StandardCharsets.UTF_8));
        }
        return file;
    }

    /** 从 JSON 备份恢复商品：按主键 id 存在则更新，不存在则插入，返回恢复条数。 */
    public static int importProducts(Context ctx, long currentUserId) throws Exception {
        File file = new File(new File(ctx.getExternalFilesDir(null), "backup"), "market_backup.json");
        if (!file.exists()) throw new IllegalArgumentException("尚未找到备份文件，请先点击“导出备份”");
        StringBuilder sb = new StringBuilder();
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = fis.read(buf)) != -1) sb.append(new String(buf, 0, n, StandardCharsets.UTF_8));
        }
        JSONArray arr = new JSONObject(sb.toString()).getJSONArray("products");
        android.database.sqlite.SQLiteDatabase db = DBHelper.getInstance(ctx).getWritableDatabase();
        int count = 0;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.getJSONObject(i);
            long id = o.getLong("id");
            android.content.ContentValues cv = new android.content.ContentValues();
            cv.put("name", o.getString("name"));
            cv.put("price", o.getDouble("price"));
            cv.put("category", o.getString("category"));
            cv.put("condition_level", o.getString("condition_level"));
            cv.put("description", o.optString("description", ""));
            cv.put("cover_path", o.optString("cover_path", ""));
            // 若原卖家在当前设备已被删除，则归属到当前登录用户名下
            long seller = o.getLong("seller_id");
            cv.put("seller_id", seller);
            cv.put("status", o.optString("status", "在售"));
            cv.put("created_at", o.optLong("created_at", System.currentTimeMillis()));
            int updated = db.update(DbContract.PRODUCT, cv, "id=?", new String[]{String.valueOf(id)});
            if (updated == 0) {
                long sellerExists = 0;
                try (Cursor c = db.rawQuery("SELECT id FROM user WHERE id=?", new String[]{String.valueOf(seller)})) {
                    if (c.moveToFirst()) sellerExists = c.getLong(0);
                }
                if (sellerExists == 0) cv.put("seller_id", currentUserId);
                db.insertOrThrow(DbContract.PRODUCT, null, cv);
            }
            count++;
        }
        NotifyHelper.notifyDataChanged(ctx, "product");
        return count;
    }
}
