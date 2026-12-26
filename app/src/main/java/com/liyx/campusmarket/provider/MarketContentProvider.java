package com.liyx.campusmarket.provider;

import android.content.ContentProvider;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.UriMatcher;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liyx.campusmarket.data.DBHelper;
import com.liyx.campusmarket.data.DbContract;
import com.liyx.campusmarket.util.NotifyHelper;

public class MarketContentProvider extends ContentProvider {
    public static final String AUTHORITY = "com.liyx.campusmarket.provider";
    public static final Uri CONTENT_URI = NotifyHelper.PRODUCT_URI;

    private static final int PRODUCT_DIR = 1;
    private static final int PRODUCT_ITEM = 2;
    private static final int CART_DIR = 3;
    private static final int ORDER_DIR = 4;

    private static final UriMatcher MATCHER = new UriMatcher(UriMatcher.NO_MATCH);
    static {
        MATCHER.addURI(AUTHORITY, "product", PRODUCT_DIR);
        MATCHER.addURI(AUTHORITY, "product/#", PRODUCT_ITEM);
        MATCHER.addURI(AUTHORITY, "cart", CART_DIR);
        MATCHER.addURI(AUTHORITY, "order", ORDER_DIR);
    }

    private DBHelper dbHelper;

    @Override
    public boolean onCreate() {
        dbHelper = DBHelper.getInstance(getContext());
        return true;
    }

    @Override
    public String getType(@NonNull Uri uri) {
        int code = MATCHER.match(uri);
        if (code == PRODUCT_DIR) return "vnd.android.cursor.dir/vnd.com.liyx.campusmarket.product";
        if (code == PRODUCT_ITEM) return "vnd.android.cursor.item/vnd.com.liyx.campusmarket.product";
        return "vnd.android.cursor.dir/vnd.com.liyx.campusmarket.record";
    }

    @Nullable
    @Override
    public Cursor query(@NonNull Uri uri, @Nullable String[] projection, @Nullable String selection,
                        @Nullable String[] selectionArgs, @Nullable String sortOrder) {
        String table;
        String where = selection;
        int code = MATCHER.match(uri);
        if (code == PRODUCT_ITEM) {
            table = DbContract.PRODUCT;
            String id = String.valueOf(ContentUris.parseId(uri));
            where = "id=?" + (selection != null ? " AND (" + selection + ")" : "");
            selectionArgs = mergeArgs(id, selectionArgs);
        } else if (code == PRODUCT_DIR) {
            table = DbContract.PRODUCT;
        } else if (code == CART_DIR) {
            table = DbContract.CART;
        } else if (code == ORDER_DIR) {
            table = DbContract.ORDER_TABLE;
        } else {
            throw new IllegalArgumentException("未知 URI: " + uri);
        }
        Cursor cursor = dbHelper.getReadableDatabase().query(
                table, projection, where, selectionArgs, null, null, sortOrder);
        cursor.setNotificationUri(getContext().getContentResolver(), uri);
        return cursor;
    }

    @Nullable
    @Override
    public Uri insert(@NonNull Uri uri, @Nullable ContentValues values) {
        int code = MATCHER.match(uri);
        String table = code == PRODUCT_DIR ? DbContract.PRODUCT
                : code == CART_DIR ? DbContract.CART
                : code == ORDER_DIR ? DbContract.ORDER_TABLE : null;
        if (table == null || values == null) throw new IllegalArgumentException("不支持插入: " + uri);
        long id = dbHelper.getWritableDatabase().insertOrThrow(table, null, values);
        notifyAndBroadcast();
        return ContentUris.withAppendedId(uri, id);
    }

    @Override
    public int update(@NonNull Uri uri, @Nullable ContentValues values, @Nullable String selection,
                      @Nullable String[] selectionArgs) {
        int code = MATCHER.match(uri);
        String table = code == PRODUCT_DIR || code == PRODUCT_ITEM ? DbContract.PRODUCT
                : code == CART_DIR ? DbContract.CART : DbContract.ORDER_TABLE;
        if (code == PRODUCT_ITEM) {
            String id = String.valueOf(ContentUris.parseId(uri));
            selection = "id=?";
            selectionArgs = new String[]{id};
        }
        int rows = dbHelper.getWritableDatabase().update(table, values, selection, selectionArgs);
        if (rows > 0) notifyAndBroadcast();
        return rows;
    }

    @Override
    public int delete(@NonNull Uri uri, @Nullable String selection, @Nullable String[] selectionArgs) {
        int code = MATCHER.match(uri);
        String table = code == PRODUCT_DIR || code == PRODUCT_ITEM ? DbContract.PRODUCT
                : code == CART_DIR ? DbContract.CART : DbContract.ORDER_TABLE;
        if (code == PRODUCT_ITEM) {
            String id = String.valueOf(ContentUris.parseId(uri));
            selection = "id=?";
            selectionArgs = new String[]{id};
        }
        int rows = dbHelper.getWritableDatabase().delete(table, selection, selectionArgs);
        if (rows > 0) {
            notifyAndBroadcast();
            // 删除商品会级联删除购物车项，同步刷新购物车监听者
            getContext().getContentResolver().notifyChange(NotifyHelper.CART_URI, null);
        }
        return rows;
    }

    private String[] mergeArgs(String id, String[] oldArgs) {
        int len = oldArgs == null ? 0 : oldArgs.length;
        String[] merged = new String[len + 1];
        merged[0] = id;
        if (len > 0) System.arraycopy(oldArgs, 0, merged, 1, len);
        return merged;
    }

    private void notifyAndBroadcast() {
        getContext().getContentResolver().notifyChange(CONTENT_URI, null);
        NotifyHelper.sendChangeBroadcast(getContext(), "product");
    }
}
