package com.liyx.campusmarket.ui;

import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.service.ReminderService;
import com.liyx.campusmarket.util.BackupUtils;
import com.liyx.campusmarket.util.NotifyHelper;
import com.liyx.campusmarket.util.PrefUtils;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class SettingsActivity extends BaseActivity {
    private TextView tvServiceStatus, tvBroadcastInfo, tvBackupResult;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private final BroadcastReceiver localReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context context, Intent intent) {
            String type = intent.getStringExtra(NotifyHelper.EXTRA_CHANGE_TYPE);
            String time = new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date());
            tvBroadcastInfo.setText("最近广播（动态 Receiver 直接收到）：" + time + " / 类型=" + type);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        setupActionBar("设置与版权说明");

        SwitchCompat swDark = findViewById(R.id.swDarkMode);
        SwitchCompat swNotify = findViewById(R.id.swNotify);
        Spinner spSort = findViewById(R.id.spSettingSort);
        RadioGroup rg = findViewById(R.id.rgRemindInterval);
        tvServiceStatus = findViewById(R.id.tvServiceStatus);
        tvBroadcastInfo = findViewById(R.id.tvBroadcastInfo);
        tvBackupResult = findViewById(R.id.tvBackupResult);

        // SharedPreferences 读取初始值并监听修改
        swDark.setChecked(PrefUtils.isDarkMode(this));
        swDark.setOnCheckedChangeListener((btn, checked) -> {
            PrefUtils.setDarkMode(this, checked);
            AppCompatDelegate.setDefaultNightMode(checked
                    ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        });
        swNotify.setChecked(PrefUtils.isNotifyEnabled(this));
        swNotify.setOnCheckedChangeListener((btn, checked) -> PrefUtils.setNotifyEnabled(this, checked));

        String[] sorts = getResources().getStringArray(R.array.sort_modes);
        int idx = java.util.Arrays.asList(sorts).indexOf(PrefUtils.getSortMode(this));
        spSort.setSelection(Math.max(0, idx));
        spSort.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(android.widget.AdapterView<?> p, android.view.View v, int pos, long id) {
                PrefUtils.setSortMode(SettingsActivity.this, sorts[pos]);
            }
            @Override public void onNothingSelected(android.widget.AdapterView<?> p) {}
        });

        int minutes = PrefUtils.getRemindIntervalMin(this);
        rg.check(minutes <= 1 ? R.id.rbMin1 : (minutes == 30 ? R.id.rbMin30 : R.id.rbMin60));
        rg.setOnCheckedChangeListener((group, checkedId) -> {
            int m = checkedId == R.id.rbMin1 ? 1 : (checkedId == R.id.rbMin30 ? 30 : 60);
            PrefUtils.setRemindIntervalMin(this, m);
        });

        findViewById(R.id.btnStartService).setOnClickListener(v -> {
            Intent intent = new Intent(this, ReminderService.class);
            ContextCompat.startForegroundService(this, intent);
            toast("已发送前台服务启动请求");
            refreshStatusLater();
        });
        findViewById(R.id.btnStopService).setOnClickListener(v -> {
            stopService(new Intent(this, ReminderService.class));
            toast("已请求停止 ReminderService");
            refreshStatusLater();
        });
        findViewById(R.id.btnRunServiceNow).setOnClickListener(v -> {
            Intent intent = new Intent(this, ReminderService.class);
            intent.setAction(ReminderService.ACTION_RUN_NOW);
            ContextCompat.startForegroundService(this, intent);
            toast("服务已开始一次购物车检查，请下拉通知栏查看提醒");
            refreshStatusLater();
        });

        findViewById(R.id.btnExportBackup).setOnClickListener(v -> doExport());
        findViewById(R.id.btnImportBackup).setOnClickListener(v -> doImport());
        findViewById(R.id.btnProviderCrossTest).setOnClickListener(v -> showProviderCrossTest());
        findViewById(R.id.btnOpenNetwork).setOnClickListener(v ->
                startActivity(new Intent(this, NetworkActivity.class)));
    }

    private void refreshStatusLater() {
        handler.postDelayed(this::refreshServicePanel, 450);
    }

    private void refreshServicePanel() {
        android.content.SharedPreferences sp = getSharedPreferences("settings_sp", MODE_PRIVATE);
        boolean running = sp.getBoolean("service_running", false);
        String event = sp.getString("last_service_event", "尚未启动过服务");
        String lastCheck = sp.getString("last_service_check", "尚未执行检查");
        tvServiceStatus.setText("服务运行标记：" + (running ? "运行中（前台 Service）" : "未运行") + "\n" + event + "\n最近检查：" + lastCheck);
        if (!tvBroadcastInfo.getText().toString().contains("动态 Receiver")) {
            tvBroadcastInfo.setText("最近广播（清单 Receiver 写入）：" + sp.getString("last_broadcast_info", "暂无记录"));
        }
    }

    private void doExport() {
        try {
            File file = BackupUtils.exportProducts(this);
            long bytes = file.length();
            String time = new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date());
            tvBackupResult.setText("✔ " + time + " 数据导出成功，文件大小 " + bytes + " 字节\n保存路径：" + file.getAbsolutePath());
        } catch (Exception e) {
            tvBackupResult.setText("导出失败：" + e.getMessage());
        }
    }

    private void doImport() {
        try {
            int n = BackupUtils.importProducts(this, currentUid());
            String time = new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date());
            tvBackupResult.setText("✔ " + time + " 从备份恢复成功，共处理 " + n + " 条商品记录，已触发 notifyChange 与广播刷新列表");
        } catch (Exception e) {
            tvBackupResult.setText("恢复失败：" + e.getMessage());
        }
    }

    private void showProviderCrossTest() {
        Uri uri = Uri.parse("content://com.liyx.campusmarket.provider/product");
        String mime = getContentResolver().getType(uri);
        StringBuilder sb = new StringBuilder();
        sb.append("Authority：com.liyx.campusmarket.provider\nMIME：").append(mime).append("\n\n");
        try (Cursor c = getContentResolver().query(uri, new String[]{"name", "price", "status"}, null, null, "id DESC")) {
            int count = c != null ? c.getCount() : 0;
            sb.append("跨组件 query() 返回商品总数：").append(count).append("\n（前 5 条预览）\n");
            if (c != null) {
                int i = 0;
                while (c.moveToNext() && i < 5) {
                    sb.append("• ").append(c.getString(0)).append(" / ¥")
                            .append(c.getDouble(1)).append(" / ").append(c.getString(2)).append("\n");
                    i++;
                }
            }
        }
        sb.append("\n外部应用或 adb shell content query 亦可访问此 URI。");
        new AlertDialog.Builder(this)
                .setTitle("MarketContentProvider 跨组件查询测试")
                .setMessage(sb.toString())
                .setPositiveButton("关闭", null)
                .show();
    }

    @Override
    protected void onStart() {
        super.onStart();
        ContextCompat.registerReceiver(this, localReceiver,
                new IntentFilter(NotifyHelper.ACTION_DATA_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshServicePanel();
    }

    @Override
    protected void onStop() {
        unregisterReceiver(localReceiver);
        super.onStop();
    }
}
