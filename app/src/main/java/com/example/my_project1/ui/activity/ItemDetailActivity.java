package com.example.my_project1.ui.activity;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.my_project1.R;
import com.example.my_project1.data.model.item.ItemEntity;
import com.example.my_project1.databinding.ActivityItemDetailBinding;
import com.example.my_project1.ui.dialog.ConfirmDialog;
import com.example.my_project1.ui.viewmodel.item.ItemViewModel;
import com.example.my_project1.utils.ImageLoaderUtils;
import com.example.my_project1.utils.SnackbarUtils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ItemDetailActivity extends AppCompatActivity {

    public static final String EXTRA_ITEM_ID = "extra_item_id";

    private ActivityItemDetailBinding binding;
    private ItemViewModel viewModel;
    private ItemEntity currentItem;

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityItemDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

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

        viewModel = new ViewModelProvider(this).get(ItemViewModel.class);

        long itemId = getIntent().getLongExtra(EXTRA_ITEM_ID, -1);
        if (itemId <= 0) {
            finish();
            return;
        }

        viewModel.getItemById(itemId).observe(this, item -> {
            if (item != null) {
                currentItem = item;
                displayItemDetail(item);
            }
        });

        binding.btnBack.setOnClickListener(v -> finishWithAnim());

        setupStatusButtons();

        binding.btnEditItem.setOnClickListener(v -> {
            if (currentItem != null) {
                Intent intent = new Intent(ItemDetailActivity.this, AddItemActivity.class);
                intent.putExtra(AddItemActivity.EXTRA_ITEM_ID, currentItem.getId());
                startActivity(intent);
                overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
            }
        });

       binding.btnDeleteItem.setOnClickListener(v -> showDeleteConfirmDialog());
    }

    private void displayItemDetail(ItemEntity item) {
        binding.tvDetailName.setText(item.getName() != null ? item.getName() : "未命名");
        String statusText = item.getStatus() != null ? item.getStatus().getDescription() : "在用";
        binding.tvDetailStatus.setText(statusText);
        binding.tvDetailDailyCost.setText(String.format(Locale.getDefault(), "¥%.2f", item.getDailyCost()));

        String purchaseInfo = String.format(Locale.getDefault(), "¥%,.0f · %s", item.getPrice(), item.getUsageDurationString());
        binding.tvDetailPurchaseInfo.setText(purchaseInfo);

        // 详细属性表
        if (item.getCurrentValue() != null) {
            binding.tvValCurrentValue.setText(String.format(Locale.getDefault(), "¥%,.0f", item.getCurrentValue()));
        } else {
            binding.tvValCurrentValue.setText("—");
        }

        binding.tvValCategory.setText(formatText(item.getCategory()));
        binding.tvValPurchaseDate.setText(item.getPurchaseDate() > 0 ? dateFormat.format(new Date(item.getPurchaseDate())) : "—");
        binding.tvValBrand.setText(formatText(item.getBrand()));
        binding.tvValLocation.setText(formatText(item.getLocation()));
        binding.tvValChannel.setText(formatText(item.getChannel()));

        if (item.getWarrantyExpiryDate() != null && item.getWarrantyExpiryDate() > 0) {
            binding.tvValWarranty.setText(dateFormat.format(new Date(item.getWarrantyExpiryDate())));
        } else {
            binding.tvValWarranty.setText("—");
        }

        binding.tvValRemark.setText(formatText(item.getRemark()));

        // 状态 Badge 样式
        com.example.my_project1.data.model.item.ItemStatus status = item.getStatus();
        if (status == com.example.my_project1.data.model.item.ItemStatus.IDLE) {
            binding.tvDetailStatus.setBackgroundResource(R.drawable.bg_badge_idle);
        } else if (status == com.example.my_project1.data.model.item.ItemStatus.SOLD) {
            binding.tvDetailStatus.setBackgroundResource(R.drawable.bg_badge_sold);
        } else if (status == com.example.my_project1.data.model.item.ItemStatus.SCRAPPED) {
            binding.tvDetailStatus.setBackgroundResource(R.drawable.bg_badge_scrapped);
        } else {
            binding.tvDetailStatus.setBackgroundResource(R.drawable.bg_badge_in_use);
        }

        // 图片加载（使用 fitCenter 保持完整的比例，防止被切割）
        if (item.getImageUrl() != null && !item.getImageUrl().isEmpty()) {
            ImageLoaderUtils.loadItemImage(this, item.getImageUrl(), binding.ivDetailImage);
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
            binding.ivDetailImage.setImageResource(iconRes);
        }

        updateStatusButtonsUI(statusText);
    }

    private String formatText(String text) {
        return (text != null && !text.trim().isEmpty()) ? text : "—";
    }

    private void setupStatusButtons() {
        binding.btnStatusInUse.setOnClickListener(v -> changeStatus("在用"));
        binding.btnStatusIdle.setOnClickListener(v -> changeStatus("闲置"));
        binding.btnStatusSold.setOnClickListener(v -> changeStatus("已转卖"));
        binding.btnStatusScrapped.setOnClickListener(v -> changeStatus("已报废"));
    }

    private void changeStatus(String newStatus) {
        if (currentItem == null) return;
        com.example.my_project1.data.model.item.ItemStatus newStatusEnum = com.example.my_project1.data.model.item.ItemStatus.fromDescription(newStatus);
        if (newStatusEnum == currentItem.getStatus()) return;
        currentItem.setStatus(newStatusEnum);
//        viewModel.update(currentItem, (success, message) -> {
//            if (success) {
//                updateStatusButtonsUI(newStatus);
//                SnackbarUtils.showSuccess(binding.getRoot(), "已切换状态为「" + newStatus + "」");
//            }
//        });
    }

    private void updateStatusButtonsUI(String status) {
        setSingleStatusButtonStyle(binding.btnStatusInUse, "在用".equals(status));
        setSingleStatusButtonStyle(binding.btnStatusIdle, "闲置".equals(status));
        setSingleStatusButtonStyle(binding.btnStatusSold, "已转卖".equals(status));
        setSingleStatusButtonStyle(binding.btnStatusScrapped, "已报废".equals(status));
    }

    private void setSingleStatusButtonStyle(TextView btn, boolean isSelected) {
        if (isSelected) {
            btn.setBackgroundResource(R.drawable.bg_pill_black);
            btn.setTextColor(Color.WHITE);
        } else {
            btn.setBackgroundResource(R.drawable.bg_pill_white);
            btn.setTextColor(Color.parseColor("#1A1A1A"));
        }
    }

   private void showDeleteConfirmDialog() {
        new ConfirmDialog(this)
            .setTitle("删除物品")
            .setMessage("确定要删除「" + currentItem.getName() + "」吗？")
            .setConfirmListener(() -> {
                viewModel.deleteItem(currentItem, response -> {
                    if (response.isSuccess()) {
                        finishWithAnim();
                    } else {
                        SnackbarUtils.showError(binding.getRoot(), "删除失败: " + response.getMessage());
                    }
                });
            })
            .show();
    }

    private void finishWithAnim() {
        finish();
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
    }
}
