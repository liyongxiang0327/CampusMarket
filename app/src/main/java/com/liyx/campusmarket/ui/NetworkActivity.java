package com.liyx.campusmarket.ui;

import android.os.Bundle;
import android.webkit.WebView;
import android.widget.EditText;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.adapter.TwoLineAdapter;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class NetworkActivity extends BaseActivity {
    private EditText etUrl;
    private TextView tvStatus;
    private TwoLineAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_network);
        setupActionBar("网络 JSON 与 WebView");
        etUrl = findViewById(R.id.etJsonUrl);
        tvStatus = findViewById(R.id.tvNetworkStatus);
        etUrl.setText("https://api.github.com/repos/octocat/Hello-World/commits?per_page=8");

        RecyclerView rv = findViewById(R.id.rvNetwork);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TwoLineAdapter((t, s, p) -> {});
        rv.setAdapter(adapter);

        WebView webView = findViewById(R.id.wvNotice);
        webView.setBackgroundColor(0xFFFFFFFF);
        String html = "<html><body style='margin:8px;font-family:sans-serif;color:#222;'>"
                + "<b style='color:#E8590C;'>校园集市交易公告（WebView 渲染）</b>"
                + "<p style='font-size:12px;margin:6px 0;'>1. 建议校内当面验货后确认收货；2. 订单以结算时快照价格为准；"
                + "3. 发布商品请如实描述成色。</p></body></html>";
        webView.loadDataWithBaseURL("http://local.market", html, "text/html", "UTF-8", null);

        findViewById(R.id.btnFetchJson).setOnClickListener(v -> fetchJson(etUrl.getText().toString().trim()));
        fetchJson(etUrl.getText().toString().trim());
    }

    /** 子线程执行 HTTP GET 请求，org.json 解析 JSON 数组后回到主线程刷新列表。 */
    private void fetchJson(String urlStr) {
        if (urlStr.isEmpty()) {
            toast("URL 不能为空");
            return;
        }
        tvStatus.setText("正在子线程请求网络 JSON…\n" + urlStr);
        new Thread(() -> {
            HttpURLConnection conn = null;
            long start = System.currentTimeMillis();
            try {
                URL url = new URL(urlStr);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(9000);
                conn.setReadTimeout(9000);
                conn.setRequestProperty("Accept", "application/json");
                int code = conn.getResponseCode();
                if (code != HttpURLConnection.HTTP_OK) {
                    throw new Exception("HTTP 状态码 " + code);
                }
                StringBuilder body = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                        conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) body.append(line);
                }
                List<TwoLineAdapter.Row> rows = parseJsonRows(body.toString());
                long cost = System.currentTimeMillis() - start;
                String time = new SimpleDateFormat("HH:mm:ss", Locale.CHINA).format(new Date());
                runOnUiThread(() -> {
                    adapter.submit(rows);
                    tvStatus.setText("HTTP " + code + " 请求成功！解析出 " + rows.size() + " 条 JSON 数据，耗时 "
                            + cost + " ms（" + time + "）\n来源：" + urlStr);
                });
            } catch (Exception e) {
                String msg = e.getMessage() == null ? e.toString() : e.getMessage();
                runOnUiThread(() -> tvStatus.setText("网络请求未完成：" + msg + "\n提示：可修改上方 URL 后点击“请求”重试。"));
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private List<TwoLineAdapter.Row> parseJsonRows(String json) throws Exception {
        List<TwoLineAdapter.Row> rows = new ArrayList<>();
        String trimmed = json.trim();
        if (trimmed.startsWith("[")) {
            JSONArray arr = new JSONArray(trimmed);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                String title = firstText(o, "title", "name", "login");
                String sub = firstText(o, "body", "description", "email", "html_url");
                JSONObject commit = o.optJSONObject("commit");
                if (commit != null) {
                    if (title.equals("JSON 记录")) title = commit.optString("message", title);
                    sub = "提交哈希：" + o.optString("sha", "").substring(0, Math.min(8, o.optString("sha", "").length()))
                            + " | 作者：" + (commit.optJSONObject("author") != null
                            ? commit.optJSONObject("author").optString("name", "") : "");
                }
                if (title.equals("JSON 记录") && sub.isEmpty()) sub = o.toString();
                rows.add(new TwoLineAdapter.Row((i + 1) + ". " + oneLine(title), oneLine(sub)));
            }
        } else {
            JSONObject o = new JSONObject(trimmed);
            rows.add(new TwoLineAdapter.Row("login: " + o.optString("login"),
                    "id=" + o.optInt("id") + " | name=" + o.optString("name")
                            + " | bio=" + o.optString("bio")));
        }
        return rows;
    }

    private String firstText(JSONObject o, String... keys) {
        for (String k : keys) {
            String v = o.optString(k, "");
            if (!v.isEmpty() && !"null".equals(v)) return v;
        }
        return "JSON 记录";
    }

    private String oneLine(String s) {
        if (s == null) return "";
        String clean = s.replace('\n', ' ').replace('\r', ' ');
        return clean.length() > 80 ? clean.substring(0, 80) + "…" : clean;
    }
}
