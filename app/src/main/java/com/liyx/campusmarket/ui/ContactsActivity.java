package com.liyx.campusmarket.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.ContactsContract;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.adapter.TwoLineAdapter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ContactsActivity extends BaseActivity {
    private static final int REQ_PERM = 7001;
    private static final int REQ_PICK = 7002;

    private boolean forResult;
    private TwoLineAdapter adapter;
    private final List<String[]> raw = new ArrayList<>();
    private android.widget.TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contacts);
        setupActionBar("访问系统通讯录");
        forResult = getIntent().getBooleanExtra("for_result", false);
        tvStatus = findViewById(R.id.tvContactsStatus);

        adapter = new TwoLineAdapter((title, sub, position) -> {
            if (position < 0 || position >= raw.size()) return;
            String name = raw.get(position)[0];
            String phone = raw.get(position)[1];
            if (forResult) {
                Intent result = new Intent();
                result.putExtra("name", name);
                result.putExtra("phone", phone);
                setResult(RESULT_OK, result);
                toast("已回传联系人：" + name);
                finish();
            } else {
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("联系人详情（系统 ContentProvider）")
                        .setMessage("姓名：" + name + "\n联系电话：" + phone + "\n\n提示：从商品结算页进入时，点击联系人可直接回传填入收货信息。")
                        .setPositiveButton("好的", null)
                        .show();
            }
        });

        RecyclerView rv = findViewById(R.id.rvContacts);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        findViewById(R.id.btnReqContactsPerm).setOnClickListener(v ->
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_CONTACTS}, REQ_PERM));
        findViewById(R.id.btnActionPick).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, ContactsContract.Contacts.CONTENT_URI);
            startActivityForResult(intent, REQ_PICK);
        });
        findViewById(R.id.btnRefreshContacts).setOnClickListener(v -> loadContacts());

        if (hasContactPermission()) {
            loadContacts();
        } else {
            tvStatus.setText("权限状态：未授予 READ_CONTACTS（点击“申请权限”进行运行时授权）");
        }
    }

    private boolean hasContactPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void loadContacts() {
        if (!hasContactPermission()) {
            tvStatus.setText("权限状态：未授权，无法读取通讯录");
            raw.clear();
            adapter.submit(new ArrayList<>());
            return;
        }
        raw.clear();
        List<TwoLineAdapter.Row> rows = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        Uri uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI;
        String[] projection = {ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER};
        try (Cursor c = getContentResolver().query(uri, projection, null, null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC")) {
            while (c != null && c.moveToNext()) {
                String name = c.getString(0);
                String number = c.getString(1);
                if (name == null) name = "未命名联系人";
                if (number == null) continue;
                if (seen.add(name + "|" + number)) {
                    raw.add(new String[]{name, number});
                    rows.add(new TwoLineAdapter.Row(name, "电话：" + number + "   （点击查看/回传）"));
                }
            }
        }
        adapter.submit(rows);
        tvStatus.setText("权限状态：READ_CONTACTS 已授权 ✔  通过 ContentResolver 读取到 "
                + raw.size() + " 个联系人号码");
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERM) loadContacts();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK && resultCode == RESULT_OK && data != null && data.getData() != null) {
            String name = "";
            String id = "";
            try (Cursor c = getContentResolver().query(data.getData(), null, null, null, null)) {
                if (c != null && c.moveToFirst()) {
                    int ni = c.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME);
                    int ii = c.getColumnIndex(ContactsContract.Contacts._ID);
                    if (ni >= 0) name = c.getString(ni);
                    if (ii >= 0) id = c.getString(ii);
                }
            }
            String phone = "";
            if (!id.isEmpty() && hasContactPermission()) {
                try (Cursor pc = getContentResolver().query(
                        ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER},
                        ContactsContract.CommonDataKinds.Phone.CONTACT_ID + "=?",
                        new String[]{id}, null)) {
                    if (pc != null && pc.moveToFirst()) phone = pc.getString(0);
                }
            }
            if (forResult) {
                Intent result = new Intent();
                result.putExtra("name", name);
                result.putExtra("phone", phone);
                setResult(RESULT_OK, result);
                finish();
            } else {
                new androidx.appcompat.app.AlertDialog.Builder(this)
                        .setTitle("ACTION_PICK 返回结果")
                        .setMessage("系统通讯录选择器 URI：\n" + data.getData() + "\n\n姓名：" + name + "\n电话：" + phone)
                        .setPositiveButton("确定", null)
                        .show();
            }
        }
    }
}
