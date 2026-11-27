package com.example.my_project1.ui.activity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.my_project1.R;
import com.example.my_project1.data.model.wish.Wish;
import com.example.my_project1.databinding.ActivitySavingsOverviewBinding;
import com.example.my_project1.ui.adapter.desire.SavingsGoalAdapter;
import com.example.my_project1.ui.dialog.ConfirmDialog;
import com.example.my_project1.ui.fragment.AddWishFragment;
import com.example.my_project1.ui.viewmodel.wish.WishViewModel;
import com.example.my_project1.ui.wish.WishUiFormatter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SavingsOverviewActivity extends AppCompatActivity {

    public static final String EXTRA_WISH_ID = "extra_wish_id";

    private ActivitySavingsOverviewBinding binding;
    private WishViewModel viewModel;
    private SavingsGoalAdapter adapter;
    private List<Wish> allWishes = Collections.emptyList();
    private int currentFilter = 0; // 0: 全部, 1: 进行中, 2: 已完成

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySavingsOverviewBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        int bgColor = Color.parseColor("#F5F7FA");
        getWindow().setStatusBarColor(bgColor);
        getWindow().setNavigationBarColor(bgColor);
        WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(
                getWindow(), getWindow().getDecorView());
        bars.setAppearanceLightStatusBars(true);
        bars.setAppearanceLightNavigationBars(true);

        viewModel = new ViewModelProvider(this).get(WishViewModel.class);
        setupHeaderAndFilters();
        setupList();
        observe();
        viewModel.syncNow();
    }

    private void setupHeaderAndFilters() {
        binding.btnBack.setOnClickListener(v -> finish());
        View.OnClickListener addListener = v ->
                AddWishFragment.newInstance().show(getSupportFragmentManager(), "wish_form");
        binding.ivAdd.setOnClickListener(addListener);
        binding.btnEmptyAdd.setOnClickListener(addListener);

        binding.chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chip_active) {
                currentFilter = 1;
            } else if (id == R.id.chip_completed) {
                currentFilter = 2;
            } else {
                currentFilter = 0;
            }
            applyFilter();
        });
    }

    private void setupList() {
        adapter = new SavingsGoalAdapter();
        binding.recyclerView.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerView.setHasFixedSize(false);
        binding.recyclerView.setAdapter(adapter);
        adapter.setOnWishClickListener(new SavingsGoalAdapter.OnWishClickListener() {
            @Override
            public void onWishClick(Wish wish) {
                startActivity(new Intent(SavingsOverviewActivity.this, SavingsActivity.class)
                        .putExtra(EXTRA_WISH_ID, wish.getId()));
            }

            @Override
            public void onWishLongClick(Wish wish) {
                confirmDelete(wish);
            }
        });
    }

    private void observe() {
        viewModel.getAllWishes().observe(this, wishes -> {
            allWishes = wishes == null ? Collections.emptyList() : wishes;
            renderSummary(allWishes);
            applyFilter();
        });
        viewModel.getOperationState().observe(this, state -> {
            binding.progressLoading.setVisibility(state.isLoading() ? View.VISIBLE : View.GONE);
            if (state.isTerminal() && state.getMessage() != null) {
                Toast.makeText(this, state.getMessage(), Toast.LENGTH_SHORT).show();
                binding.getRoot().post(viewModel::resetOperationState);
            }
        });
    }

    private void renderSummary(List<Wish> wishes) {
        if (wishes.isEmpty()) {
            binding.cardSummary.setVisibility(View.GONE);
            binding.filterScroll.setVisibility(View.GONE);
            return;
        }
        binding.cardSummary.setVisibility(View.VISIBLE);
        binding.filterScroll.setVisibility(View.VISIBLE);

        double totalSaved = 0d;
        double totalTarget = 0d;
        int activeCount = 0;
        int completedCount = 0;
        for (Wish wish : wishes) {
            totalSaved += Math.max(0d, wish.getCurrentAmount());
            totalTarget += Math.max(0d, wish.getTargetAmount());
            if (wish.getStatus() == Wish.STATUS_COMPLETED) {
                completedCount++;
            } else if (wish.getStatus() == Wish.STATUS_ACTIVE) {
                activeCount++;
            }
        }
        double percent = totalTarget > 0d ? Math.max(0d, totalSaved * 100d / totalTarget) : 0d;
        int progress = (int) Math.min(100L, Math.round(percent));

        binding.tvTotalSaved.setText(WishUiFormatter.money(totalSaved));
        binding.tvTotalTarget.setText("总目标 " + WishUiFormatter.money(totalTarget));
        binding.tvTotalPercent.setText(Math.round(percent) + "%");
        binding.pbTotalProgress.setProgress(progress);
        binding.tvWishCounts.setText("进行中 " + activeCount + " · 已实现 " + completedCount);
    }

    private void applyFilter() {
        if (allWishes.isEmpty()) {
            adapter.submitList(Collections.emptyList());
            binding.tvEmptyTitle.setText("还没有愿望清单");
            binding.tvEmptySubtitle.setText("把心仪的目标变成存钱计划，一步步实现它");
            binding.btnEmptyAdd.setVisibility(View.VISIBLE);
            binding.emptyState.setVisibility(View.VISIBLE);
            return;
        }
        List<Wish> filtered;
        if (currentFilter == 0) {
            filtered = allWishes;
        } else {
            filtered = new ArrayList<>();
            for (Wish wish : allWishes) {
                if (currentFilter == 1 && wish.getStatus() == Wish.STATUS_ACTIVE) {
                    filtered.add(wish);
                } else if (currentFilter == 2 && wish.getStatus() == Wish.STATUS_COMPLETED) {
                    filtered.add(wish);
                }
            }
        }
        adapter.submitList(filtered);
        if (filtered.isEmpty()) {
            binding.tvEmptyTitle.setText(currentFilter == 2 ? "暂无已完成的愿望" : "暂无进行中的愿望");
            binding.tvEmptySubtitle.setText("切换筛选条件或新建一个愿望吧");
            binding.btnEmptyAdd.setVisibility(View.GONE);
            binding.emptyState.setVisibility(View.VISIBLE);
        } else {
            binding.emptyState.setVisibility(View.GONE);
        }
    }

    private void confirmDelete(Wish wish) {
        new ConfirmDialog(this)
                .setTitle("删除愿望")
                .setMessage("将同时删除该愿望的全部存钱记录，确定继续吗？")
                .setConfirmListener(() -> viewModel.deleteWish(wish.getId()))
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
