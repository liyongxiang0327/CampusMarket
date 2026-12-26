package com.liyx.campusmarket.ui;

import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import com.liyx.campusmarket.util.PrefUtils;

public abstract class BaseActivity extends AppCompatActivity {
    protected final String TAG = "LYX_CampusMarket";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, getClass().getSimpleName() + " -> onCreate");
    }

    /** 绑定自定义顶部栏（布局需包含 R.id.tvPageTitle 与 R.id.btnBack）。 */
    protected void setupActionBar(String title) {
        android.widget.TextView tv = findViewById(com.liyx.campusmarket.R.id.tvPageTitle);
        android.view.View back = findViewById(com.liyx.campusmarket.R.id.btnBack);
        if (tv != null) tv.setText(title);
        if (back != null) back.setOnClickListener(v -> finish());
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    protected long currentUid() {
        long uid = PrefUtils.getLoginUserId(this);
        return uid > 0 ? uid : 1L;
    }

    protected void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    @Override protected void onStart() { super.onStart(); Log.d(TAG, getClass().getSimpleName() + " -> onStart"); }
    @Override protected void onResume() { super.onResume(); Log.d(TAG, getClass().getSimpleName() + " -> onResume"); }
    @Override protected void onPause() { Log.d(TAG, getClass().getSimpleName() + " -> onPause"); super.onPause(); }
    @Override protected void onStop() { Log.d(TAG, getClass().getSimpleName() + " -> onStop"); super.onStop(); }
    @Override protected void onDestroy() { Log.d(TAG, getClass().getSimpleName() + " -> onDestroy"); super.onDestroy(); }
}
