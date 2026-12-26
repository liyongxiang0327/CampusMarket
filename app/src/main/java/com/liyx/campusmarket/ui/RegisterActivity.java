package com.liyx.campusmarket.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.data.UserDao;

public class RegisterActivity extends BaseActivity {
    private EditText etAccount, etPassword, etConfirm, etNickname, etPhone;
    private TextView tvError;
    private UserDao userDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        setupActionBar("用户注册");
        userDao = new UserDao(this);

        etAccount = findViewById(R.id.etRegAccount);
        etPassword = findViewById(R.id.etRegPassword);
        etConfirm = findViewById(R.id.etRegConfirm);
        etNickname = findViewById(R.id.etRegNickname);
        etPhone = findViewById(R.id.etRegPhone);
        tvError = findViewById(R.id.tvRegError);

        findViewById(R.id.btnRegister).setOnClickListener(v -> doRegister());
    }

    private void doRegister() {
        String pwd = etPassword.getText().toString();
        String confirm = etConfirm.getText().toString();
        if (!pwd.equals(confirm)) {
            showError("两次输入的密码不一致");
            return;
        }
        try {
            userDao.register(
                    etAccount.getText().toString(),
                    pwd,
                    etNickname.getText().toString(),
                    etPhone.getText().toString());
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
            return;
        }
        String account = etAccount.getText().toString().trim();
        Intent result = new Intent();
        result.putExtra("account", account);
        setResult(RESULT_OK, result);
        toast("注册成功！账号已通过 Intent 回传给登录页");
        finish();
    }

    private void showError(String msg) {
        tvError.setText("校验未通过：" + msg);
        toast(msg);
    }
}
