package com.example.my_project1.ui.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.my_project1.R;
import com.example.my_project1.data.model.bill.Bill;
import com.example.my_project1.databinding.ActivityCategoryBillsBinding;
import com.example.my_project1.ui.adapter.bill.BillListAdapter;
import com.example.my_project1.ui.adapter.bill.CategoryBillsHeaderAdapter;
import com.example.my_project1.ui.viewmodel.billvm.BillUiModel;
import com.example.my_project1.ui.viewmodel.billvm.BillViewModel;
import com.example.my_project1.utils.AppExecutors;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 分类账单明细页（ConcatAdapter 一体化高能版）
 *
 * 优化重点：
 *   1. 采用 ConcatAdapter（CategoryBillsHeaderAdapter + BillListAdapter）架构，
 *      将顶部分类卡片与账单列表合成单级 RecyclerView，实现流畅的一体化向上滑动效果！
 *   2. 保持 RecyclerView 原生 ViewHolder 动态复用，彻底解决 NestedScrollView 造成的上百/上千条账单导致的 View 创建卡死主线程问题。
 *   3. 数据库 SQL 定向精准检索，只拉取目标分类（及下辖二级分类）账单，提升几百倍查询速度。
 *   4. 首帧预加载渲染：进入即呈现 Intent 分类头，异步后台构建分组列表，淡出 Loading 遮罩。
 */
public class CategoryBillsActivity extends AppCompatActivity {

    public static final String EXTRA_CATEGORY_NAME   = "category_name";
    public static final String EXTRA_CATEGORY_ICON   = "category_icon";
    public static final String EXTRA_CATEGORY_ID     = "category_id";
    public static final String EXTRA_BILL_COUNT      = "bill_count";
    public static final String EXTRA_PERIOD_START_MS = "period_start_ms";
    public static final String EXTRA_PERIOD_END_MS   = "period_end_ms";
    public static final String EXTRA_BILL_TYPE       = "bill_type";

