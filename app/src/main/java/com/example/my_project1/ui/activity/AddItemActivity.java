package com.example.my_project1.ui.activity;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.my_project1.R;
import com.example.my_project1.data.model.item.ItemEntity;
import com.example.my_project1.data.model.item.ItemStatus;
import com.example.my_project1.databinding.ActivityAddItemBinding;
import com.example.my_project1.ui.fragment.CustomDateTimePickerFragment;
import com.example.my_project1.ui.viewmodel.item.ItemViewModel;
import com.example.my_project1.utils.ImageLoaderUtils;
import com.example.my_project1.utils.SnackbarUtils;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class AddItemActivity extends AppCompatActivity {

    public static final String EXTRA_ITEM_ID = "extra_item_id";

    private ActivityAddItemBinding binding;
    private ItemViewModel viewModel;

    private ItemEntity editingItem;

    private long selectedPurchaseDate = System.currentTimeMillis();
    private Long selectedWarrantyDate = null;
    private ItemStatus selectedStatus =ItemStatus.IN_USE;
    private String selectedIconUrl;
    private String selectedIconBgColor;
    //定义图标选择器
    private final ActivityResultLauncher<Intent> iconPickerLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),result -> {
                if(result.getResultCode() != RESULT_OK){
                    return;
                }
                Intent data = result.getData();
                selectedIconUrl = data.getStringExtra(IconSelectionActivity.EXTRA_ICON_URI);
                selectedIconBgColor = data.getStringExtra(IconSelectionActivity.EXTRA_ICON_BG_COLOR);
                if(selectedIconUrl != null && !selectedIconUrl.isEmpty()){
                    ImageLoaderUtils.load(
                            this,
                            selectedIconUrl,
                            binding.ivItemPreview
                    );
                }
            }
    );

    private final String[] CATEGORIES = {"电子数码", "家用电器", "家具家居", "服饰鞋包", "美妆护肤", "文具图书", "运动户外", "交通出行", "其他"};

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddItemBinding.inflate(getLayoutInflater());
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

        setupSpinners();
        setupStatusTabs();
        setupDatePickers();


        binding.tvPurchaseDate.setText(dateFormat.format(new Date(selectedPurchaseDate)));

        long itemId = getIntent().getLongExtra(EXTRA_ITEM_ID, -1);
        if (itemId > 0) {
            binding.tvPageTitle.setText("编辑物品");
            editText(itemId);
        }

        binding.ivItemPreview.setOnClickListener(v->{
            openPhotoIcon();
        });
        binding.btnBack.setOnClickListener(v -> finishWithAnim());
        binding.btnSave.setOnClickListener(v -> saveItem());

    }

    private void editText(long itemId) {
        viewModel.getItemById(itemId).observe(this,item -> {
            editingItem = item;
            binding.etName.setText(item.getName() != null ? item.getName() : "未命名");
            // 回填物品状态，并立即刷新选中样式
            selectedStatus = item.getStatus() != null
                    ? item.getStatus()
                    : ItemStatus.IN_USE;
            updateStatusTabsUI();
            setSpinnerSelectionByName(item.getCategory());
            binding.etBrand.setText(item.getBrand());
            String purchaseInfo = String.valueOf(item.getPrice());
            binding.etPrice.setText(purchaseInfo);
            Double currentValue = item.getCurrentValue();
            binding.etCurrentValue.setText(
                    currentValue != null ? String.valueOf(currentValue) : "");
            binding.tvPurchaseDate.setText(item.getPurchaseDate() > 0 ? dateFormat.format(new Date(item.getPurchaseDate())) : "—");
            if (item.getWarrantyExpiryDate() != null && item.getWarrantyExpiryDate() > 0) {
                selectedWarrantyDate = item.getWarrantyExpiryDate();
                binding.tvWarrantyDate.setText(dateFormat.format(new Date(item.getWarrantyExpiryDate())));
            } else {
//                binding.tvWarrantyDate.setText("—");
            }

            binding.etLocation.setText(item.getLocation());
            binding.etChannel.setText(item.getChannel());
            binding.etRemark.setText(item.getRemark());
            selectedIconUrl = item.getImageUrl();
            ImageLoaderUtils.load(this,editingItem.getImageUrl(),binding.ivItemPreview);
        });
    }


    private void setSpinnerSelectionByName(String categoryName) {
        if (categoryName == null || categoryName.trim().isEmpty()) {
            binding.spinnerCategory.setSelection(0);
            return;
        }

        for (int i = 0; i < CATEGORIES.length; i++) {
            if (CATEGORIES[i].equals(categoryName.trim())) {
                binding.spinnerCategory.setSelection(i);
                return;
            }
        }

        // 未匹配到分类时，默认选择第一项
        binding.spinnerCategory.setSelection(0);
    }

    private void setupSpinners() {
        ArrayAdapter<String> catAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, CATEGORIES);
        catAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.spinnerCategory.setAdapter(catAdapter);
    }

    private void setupStatusTabs() {
        View.OnClickListener listener = v -> {
            int id = v.getId();
            if (id == R.id.tab_status_in_use) {
                selectedStatus = ItemStatus.IN_USE;
            } else if (id == R.id.tab_status_idle) {
                selectedStatus = ItemStatus.IDLE;
            } else if (id == R.id.tab_status_sold) {
                selectedStatus = ItemStatus.SOLD;
            } else if (id == R.id.tab_status_scrapped) {
                selectedStatus = ItemStatus.SCRAPPED;
            }
            updateStatusTabsUI();
        };

        binding.tabStatusInUse.setOnClickListener(listener);
        binding.tabStatusIdle.setOnClickListener(listener);
        binding.tabStatusSold.setOnClickListener(listener);
        binding.tabStatusScrapped.setOnClickListener(listener);

        updateStatusTabsUI();
    }

    private void updateStatusTabsUI() {
        setSingleTabStyle(binding.tabStatusInUse, ItemStatus.IN_USE.equals(selectedStatus));
        setSingleTabStyle(binding.tabStatusIdle, ItemStatus.IDLE.equals(selectedStatus));
        setSingleTabStyle(binding.tabStatusSold, ItemStatus.SOLD.equals(selectedStatus));
        setSingleTabStyle(binding.tabStatusScrapped, ItemStatus.SCRAPPED.equals(selectedStatus));
    }


    private void setSingleTabStyle(TextView tab, boolean isSelected) {
        if (isSelected) {
            tab.setBackgroundResource(R.drawable.bg_tab_selected1);
            tab.setTextColor(Color.parseColor("#2F5FFF"));
            tab.setTypeface(null, Typeface.BOLD);
        } else {
            tab.setBackground(null);
            tab.setTextColor(Color.parseColor("#666666"));
            tab.setTypeface(null, Typeface.NORMAL);
        }
    }

    private void setupDatePickers() {
        binding.layoutPurchaseDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            if (selectedPurchaseDate != 0) {
                cal.setTimeInMillis(selectedPurchaseDate);
            }
            CustomDateTimePickerFragment.show(getSupportFragmentManager(), cal, date -> {
                selectedPurchaseDate = date.getTimeInMillis();
                binding.tvPurchaseDate.setText(dateFormat.format(new Date(selectedPurchaseDate)));
            });
        });

        binding.layoutWarrantyDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            if (selectedWarrantyDate != null) {
                cal.setTimeInMillis(selectedWarrantyDate);
            }
            CustomDateTimePickerFragment.show(getSupportFragmentManager(), cal, date -> {
                selectedWarrantyDate = date.getTimeInMillis();
                binding.tvWarrantyDate.setText(dateFormat.format(new Date(selectedWarrantyDate)));
            });
        });
    }


    private void saveItem() {
        String name = binding.etName.getText().toString().trim();
        if (name.isEmpty()) {
            SnackbarUtils.showError(binding.getRoot(), "请输入物品名称");
            return;
        }

        // 校验保修日期
        if (!validateDates()) {
            return;
        }


        String priceStr = binding.etPrice.getText().toString().trim();
        double price = 0;
        if (!priceStr.isEmpty()) {
            try {
                price = Double.parseDouble(priceStr);
            } catch (Exception ignored) {}
        }

        String valStr = binding.etCurrentValue.getText().toString().trim();
        Double currentValue = null;
        if (!valStr.isEmpty()) {
            try {
                currentValue = Double.parseDouble(valStr);
            } catch (Exception ignored) {}
        }

        ItemEntity item = editingItem != null ? editingItem : new ItemEntity();
        item.setName(name);
        item.setCategory(CATEGORIES[binding.spinnerCategory.getSelectedItemPosition()]);
        item.setBrand(binding.etBrand.getText().toString().trim());
        item.setPrice(price);
        item.setPurchaseDate(selectedPurchaseDate);
        item.setCurrentValue(currentValue);
        item.setStatus(selectedStatus);
        item.setLocation(binding.etLocation.getText().toString().trim());
        item.setChannel(binding.etChannel.getText().toString().trim());
        item.setWarrantyExpiryDate(selectedWarrantyDate);
        item.setRemark(binding.etRemark.getText().toString().trim());
        item.setImageUrl(selectedIconUrl);

        if (editingItem != null){
            viewModel.updateItem(item,response -> {
                if (response.isSuccess()){
                    Toast.makeText(this, "修改物品成功", Toast.LENGTH_SHORT).show();
                }
            });
        }else{
            viewModel.insertItem(item,response -> {
                if (response.isSuccess()){
                    Toast.makeText(this, "添加物品成功", Toast.LENGTH_SHORT).show();
                }
            });
        }



    }
    // 校验日期
    private boolean validateDates() {
        if (selectedWarrantyDate == null) {
            return true;
        }

        Calendar purchaseCalendar = Calendar.getInstance();
        purchaseCalendar.setTimeInMillis(selectedPurchaseDate);

        Calendar warrantyCalendar = Calendar.getInstance();
        warrantyCalendar.setTimeInMillis(selectedWarrantyDate);

        // 忽略时分秒，只比较日期
        purchaseCalendar.set(
                Calendar.HOUR_OF_DAY, 0
        );
        purchaseCalendar.set(Calendar.MINUTE, 0);
        purchaseCalendar.set(Calendar.SECOND, 0);
        purchaseCalendar.set(Calendar.MILLISECOND, 0);

        warrantyCalendar.set(
                Calendar.HOUR_OF_DAY, 0
        );
        warrantyCalendar.set(Calendar.MINUTE, 0);
        warrantyCalendar.set(Calendar.SECOND, 0);
        warrantyCalendar.set(Calendar.MILLISECOND, 0);

        if (!warrantyCalendar.after(purchaseCalendar)) {
            SnackbarUtils.showError(
                    binding.getRoot(),
                    "保修日期必须晚于购买日期"
            );
            return false;
        }

        return true;
    }

    private void openPhotoIcon() {
        Intent intent = new Intent(AddItemActivity.this, IconSelectionActivity.class);
        intent.putExtra(IconSelectionActivity.EXTRA_PICK_ONLY, true);
        intent.putExtra(IconSelectionActivity.EXTRA_TITLE, "选择图标");
        intent.putExtra(IconSelectionActivity.EXTRA_ICON_URI, selectedIconUrl);
        intent.putExtra(IconSelectionActivity.EXTRA_ICON_BG_COLOR,
                selectedIconBgColor);
        iconPickerLauncher.launch(intent);
    }

    private void finishWithAnim() {
        finish();
        overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
    }
}
