package com.liyx.campusmarket.ui;

import android.os.Bundle;
import android.widget.EditText;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.adapter.TwoLineAdapter;

import java.util.ArrayList;
import java.util.List;

public class ChatBotActivity extends BaseActivity {
    private final List<TwoLineAdapter.Row> messages = new ArrayList<>();
    private TwoLineAdapter adapter;
    private EditText etInput;
    private RecyclerView rv;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chatbot);
        setupActionBar("校园集市问答助手");
        etInput = findViewById(R.id.etChatInput);
        rv = findViewById(R.id.rvChat);
        adapter = new TwoLineAdapter((t, s, p) -> {});
        LinearLayoutManager lm = new LinearLayoutManager(this);
        rv.setLayoutManager(lm);
        rv.setAdapter(adapter);

        push("校园小助手", "你好！我是校园集市内置问答助手。可以问我：怎么发布商品、如何下单结算、怎么联系卖家、怎么备份数据、怎么开深色模式等。");

        findViewById(R.id.btnSendChat).setOnClickListener(v -> {
            String q = etInput.getText().toString().trim();
            if (q.isEmpty()) return;
            etInput.setText("");
            send(q);
        });
        findViewById(R.id.btnQuick1).setOnClickListener(v -> send("怎么发布商品？"));
        findViewById(R.id.btnQuick2).setOnClickListener(v -> send("如何下单结算？"));
        findViewById(R.id.btnQuick3).setOnClickListener(v -> send("怎么联系卖家？"));
    }

    private void send(String question) {
        push("我（李勇翔）", question);
        push("校园小助手", replyFor(question));
    }

    private void push(String who, String text) {
        messages.add(new TwoLineAdapter.Row(who, text));
        adapter.submit(new ArrayList<>(messages));
        rv.scrollToPosition(messages.size() - 1);
    }

    private String replyFor(String q) {
        if (q.contains("发布") || q.contains("新增") || q.contains("卖")) {
            return "点击首页“发布闲置”或商品大厅底部“＋发布闲置商品”，填写名称、价格（>0 且最多两位小数）、分类和成色后即可保存。支持拍照或相册选图，图片会压缩保存。";
        }
        if (q.contains("下单") || q.contains("买") || q.contains("结算") || q.contains("购物车")) {
            return "在商品详情点击“加入购物车”或“立即购买”，在购物车勾选商品后点“去结算”，填写或从通讯录选择收货人，提交订单即可。下单会写入订单快照并把商品标记为已售出。";
        }
        if (q.contains("联系") || q.contains("电话") || q.contains("卖家")) {
            return "进入商品详情页查看卖家手机号，点击“电话联系卖家”会通过隐式 Intent（ACTION_DIAL）调起系统拨号盘。";
        }
        if (q.contains("备份") || q.contains("恢复") || q.contains("导出")) {
            return "进入“设置中心”，点击“导出 JSON 备份”会把商品表保存到应用外部私有目录的 market_backup.json；删除测试数据后点击“从备份恢复”即可找回。";
        }
        if (q.contains("深色") || q.contains("夜间") || q.contains("主题")) {
            return "在“设置与版权说明”页打开“深色模式”开关，该偏好通过 SharedPreferences 持久化，重启后依然生效。";
        }
        if (q.contains("权限") || q.contains("通讯录")) {
            return "系统通讯录在“系统通讯录”模块通过运行时权限申请后读取 ContactsContract；结算页也支持 ACTION_PICK 免权限拉起系统选择器。";
        }
        return "这个问题超出了当前内置规则库。你可以试试：发布商品、购物车下单、联系卖家、数据备份、深色模式、通讯录权限。";
    }
}
