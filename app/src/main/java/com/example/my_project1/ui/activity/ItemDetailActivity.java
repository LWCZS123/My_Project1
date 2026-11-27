package com.example.my_project1.ui.activity;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.my_project1.R;
import com.example.my_project1.data.model.item.ItemEntity;
import com.example.my_project1.data.model.item.ItemStatus;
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
        getWindow().setNavigationBarColor(Color.WHITE);

        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        insetsController.setAppearanceLightStatusBars(true);
        insetsController.setAppearanceLightNavigationBars(true);

        ViewCompat.setOnApplyWindowInsetsListener(binding.layoutHeroContent, (v, insets) -> {
            int top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            v.setPadding(v.getPaddingLeft(), top, v.getPaddingRight(), v.getPaddingBottom());
            return insets;
        });

        int baseBottomPadding = binding.bottomActionBar.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomActionBar, (v, insets) -> {
            int bottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
            v.setPadding(v.getPaddingLeft(), v.getPaddingTop(), v.getPaddingRight(), baseBottomPadding + bottom);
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
        binding.btnFavorite.setOnClickListener(v -> SnackbarUtils.showSuccess(binding.getRoot(), "已点击收藏"));
        binding.btnMore.setOnClickListener(v -> SnackbarUtils.showSuccess(binding.getRoot(), "更多选项"));

        binding.btnEditItem.setOnClickListener(v -> openEditItem());
        binding.tvEditInfoLink.setOnClickListener(v -> openEditItem());
        binding.btnDeleteItem.setOnClickListener(v -> showDeleteConfirmDialog());
    }

    private void displayItemDetail(ItemEntity item) {
        binding.tvDetailName.setText(item.getName() != null ? item.getName() : "未命名");

        if (item.getPurchaseDate() > 0) {
            binding.tvPurchaseDateHeader.setText(dateFormat.format(new Date(item.getPurchaseDate())) + " 购入");
        } else {
            binding.tvPurchaseDateHeader.setText("— 购入");
        }

        // 四个指标卡片数据填充
        binding.tvStatTotalPrice.setText(String.format(Locale.getDefault(), "¥%.2f", item.getPrice()));
        binding.tvStatDailyCost.setText(String.format(Locale.getDefault(), "¥%.2f", item.getDailyCost()));

        long days = 0;
        if (item.getPurchaseDate() > 0) {
            long diffMillis = System.currentTimeMillis() - item.getPurchaseDate();
            days = Math.max(0, diffMillis / (1000L * 60 * 60 * 24));
        }
        binding.tvStatDays.setText(days + " 天");

        ItemStatus status = item.getStatus() != null ? item.getStatus() : ItemStatus.IN_USE;
        binding.tvStatStatus.setText(status.getDescription());
        applyStatusStyle(status);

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
    }

    private void openEditItem() {
        if (currentItem == null) return;
        Intent intent = new Intent(ItemDetailActivity.this, AddItemActivity.class);
        intent.putExtra(AddItemActivity.EXTRA_ITEM_ID, currentItem.getId());
        startActivity(intent);
        overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
    }

    private void applyStatusStyle(ItemStatus status) {
        int textColor;
        int bgColor;
        switch (status) {
            case IDLE:
                textColor = Color.parseColor("#D97706");
                bgColor = Color.parseColor("#FEF3C7");
                break;
            case SOLD:
                textColor = Color.parseColor("#315CF5");
                bgColor = Color.parseColor("#EEF3FF");
                break;
            case SCRAPPED:
                textColor = Color.parseColor("#64748B");
                bgColor = Color.parseColor("#F1F5F9");
                break;
            case IN_USE:
            default:
                textColor = Color.parseColor("#059669");
                bgColor = Color.parseColor("#ECFDF5");
                break;
        }
        binding.tvStatStatus.setTextColor(textColor);
        binding.tvStatStatus.setBackgroundTintList(ColorStateList.valueOf(bgColor));
    }

    private String formatText(String text) {
        return (text != null && !text.trim().isEmpty()) ? text : "—";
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
