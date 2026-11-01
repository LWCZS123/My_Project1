package com.example.my_project1.ui.adapter.item;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.my_project1.R;
import com.example.my_project1.data.model.item.ItemEntity;
import com.example.my_project1.data.model.item.ItemStatus;
import com.example.my_project1.utils.ImageLoaderUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.ViewHolder> {

    public static final int VIEW_TYPE_GRID = 0;
    public static final int VIEW_TYPE_LINEAR = 1;

    public interface OnItemClickListener {
        void onItemClick(ItemEntity item);
    }

    private final Context context;
    private List<ItemEntity> items = new ArrayList<>();
    private OnItemClickListener listener;
    private int viewType = VIEW_TYPE_GRID;

    public ItemAdapter(Context context) {
        this.context = context;
    }

    public void setItems(List<ItemEntity> items) {
        this.items = items != null ? items : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void setViewType(int viewType) {
        if (this.viewType != viewType) {
            this.viewType = viewType;
            notifyDataSetChanged();
        }
    }

    public int getViewType() {
        return viewType;
    }

    @Override
    public int getItemViewType(int position) {
        return viewType;
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        int layoutRes = (viewType == VIEW_TYPE_LINEAR) ? R.layout.item_item_linear : R.layout.item_item_card;
        View view = LayoutInflater.from(context).inflate(layoutRes, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ItemEntity item = items.get(position);

        holder.tvName.setText(item.getName() != null ? item.getName() : "未命名");

        // 动态设置状态标签与背景样式（小圆点 + 状态名称）
        ItemStatus status = item.getStatus();
        if (status == ItemStatus.IDLE) {
            holder.tvStatus.setText("闲置");
            holder.tvStatus.setTextColor(Color.parseColor("#D97706"));
            if (holder.vStatusDot != null) holder.vStatusDot.setBackgroundResource(R.drawable.ic_dot_idle);
            if (holder.layoutStatus != null) holder.layoutStatus.setBackgroundResource(R.drawable.bg_badge_idle);
        } else if (status == ItemStatus.SOLD) {
            holder.tvStatus.setText("已转卖");
            holder.tvStatus.setTextColor(Color.parseColor("#2563EB"));
            if (holder.vStatusDot != null) holder.vStatusDot.setBackgroundResource(R.drawable.ic_dot_sold);
            if (holder.layoutStatus != null) holder.layoutStatus.setBackgroundResource(R.drawable.bg_badge_sold);
        } else if (status == ItemStatus.SCRAPPED) {
            holder.tvStatus.setText("已报废");
            holder.tvStatus.setTextColor(Color.parseColor("#6B7280"));
            if (holder.vStatusDot != null) holder.vStatusDot.setBackgroundResource(R.drawable.ic_dot_scrapped);
            if (holder.layoutStatus != null) holder.layoutStatus.setBackgroundResource(R.drawable.bg_badge_scrapped);
        } else {
            holder.tvStatus.setText("在用");
            holder.tvStatus.setTextColor(Color.parseColor("#10B981"));
            if (holder.vStatusDot != null) holder.vStatusDot.setBackgroundResource(R.drawable.ic_dot_in_use);
            if (holder.layoutStatus != null) holder.layoutStatus.setBackgroundResource(R.drawable.bg_badge_in_use);
        }

        // 格式化日均费用
        double dailyCost = item.getDailyCost();
        holder.tvDailyCost.setText(String.format(Locale.getDefault(), "¥%.2f", dailyCost));

        // 格式化价格与时长描述
        String details = String.format(Locale.getDefault(), "¥%,.0f · %s", item.getPrice(), item.getUsageDurationString());
        holder.tvDetails.setText(details);

        // 加载图片（使用 fitCenter 避免图片被裁剪切割）
        if (item.getImageUrl() != null && !item.getImageUrl().isEmpty()) {
            ImageLoaderUtils.loadItemImage(context, item.getImageUrl(), holder.ivImage);
        } else {
            int iconRes = R.drawable.ic_item_box;
            String name = item.getName() != null ? item.getName() : "";
            if (name.contains("耳机")) {
                iconRes = R.drawable.ic_headphones;
            } else if (name.contains("手机")) {
                iconRes = R.drawable.ic_baseline_phone;
            } else if (name.contains("表")) {
                iconRes = R.drawable.ic_clock;
            }
            holder.ivImage.setImageResource(iconRes);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivImage;
        View layoutStatus, vStatusDot;
        TextView tvStatus, tvName, tvDailyCost, tvDetails;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivImage = itemView.findViewById(R.id.iv_item_image);
            layoutStatus = itemView.findViewById(R.id.layout_status);
            vStatusDot = itemView.findViewById(R.id.v_status_dot);
            tvStatus = itemView.findViewById(R.id.tv_item_status);
            tvName = itemView.findViewById(R.id.tv_item_name);
            tvDailyCost = itemView.findViewById(R.id.tv_item_daily_cost);
            tvDetails = itemView.findViewById(R.id.tv_item_details);
        }
    }
}
