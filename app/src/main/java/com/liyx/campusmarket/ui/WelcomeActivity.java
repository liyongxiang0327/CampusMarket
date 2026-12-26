package com.liyx.campusmarket.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.util.PrefUtils;

public class WelcomeActivity extends BaseActivity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable jumpRunnable = this::goNext;
    private boolean jumped = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_welcome);

        PrefUtils.clearAutoLoginOnColdStart(this);
        findViewById(R.id.btnEnter).setOnClickListener(v -> goNext());
        // UI 自动化测试可通过 keep_welcome=true 暂停自动跳转，便于稳定截取欢迎页
        if (!getIntent().getBooleanExtra("keep_welcome", false)) {
            handler.postDelayed(jumpRunnable, 1400);
        }
    }

    private synchronized void goNext() {
        if (jumped) return;
        jumped = true;
        handler.removeCallbacks(jumpRunnable);
        Class<?> target = PrefUtils.canAutoLogin(this) ? MainActivity.class : LoginActivity.class;
        Intent intent = new Intent(this, target);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(jumpRunnable);
        super.onDestroy();
    }
}
