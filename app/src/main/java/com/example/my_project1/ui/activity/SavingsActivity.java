package com.example.my_project1.ui.activity;

import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.my_project1.R;
import com.example.my_project1.data.model.wish.Wish;
import com.example.my_project1.data.model.wish.WishRecord;
import com.example.my_project1.databinding.ActivitySavingsBinding;
import com.example.my_project1.ui.adapter.desire.WishHistoryAdapter;
import com.example.my_project1.ui.dialog.ConfirmDialog;
import com.example.my_project1.ui.fragment.AddSavingRecordFragment;
import com.example.my_project1.ui.fragment.AddWishFragment;
import com.example.my_project1.ui.viewmodel.wish.WishViewModel;
import com.example.my_project1.ui.wish.WishUiFormatter;
import com.example.my_project1.utils.ImageLoaderUtils;

import java.util.Collections;

public class SavingsActivity extends AppCompatActivity {

    private ActivitySavingsBinding binding;
    private WishViewModel viewModel;
    private WishHistoryAdapter historyAdapter;
    private long wishId;
    private Wish currentWish;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySavingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);
        getWindow().setStatusBarColor(Color.parseColor("#F5F7FA"));
        getWindow().setNavigationBarColor(Color.WHITE);
        WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(
                getWindow(), getWindow().getDecorView());
        bars.setAppearanceLightStatusBars(true);
        bars.setAppearanceLightNavigationBars(true);
        wishId = getIntent().getLongExtra(SavingsOverviewActivity.EXTRA_WISH_ID, -1);
        if (wishId <= 0) {
            finish();
            return;
        }
        viewModel = new ViewModelProvider(this).get(WishViewModel.class);
        setupList();
        setupActions();
        observe();
    }

    private void setupList() {
        historyAdapter = new WishHistoryAdapter(new WishHistoryAdapter.Listener() {
            @Override
            public void onEdit(WishRecord record) {
                AddSavingRecordFragment.newInstanceForEdit(wishId, record.getId())
                        .show(getSupportFragmentManager(), "record_form");
            }

            @Override
            public void onDelete(WishRecord record) {
                confirmRecordDelete(record);
            }
        });
        binding.rvHistory.setLayoutManager(new LinearLayoutManager(this));
        binding.rvHistory.setAdapter(historyAdapter);
    }

    private void setupActions() {
        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnEdit.setOnClickListener(v ->
                AddWishFragment.newInstanceForEdit(wishId)
                        .show(getSupportFragmentManager(), "wish_form"));
        binding.btnDelete.setOnClickListener(v -> confirmWishDelete());
        binding.fabAdd.setOnClickListener(v -> {
            if (currentWish != null) {
                AddSavingRecordFragment.newInstance(wishId)
                        .show(getSupportFragmentManager(), "record_form");
            }
        });
    }

    private void observe() {
        viewModel.getWishById(wishId).observe(this, wish -> {
            if (wish == null) {
                if (currentWish != null) finish();
                return;
            }
            currentWish = wish;
            renderWish(wish);
        });
        viewModel.getRecords(wishId).observe(this, records -> {
            if (records == null) records = Collections.emptyList();
            historyAdapter.submitList(records);
            binding.tvHistoryEmpty.setVisibility(records.isEmpty() ? View.VISIBLE : View.GONE);
            binding.tvHistoryCount.setText(records.isEmpty() ? "" : "共 " + records.size() + " 笔");
        });
        viewModel.getOperationState().observe(this, state -> {
            if (state.isTerminal() && state.getMessage() != null) {
                Toast.makeText(this, state.getMessage(), Toast.LENGTH_SHORT).show();
                binding.getRoot().post(viewModel::resetOperationState);
            }
        });
    }

    private void renderWish(Wish wish) {
        binding.tvTitle.setText(wish.getWishName());
        binding.tvRemark.setText(TextUtils.isEmpty(wish.getRemark())
                ? "坚持存钱，向目标靠近" : wish.getRemark());
        if (TextUtils.isEmpty(wish.getIconUrl())) {
            binding.ivWishIcon.setImageResource(R.drawable.ic_piggy_bank);
        } else {
            ImageLoaderUtils.load(this, wish.getIconUrl(), binding.ivWishIcon,
                    R.drawable.ic_piggy_bank, R.drawable.ic_piggy_bank);
        }

        WishUiFormatter.applyStatusBadge(binding.tvStatus, wish);

        int progress = WishUiFormatter.progress(wish);
        if (binding.donutProgress.getProgress() == 0 && progress > 0) {
            binding.donutProgress.setProgressWithAnimation(progress, 1200);
        } else {
            binding.donutProgress.setProgress(progress);
        }

        binding.tvPercent.setText(WishUiFormatter.percent(wish));
        binding.tvAmount.setText(WishUiFormatter.money(wish.getCurrentAmount()));
        binding.tvGoalAmount.setText(WishUiFormatter.money(wish.getTargetAmount()));
        binding.tvRemaining.setText(WishUiFormatter.money(
                Math.max(0d, wish.getTargetAmount() - wish.getCurrentAmount())));
        binding.tvStartDate.setText(WishUiFormatter.date(wish.getStartDate()));
        binding.tvDays.setText(WishUiFormatter.elapsedDays(wish.getStartDate()) + " 天");
    }

    private void confirmWishDelete() {
        new ConfirmDialog(this)
                .setTitle("删除愿望")
                .setMessage("该愿望及全部记录将被删除，确定继续吗？")
                .setConfirmListener(() -> viewModel.deleteWish(wishId))
                .show();
    }

    private void confirmRecordDelete(WishRecord record) {
        new ConfirmDialog(this)
                .setTitle("删除记录")
                .setMessage("删除后愿望进度会自动重新计算。")
                .setConfirmListener(() -> viewModel.deleteRecord(record.getId()))
                .show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        binding = null;
    }
}
