package com.liyx.campusmarket;

import android.app.Application;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

import androidx.appcompat.app.AppCompatDelegate;

import com.liyx.campusmarket.data.DBHelper;
import com.liyx.campusmarket.data.SeedData;
import com.liyx.campusmarket.util.PrefUtils;

public class App extends Application {
    public static final String CHANNEL_ID = "market_remind_channel";

    @Override
    public void onCreate() {
        super.onCreate();
        AppCompatDelegate.setDefaultNightMode(PrefUtils.isDarkMode(this)
                ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        createNotificationChannel();
        DBHelper.getInstance(this).getWritableDatabase();
        SeedData.ensureSeed(this);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "校园集市交易提醒", NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("定时检查购物车待结算商品并发送提醒");
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(channel);
        }
    }
}