    private ActivityCategoryBillsBinding binding;
    private CategoryBillsHeaderAdapter  headerAdapter;
    private BillListAdapter              billListAdapter;
    private ConcatAdapter                concatAdapter;
    private BillViewModel                billViewModel;
    private String                       lastFingerprint = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCategoryBillsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        billViewModel = new ViewModelProvider(this).get(BillViewModel.class);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(android.graphics.Color.TRANSPARENT);
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            int top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            v.setPadding(0, top, 0, 0);
            return insets;
        });

        // 设置状态栏图标为深色
        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(true);

        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);

        String categoryName = getIntent().getStringExtra(EXTRA_CATEGORY_NAME);
        String categoryIcon = getIntent().getStringExtra(EXTRA_CATEGORY_ICON);
        String categoryId   = getIntent().getStringExtra(EXTRA_CATEGORY_ID);
        int    billCount    = getIntent().getIntExtra(EXTRA_BILL_COUNT, 0);
        long   startMs      = getIntent().getLongExtra(EXTRA_PERIOD_START_MS, 0L);
        long   endMs        = getIntent().getLongExtra(EXTRA_PERIOD_END_MS, Long.MAX_VALUE);

        binding.ivBack.setOnClickListener(v -> onBackPressed());

        // 初始化 ConcatAdapter
        headerAdapter = new CategoryBillsHeaderAdapter(this);
        billListAdapter = new BillListAdapter(this);

        ConcatAdapter.Config config = new ConcatAdapter.Config.Builder()
                .setIsolateViewTypes(true)
                .build();
        concatAdapter = new ConcatAdapter(config, headerAdapter, billListAdapter);

        binding.rvBills.setLayoutManager(new LinearLayoutManager(this));
        binding.rvBills.setAdapter(concatAdapter);
        binding.rvBills.setItemViewCacheSize(30);

        // 设置账单点击跳转详情
        billListAdapter.setOnBillClickListener(billUi -> {
            Intent intent = new Intent(this, BillDetailActivity.class);
            intent.putExtra(BillDetailActivity.EXTRA_BILL_LOCAL_ID, billUi.localId);
            intent.putExtra(BillDetailActivity.EXTRA_BILL_ID,       billUi.objectId);
            startActivity(intent);
        });

        // 预加载首帧渲染：立即设置 Header 避免进入时白屏
        setupHeader(categoryName, categoryIcon, billCount);

        observeBillsByCategory(categoryId, categoryName, startMs, endMs);
    }

    private void observeBillsByCategory(String categoryId, String categoryName, long startMs, long endMs) {
        // 使用数据库索引级别的精准查询：同时涵盖一级分类本身、下辖二级分类及名称匹配
        billViewModel.getBillsForCategoryWithSubs(categoryId, categoryName, startMs, endMs)
                .observe(this, bills -> AppExecutors.get().diskIO().execute(() -> processBillsInBackground(categoryId, categoryName, bills)));
    }

    private void processBillsInBackground(String categoryId, String categoryName, List<Bill> bills) {
        if (bills == null) {
            bills = new ArrayList<>();
        }

        // 指纹比对，避免无谓的重复渲染
        String fingerprint = buildFingerprint(bills);
        if (fingerprint.equals(lastFingerprint)) {
            AppExecutors.get().mainThread().execute(this::hideLoading);
            return;
        }
        lastFingerprint = fingerprint;

        // 按时间降序
        Collections.sort(bills, (a, b) -> {
            if (a.getBillTime() == null) return 1;
            if (b.getBillTime() == null) return -1;
            return b.getBillTime().compareTo(a.getBillTime());
        });

        List<BillListAdapter.ListItem> listItems = buildGroupedList(bills);

        final int totalCount = bills.size();
        final String finalName = categoryName;
        AppExecutors.get().mainThread().execute(() -> {
            if (isFinishing() || isDestroyed() || binding == null) return;

            // 实时更新 Header 的笔数
            String currentIcon = getIntent().getStringExtra(EXTRA_CATEGORY_ICON);
            headerAdapter.updateHeader(finalName, currentIcon, totalCount);

            boolean empty = listItems.isEmpty();
            binding.layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
            billListAdapter.submitList(listItems, this::hideLoading);
        });
    }

    private String buildFingerprint(List<Bill> bills) {
        if (bills == null || bills.isEmpty()) return "empty";
        long totalTs = 0;
        for (Bill b : bills) {
            totalTs += b.getId() + (b.getUpdatedAt() != null ? b.getUpdatedAt().getTime() : 0);
        }
        return bills.size() + "_" + totalTs;
    }

    @Override
    public void finish() {
        super.finish();
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }

    // ================================================================
    //  顶部卡片 Header 初始化
    // ================================================================

    private void setupHeader(String name, String iconUrl, int count) {
        if (headerAdapter != null) {
            headerAdapter.updateHeader(name, iconUrl, count);
        }
    }

    private void hideLoading() {
        if (binding == null || binding.loadingLayout.getVisibility() == View.GONE) return;

        binding.loadingLayout.animate()
                .alpha(0f)
                .setDuration(300)
                .withEndAction(() -> {
                    if (binding != null) {
                        binding.loadingLayout.setVisibility(View.GONE);
                    }
                })
                .start();
    }

    // ================================================================
    //  日期分组
    // ================================================================

    /**
     * 将账单列表转换为带日期头和精致圆角卡片包裹的列表。
     * 日期头格式：yyyy.M.d（如 2026.3.5），同一天的账单归为一组包裹在 MaterialCardView 卡片中。
     */
    private List<BillListAdapter.ListItem> buildGroupedList(List<Bill> bills) {
        SimpleDateFormat keyFmt     = new SimpleDateFormat("yyyyMMdd", Locale.CHINESE);
        SimpleDateFormat displayFmt = new SimpleDateFormat("yyyy.M.d", Locale.CHINESE);

        Map<String, List<Bill>> grouped    = new LinkedHashMap<>();
        Map<String, String>     keyDisplay = new LinkedHashMap<>();

        for (Bill b : bills) {
            if (b.getBillTime() == null) continue;
            String key     = keyFmt.format(b.getBillTime());
            String display = displayFmt.format(b.getBillTime());
            keyDisplay.put(key, display);
            
            List<Bill> group = grouped.get(key);
            if (group == null) {
                group = new ArrayList<>();
                grouped.put(key, group);
            }
            group.add(b);
        }

        List<BillListAdapter.ListItem> items = new ArrayList<>();
        for (Map.Entry<String, List<Bill>> entry : grouped.entrySet()) {
            List<Bill> dayBills = entry.getValue();
            // 1. 日期分组头
            items.add(new BillListAdapter.ListItem(keyDisplay.get(entry.getKey()), dayBills.size()));
            
            // 2. 将当天的账单打包传入，由 BillListAdapter 的 BillsCardViewHolder 渲染精美的 16dp 圆角白底卡片
            List<BillUiModel> uiModels = billViewModel.mapBillsToUiModels(dayBills);
            if (uiModels != null && !uiModels.isEmpty()) {
                items.add(new BillListAdapter.ListItem(uiModels));
            }
        }
        return items;
    }
}
