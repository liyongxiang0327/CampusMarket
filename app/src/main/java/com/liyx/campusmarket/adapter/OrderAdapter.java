package com.liyx.campusmarket.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.liyx.campusmarket.R;
import com.liyx.campusmarket.data.model.OrderRecord;
import com.liyx.campusmarket.util.FormatUtils;

import java.util.List;

public class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.VH> {
    public interface OnOrderListener {
        void onDetail(OrderRecord order);
        void onConfirm(OrderRecord order);
    }

    private final List<OrderRecord> data;
    private final OnOrderListener listener;

    public OrderAdapter(List<OrderRecord> data, OnOrderListener listener) {
        this.data = data;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_order, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        OrderRecord o = data.get(position);
        h.tvOrderNo.setText("订单号：" + o.orderNo);
        h.tvStatus.setText(o.status);
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < o.items.size(); i++) {
            if (i > 0) names.append("；");
            names.append(o.items.get(i).productName).append(" x").append(o.items.get(i).quantity);
        }
        h.tvItems.setText(names.toString());
        h.tvReceiver.setText("收货人：" + o.receiver + "  " + o.phone + "\n" + o.address);
        h.tvTotal.setText("合计：¥ " + FormatUtils.formatMoney(o.totalAmount));
        h.btnConfirm.setVisibility("待收货".equals(o.status) ? View.VISIBLE : View.GONE);
        h.btnConfirm.setOnClickListener(v -> listener.onConfirm(o));
        h.btnDetail.setOnClickListener(v -> listener.onDetail(o));
        h.itemView.setOnClickListener(v -> listener.onDetail(o));
    }

    @Override
    public int getItemCount() {
        return data.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvOrderNo, tvStatus, tvItems, tvReceiver, tvTotal;
        Button btnConfirm, btnDetail;

        VH(View v) {
            super(v);
            tvOrderNo = v.findViewById(R.id.tvOrderNo);
            tvStatus = v.findViewById(R.id.tvStatus);
            tvItems = v.findViewById(R.id.tvItems);
            tvReceiver = v.findViewById(R.id.tvReceiver);
            tvTotal = v.findViewById(R.id.tvTotal);
            btnConfirm = v.findViewById(R.id.btnConfirm);
            btnDetail = v.findViewById(R.id.btnDetail);
        }
    }
}
