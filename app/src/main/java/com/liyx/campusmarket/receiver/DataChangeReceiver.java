package com.liyx.campusmarket.receiver;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.liyx.campusmarket.App;
import com.liyx.campusmarket.R;
import com.liyx.campusmarket.util.NotifyHelper;
import com.liyx.campusmarket.util.PrefUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DataChangeReceiver extends BroadcastReceiver {
    private static final String TAG = "LYX_CampusMarket";

    @Override
    public void onReceive(Context context, Intent intent) {
        String type = intent.getStringExtra(NotifyHelper.EXTRA_CHANGE_TYPE);
        if (type == null) type = "unknown";
        String time = new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date());
        String info = time + " 收到「" + type + "」数据变更广播";
        Log.d(TAG, "DataChangeReceiver: " + info);

        // 把最近一次广播写入 SharedPreferences，供界面直接读取展示作为证据
        context.getSharedPreferences("settings_sp", Context.MODE_PRIVATE)
                .edit().putString("last_broadcast_info", info).apply();

        // Service 发来的提醒广播附带消息体，这里转成系统通知
        String message = intent.getStringExtra("notify_message");
        if (message != null && PrefUtils.isNotifyEnabled(context)) {
            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm != null) {
                NotificationCompat.Builder builder = new NotificationCompat.Builder(context, App.CHANNEL_ID)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle("校园集市提醒")
                        .setContentText(message)
                        .setAutoCancel(true)
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT);
                nm.notify(1002, builder.build());
            }
        }
    }
}
