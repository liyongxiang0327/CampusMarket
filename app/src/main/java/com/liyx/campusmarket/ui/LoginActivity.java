package com.liyx.campusmarket.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.data.UserDao;
import com.liyx.campusmarket.data.model.User;
import com.liyx.campusmarket.util.PrefUtils;

public class LoginActivity extends BaseActivity {
    private static final int REQ_REGISTER = 2001;

    private EditText etAccount, etPassword;
    private CheckBox cbRemember;
    private UserDao userDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        userDao = new UserDao(this);

        etAccount = findViewById(R.id.etAccount);
        etPassword = findViewById(R.id.etPassword);
        cbRemember = findViewById(R.id.cbRemember);
        cbRemember.setChecked(PrefUtils.isRememberChecked(this));
        String last = PrefUtils.getLastAccount(this);
        if (!last.isEmpty()) etAccount.setText(last);

        findViewById(R.id.btnFillDemo).setOnClickListener(v -> {
            etAccount.setText("202434076224");
            etPassword.setText("123456");
        });

        findViewById(R.id.btnGoRegister).setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivityForResult(intent, REQ_REGISTER);
        });

        findViewById(R.id.btnLogin).setOnClickListener(v -> doLogin());
    }

    private void doLogin() {
        String account = etAccount.getText().toString().trim();
        String password = etPassword.getText().toString();
        if (account.isEmpty() || password.isEmpty()) {
            toast("账号和密码不能为空");
            return;
        }
        User user = userDao.login(account, password);
        if (user == null) {
            toast("账号或密码错误，请检查后重试");
            return;
        }
        PrefUtils.saveLogin(this, user.id, user.account, user.nickname, cbRemember.isChecked());
        toast("登录成功，欢迎 " + user.nickname);
        Intent intent = new Intent(this, MainActivity.class);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_REGISTER && resultCode == RESULT_OK && data != null) {
            String account = data.getStringExtra("account");
            if (account != null) etAccount.setText(account);
            etPassword.setText("");
            toast("注册信息已回传至登录页，请输入密码登录");
        }
    }
}
