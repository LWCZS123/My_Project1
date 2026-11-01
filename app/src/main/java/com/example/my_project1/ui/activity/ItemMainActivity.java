package com.example.my_project1.ui.activity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.my_project1.R;
import com.example.my_project1.data.model.item.ItemEntity;
import com.example.my_project1.databinding.ActivityItemMainBinding;
import com.example.my_project1.ui.adapter.item.ItemAdapter;
import com.example.my_project1.ui.viewmodel.item.ItemViewModel;
import com.example.my_project1.utils.ui.ElasticOverScrollHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import cn.bmob.v3.BmobUser;

public class ItemMainActivity extends AppCompatActivity {

    private ActivityItemMainBinding binding;
    private ItemViewModel viewModel;
    private ItemAdapter adapter;

    private List<ItemEntity> allItemsList = new ArrayList<>();
    private String selectedStatus = "全部";
    private String selectedCategory = "全部";
    private boolean isGridView = true; // 默认宫格视图

    private final String[] CATEGORIES = {"全部", "电子数码", "家用电器", "家具家居", "服饰鞋包", "其他"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityItemMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 沉浸式状态栏与 Insets 适配
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);

        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(true);

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            int top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            v.setPadding(0, top, 0, 0);
            return insets;
        });

        ElasticOverScrollHelper.attach(binding.nestedScrollView);

        viewModel = new ViewModelProvider(this).get(ItemViewModel.class);

        setupRecyclerView();
        setupCategoryChips();
        setupStatusTabs();
        setupButtons();

        BmobUser bmobUser = BmobUser.getCurrentUser();
        String currentUserId = bmobUser != null ? bmobUser.getObjectId() : null;

        viewModel.getAllItemByUser(currentUserId).observe(this, items -> {
            allItemsList = items != null ? items : new ArrayList<>();
            updateSummaryCards(allItemsList);
            applyFilters();
        });

    }

    private void setupRecyclerView() {
        adapter = new ItemAdapter(this);
        updateViewMode();
        binding.rvItems.setAdapter(adapter);

        adapter.setOnItemClickListener(item -> {
            Intent intent = new Intent(ItemMainActivity.this, ItemDetailActivity.class);
            intent.putExtra(ItemDetailActivity.EXTRA_ITEM_ID, item.getId());
            startActivity(intent);
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        });
    }

    private void updateViewMode() {
        if (isGridView) {
            binding.rvItems.setLayoutManager(new GridLayoutManager(this, 2));
            binding.btnFilter.setImageResource(R.drawable.ic_list_view);
            adapter.setViewType(ItemAdapter.VIEW_TYPE_GRID);
        } else {
            binding.rvItems.setLayoutManager(new LinearLayoutManager(this));
            binding.btnFilter.setImageResource(R.drawable.ic_grid_view);
            adapter.setViewType(ItemAdapter.VIEW_TYPE_LINEAR);
        }
    }

    private void updateSummaryCards(List<ItemEntity> items) {
        double totalValue = 0;
        int inUseCount = 0;
        int idleCount = 0;
        double totalDailyCost = 0;

        for (ItemEntity item : items) {
            String status = item.getStatus() != null ? item.getStatus().getDescription() : "在用";
            if ("在用".equals(status)) {
                inUseCount++;
                totalValue += item.getPrice();
                totalDailyCost += item.getDailyCost();
            } else if ("闲置".equals(status)) {
                idleCount++;
                totalValue += item.getPrice();
                totalDailyCost += item.getDailyCost();
            }
        }

        binding.tvTotalAssetValue.setText(String.format(Locale.getDefault(), "¥%,.0f", totalValue));
        binding.tvInUseCount.setText(String.format(Locale.getDefault(), "%d 件", inUseCount));
        binding.tvIdleCount.setText(String.format(Locale.getDefault(), "%d 件", idleCount));
        binding.tvDailyAvgCost.setText(String.format(Locale.getDefault(), "¥%.2f", totalDailyCost));
    }

    private void setupStatusTabs() {
        View.OnClickListener statusClickListener = v -> {
            int id = v.getId();
            if (id == R.id.tab_status_all) {
                selectedStatus = "全部";
            } else if (id == R.id.tab_status_in_use) {
                selectedStatus = "在用";
            } else if (id == R.id.tab_status_idle) {
                selectedStatus = "闲置";
            } else if (id == R.id.tab_status_sold) {
                selectedStatus = "已转卖";
            } else if (id == R.id.tab_status_scrapped) {
                selectedStatus = "已报废";
            }
            updateStatusTabsUI();
            applyFilters();
        };

        binding.tabStatusAll.setOnClickListener(statusClickListener);
        binding.tabStatusInUse.setOnClickListener(statusClickListener);
        binding.tabStatusIdle.setOnClickListener(statusClickListener);
        binding.tabStatusSold.setOnClickListener(statusClickListener);
        binding.tabStatusScrapped.setOnClickListener(statusClickListener);

        updateStatusTabsUI();
    }

    private void updateStatusTabsUI() {
        binding.tabStatusAll.setTextColor("全部".equals(selectedStatus) ? Color.parseColor("#1A1A1A") : Color.parseColor("#8E8E93"));
        binding.tabStatusInUse.setTextColor("在用".equals(selectedStatus) ? Color.parseColor("#1A1A1A") : Color.parseColor("#8E8E93"));
        binding.tabStatusIdle.setTextColor("闲置".equals(selectedStatus) ? Color.parseColor("#1A1A1A") : Color.parseColor("#8E8E93"));
        binding.tabStatusSold.setTextColor("已转卖".equals(selectedStatus) ? Color.parseColor("#1A1A1A") : Color.parseColor("#8E8E93"));
        binding.tabStatusScrapped.setTextColor("已报废".equals(selectedStatus) ? Color.parseColor("#1A1A1A") : Color.parseColor("#8E8E93"));
    }

    private void setupCategoryChips() {
        binding.layoutCategoryChips.removeAllViews();
        for (String cat : CATEGORIES) {
            TextView chip = new TextView(this);
            chip.setText(cat);
            chip.setTextSize(14);
            chip.setPadding(dpToPx(16), dpToPx(8), dpToPx(16), dpToPx(8));

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            params.setMargins(0, 0, dpToPx(8), 0);
            chip.setLayoutParams(params);

            updateSingleChipStyle(chip, cat.equals(selectedCategory));

            chip.setOnClickListener(v -> {
                selectedCategory = cat;
                setupCategoryChips();
                applyFilters();
            });

            binding.layoutCategoryChips.addView(chip);
        }
    }

    private void updateSingleChipStyle(TextView chip, boolean isSelected) {
        if (isSelected) {
            chip.setBackgroundResource(R.drawable.bg_pill_black);
            chip.setTextColor(Color.WHITE);
        } else {
            chip.setBackgroundResource(R.drawable.bg_pill_white);
            chip.setTextColor(Color.parseColor("#1A1A1A"));
        }
    }

    private void applyFilters() {
        List<ItemEntity> filtered = new ArrayList<>();
        for (ItemEntity item : allItemsList) {
            boolean matchStatus = "全部".equals(selectedStatus) || (item.getStatus() != null && selectedStatus.equals(item.getStatus().getDescription()));
            boolean matchCategory = "全部".equals(selectedCategory) || selectedCategory.equals(item.getCategory());
            if (matchStatus && matchCategory) {
                filtered.add(item);
            }
        }

        adapter.setItems(filtered);
        if (filtered.isEmpty()) {
            binding.rvItems.setVisibility(View.GONE);
            binding.layoutEmpty.setVisibility(View.VISIBLE);
        } else {
            binding.rvItems.setVisibility(View.VISIBLE);
            binding.layoutEmpty.setVisibility(View.GONE);
        }
    }

    private void setupButtons() {
        binding.btnFilter.setOnClickListener(v -> {
            isGridView = !isGridView;
            updateViewMode();
        });

        binding.btnAddItem.setOnClickListener(v -> {
            Intent intent = new Intent(ItemMainActivity.this, AddItemActivity.class);
            startActivity(intent);
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        });

        binding.btnNavAssets.setOnClickListener(v -> {
            finish();
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        });
    }

    private int dpToPx(int dp) {
        float density = getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}
