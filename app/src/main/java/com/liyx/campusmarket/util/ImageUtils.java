package com.liyx.campusmarket.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.widget.ImageView;

import com.liyx.campusmarket.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class ImageUtils {
    private ImageUtils() {}

    public static String saveBitmapToCover(Context ctx, Bitmap src) throws Exception {
        Bitmap scaled = scaleDown(src, 1080);
        File dir = new File(ctx.getFilesDir(), "covers");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("无法创建图片目录");
        }
        String name = "cover_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA)
                .format(new Date()) + "_" + (int) (Math.random() * 1000) + ".jpg";
        File out = new File(dir, name);
        try (FileOutputStream fos = new FileOutputStream(out)) {
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos);
        }
        return out.getAbsolutePath();
    }

    public static String compressAndSaveUri(Context ctx, Uri uri) throws Exception {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        int maxDim = Math.max(bounds.outWidth, bounds.outHeight);
        while (maxDim / sample > 2160) sample *= 2;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap bmp;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            bmp = BitmapFactory.decodeStream(in, null, opts);
        }
        if (bmp == null) throw new IllegalArgumentException("图片解码失败");
        return saveBitmapToCover(ctx, bmp);
    }

    public static Bitmap scaleDown(Bitmap src, int maxEdge) {
        int w = src.getWidth();
        int h = src.getHeight();
        if (Math.max(w, h) <= maxEdge) return src;
        float ratio = (float) maxEdge / Math.max(w, h);
        return Bitmap.createScaledBitmap(src, (int) (w * ratio), (int) (h * ratio), true);
    }

    public static void loadCover(ImageView iv, String coverPath) {
        if (coverPath != null && coverPath.startsWith("res:")) {
            String name = coverPath.substring(4);
            int resId = iv.getContext().getResources()
                    .getIdentifier(name, "drawable", iv.getContext().getPackageName());
            if (resId != 0) {
                iv.setImageResource(resId);
                return;
            }
        } else if (coverPath != null && !coverPath.isEmpty()) {
            File f = new File(coverPath);
            if (f.exists()) {
                Bitmap bmp = BitmapFactory.decodeFile(f.getAbsolutePath());
                if (bmp != null) {
                    iv.setImageBitmap(bmp);
                    return;
                }
            }
        }
        iv.setImageResource(R.drawable.ic_placeholder_cover);
    }
}
