package com.liyx.campusmarket.service;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.liyx.campusmarket.App;
import com.liyx.campusmarket.R;
import com.liyx.campusmarket.data.CartDao;
import com.liyx.campusmarket.data.ProductDao;
import com.liyx.campusmarket.receiver.DataChangeReceiver;
import com.liyx.campusmarket.ui.MainActivity;
import com.liyx.campusmarket.util.NotifyHelper;
import com.liyx.campusmarket.util.PrefUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class ReminderService extends Service {
    public static final String ACTION_RUN_NOW = "com.liyx.campusmarket.action.RUN_CHECK_NOW";
    public static final String TAG = "LYX_CampusMarket";
    private ScheduledExecutorService executor;

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d(TAG, "ReminderService -> onCreate");
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(1001, buildForegroundNotice("后台定时提醒服务已启动"));
        String now = new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date());
        getSharedPreferences("settings_sp", MODE_PRIVATE).edit()
                .putBoolean("service_running", true)
                .putString("last_service_event", now + " Service 已启动（startForeground 常驻前台）").apply();

        // 立即检查一次购物车，让教师在演示时马上能看到结果
        checkAndNotify();

        if (executor == null) {
            int period = Math.max(1, PrefUtils.getRemindIntervalMin(this));
            executor = Executors.newSingleThreadScheduledExecutor();
            executor.scheduleWithFixedDelay(this::checkAndNotify, period, period, TimeUnit.MINUTES);
        }
        return START_STICKY;
    }

    private void checkAndNotify() {
        try {
            long uid = PrefUtils.getLoginUserId(this);
            CartDao cartDao = new CartDao(this);
            ProductDao productDao = new ProductDao(this);
            String message;
            if (uid > 0) {
                int cartCount = cartDao.countItems(uid);
                message = cartCount > 0
                        ? "您的购物车中还有 " + cartCount + " 件商品待结算，别让好物被别人买走！"
                        : "购物车已清空，广场当前有 " + productDao.countOnSale() + " 件在售好物！";
            } else {
                message = "广场当前共有 " + productDao.countOnSale() + " 件在售商品，欢迎选购！";
            }
            String time = new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date());
            getSharedPreferences("settings_sp", MODE_PRIVATE).edit()
                    .putString("last_service_check", time + " 执行定时检查：" + message).apply();

            // 服务通过广播把提醒交给 DataChangeReceiver 发通知，体现 Service + 广播协同
            Intent notifyIntent = new Intent(this, DataChangeReceiver.class);
            notifyIntent.setAction(NotifyHelper.ACTION_DATA_CHANGED);
            notifyIntent.putExtra(NotifyHelper.EXTRA_CHANGE_TYPE, "service_remind");
            notifyIntent.putExtra("notify_message", message);
            sendBroadcast(notifyIntent);
            Log.d(TAG, "ReminderService 执行检查并发出广播: " + message);
        } catch (Exception e) {
            Log.e(TAG, "ReminderService 检查异常", e);
        }
    }

    private Notification buildForegroundNotice(String text) {
        Intent openIntent = new Intent(this, MainActivity.class);
        PendingIntent pi = PendingIntent.getActivity(this, 0, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new NotificationCompat.Builder(this, App.CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("校园集市")
                .setContentText(text)
                .setContentIntent(pi)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build();
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
        stopForeground(true);
        String now = new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date());
        getSharedPreferences("settings_sp", MODE_PRIVATE).edit()
                .putBoolean("service_running", false)
                .putString("last_service_event", now + " Service onDestroy 已停止并关闭线程池").apply();
        Log.d(TAG, "ReminderService -> onDestroy");
        super.onDestroy();
    }
}
