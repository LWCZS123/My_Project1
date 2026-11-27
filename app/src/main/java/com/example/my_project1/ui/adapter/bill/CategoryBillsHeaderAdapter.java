package com.example.my_project1.ui.adapter.bill;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.my_project1.databinding.ItemCategoryBillsHeaderBinding;
import com.example.my_project1.utils.GlideImageLoader;

/**
 * 分类账单页面的顶部 Header 卡片 Adapter
 * 用于 ConcatAdapter 组合渲染，支持与列表一起一体化平滑向上滚动
 */
public class CategoryBillsHeaderAdapter extends RecyclerView.Adapter<CategoryBillsHeaderAdapter.ViewHolder> {

    private final Context context;
    private String categoryName = "";
    private String categoryIcon = "";
    private int billCount = 0;

    public CategoryBillsHeaderAdapter(Context context) {
        this.context = context;
    }

    public void updateHeader(String categoryName, String categoryIcon, int billCount) {
        this.categoryName = categoryName != null ? categoryName : "";
        this.categoryIcon = categoryIcon != null ? categoryIcon : "";
        this.billCount = billCount;
        notifyItemChanged(0);
    }

    @Override
    public int getItemCount() {
        return 1;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCategoryBillsHeaderBinding binding = ItemCategoryBillsHeaderBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(categoryName, categoryIcon, billCount);
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemCategoryBillsHeaderBinding binding;

        ViewHolder(ItemCategoryBillsHeaderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(String name, String iconUrl, int count) {
            binding.tvCategoryName.setText(name);
            binding.tvBillCount.setText(count + "笔账单");
            if (iconUrl != null && !iconUrl.isEmpty()) {
                GlideImageLoader.load(context, iconUrl, binding.ivCategoryIcon,
                        android.R.color.transparent, android.R.color.transparent);
            }
        }
    }
}
