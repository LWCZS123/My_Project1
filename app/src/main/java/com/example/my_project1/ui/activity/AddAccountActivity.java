package com.example.my_project1.ui.activity;

import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.my_project1.R;
import com.example.my_project1.data.model.account.Account;
import com.example.my_project1.data.model.account.AccountGroup;
import com.example.my_project1.databinding.ActivityAddAccountBinding;
import com.example.my_project1.ui.fragment.BalanceAdjustmentBottomSheetFragment;
import com.example.my_project1.ui.fragment.IconAccountBottomSheet;
import com.example.my_project1.ui.fragment.SelectGroupBottomSheetFragment;
import com.example.my_project1.ui.viewmodel.accountvm.AccountViewModel;
import com.example.my_project1.utils.SnackbarUtils;

import java.util.Calendar;
import java.util.Locale;

import cn.bmob.v3.BmobUser;

public class AddAccountActivity extends AppCompatActivity {

    private static final String TAG = "AddAccountActivity";

    private ActivityAddAccountBinding binding;
    private AccountViewModel viewModel;

    private String accountType; // e.g., "支付宝", "信用卡"
    private String accountCategory; // "资金账户", "信用账户", "充值账户"
    private int iconRes;
    private String selectedIconUrl;
    
    private String selectedGroupId;
    private boolean isCreditType = false;
    private int billingDay = 0;
    private int repaymentDay = 0;

    private Account editAccount;
    private boolean isEditMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().setStatusBarColor(Color.TRANSPARENT);

        WindowInsetsControllerCompat insetsController =
                WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (insetsController != null) {
            insetsController.setAppearanceLightStatusBars(true);
        }

        binding = ActivityAddAccountBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            int top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
            v.setPadding(0, top, 0, 0);
            return insets;
        });

        viewModel = new ViewModelProvider(this).get(AccountViewModel.class);

        parseIntent();
        initUi();
        setupListeners();
        if (!isEditMode) {
            findDefaultGroup(); // 恢复自动匹配分组逻辑
        }
    }

    private void parseIntent() {
        editAccount = (Account) getIntent().getSerializableExtra("editAccount");
        if (editAccount != null) {
            isEditMode = true;
            accountType = editAccount.getAccountType();
            accountCategory = editAccount.getCategory();
            selectedIconUrl = editAccount.getIconUrl();
            selectedGroupId = editAccount.getGroupId();
            isCreditType = editAccount.isCredit();
            billingDay = editAccount.getBillingDay();
            repaymentDay = editAccount.getRepaymentDay();
        } else {
            accountType = getIntent().getStringExtra("accountName");
            iconRes = getIntent().getIntExtra("accountIconRes", R.drawable.ic_wallet);
            accountCategory = getIntent().getStringExtra("accountCategory");
            selectedGroupId = getIntent().getStringExtra("groupId"); // 🔑 获取传入的分组ID

            if (accountCategory != null) {
                isCreditType = accountCategory.equals("信用账户");
            }
        }
    }

    private void initUi() {
        if (isEditMode) {
            binding.tvToolbarTitle.setText("编辑账户");
            binding.etAccountName.setText(editAccount.getName());
            binding.etAccountRemark.setText(editAccount.getRemark());
            binding.etCardNumber.setText(editAccount.getCardNumber());
            binding.switchIncludeTotal.setChecked(editAccount.isIncludeInTotal());
            binding.switchCanBeSelected.setChecked(editAccount.isCanBeSelected());
            
            if (selectedIconUrl != null) {
                com.example.my_project1.utils.ImageLoaderUtils.loadThumbnail(this, selectedIconUrl, binding.ivAccountIcon);
            } else {
                binding.ivAccountIcon.setImageResource(R.drawable.ic_wallet);
            }

            if (isCreditType) {
                binding.tvBalanceLabel.setText("当前欠款");
                binding.etBalance.setText(String.valueOf(Math.abs(editAccount.getBalance())));
                binding.etCreditLimit.setText(String.valueOf(editAccount.getCreditLimit()));
                binding.switchIncludeBill.setChecked(editAccount.isIncludeBill());
                if (billingDay > 0) binding.tvBillingDay.setText("每月" + billingDay + "日");
                if (repaymentDay > 0) binding.tvRepaymentDay.setText("每月" + repaymentDay + "日");
                
                binding.layoutCreditLimit.setVisibility(View.VISIBLE);
                binding.dividerLimit.setVisibility(View.VISIBLE);
                binding.cardDateInfo.setVisibility(View.VISIBLE);
            } else {
                binding.tvBalanceLabel.setText("账户余额");
                binding.etBalance.setText(String.valueOf(editAccount.getBalance()));
                binding.cardDateInfo.setVisibility(View.GONE);
            }
            
            updateGroupNameText();
        } else {
            binding.etAccountName.setText(accountType);
            binding.ivAccountIcon.setImageResource(iconRes);
            
            if (isCreditType) {
                binding.tvToolbarTitle.setText("添加信用账户");
                binding.tvBalanceLabel.setText("当前欠款");
                binding.etBalance.setHint("请输入当前欠款金额");
                
                binding.layoutCreditLimit.setVisibility(View.VISIBLE);
                binding.dividerLimit.setVisibility(View.VISIBLE);
                binding.cardDateInfo.setVisibility(View.VISIBLE);
            } else {
                binding.tvToolbarTitle.setText("添加账户");
                binding.tvBalanceLabel.setText("账户余额");
                binding.etBalance.setHint("请输入账户余额");
                binding.cardDateInfo.setVisibility(View.GONE);
            }

            if (selectedGroupId != null) {
                updateGroupNameText();
            }
        }
    }

    private void updateGroupNameText() {
        if (selectedGroupId != null) {
            viewModel.getAccountGroups().observe(this, groups -> {
                if (groups != null) {
                    for (AccountGroup group : groups) {
                        if (group.getObjectId().equals(selectedGroupId)) {
                            binding.btnMoveGroup.setText("所属分组：" + group.getName());
                            break;
                        }
                    }
                }
            });
        }
    }

    private void setupListeners() {
        binding.btnBack.setOnClickListener(v -> finish());
        
        binding.btnSave.setOnClickListener(v -> saveAccount());
        
        binding.btnMoveGroup.setOnClickListener(v -> showSelectGroupDialog());

        // 🔑 点击余额输入框，弹出计算器键盘
        binding.etBalance.setFocusable(false);
        binding.etBalance.setOnClickListener(v -> {
            Account tempAccount = new Account();
            tempAccount.setCredit(isCreditType);
            String currentVal = binding.etBalance.getText().toString().trim();
            try {
                double val = Double.parseDouble(currentVal);
                tempAccount.setBalance(isCreditType ? -val : val);
            } catch (Exception ignored) {}

            BalanceAdjustmentBottomSheetFragment fragment = BalanceAdjustmentBottomSheetFragment.newInstance(tempAccount);
            fragment.setOnBalanceAdjustedListener((newBalance, recordAsTransaction) -> {
                binding.etBalance.setText(String.format(Locale.US, "%.2f", Math.abs(newBalance)));
            });
            fragment.show(getSupportFragmentManager(), "BalanceAdjustment");
        });

        // 🔑 信用卡额度输入框，也弹出计算器键盘
        binding.etCreditLimit.setFocusable(false);
        binding.etCreditLimit.setOnClickListener(v -> {
            Account tempAccount = new Account();
            tempAccount.setCredit(false); // 额度输入总是显示正数，不按债务逻辑反转
            String currentVal = binding.etCreditLimit.getText().toString().trim();
            try {
                double val = Double.parseDouble(currentVal);
                tempAccount.setBalance(val);
            } catch (Exception ignored) {}

            BalanceAdjustmentBottomSheetFragment fragment = BalanceAdjustmentBottomSheetFragment.newInstance(tempAccount);
            fragment.setOnBalanceAdjustedListener((newVal, recordAsTransaction) -> {
                binding.etCreditLimit.setText(String.format(Locale.US, "%.2f", Math.abs(newVal)));
            });
            fragment.show(getSupportFragmentManager(), "CreditLimitInput");
        });

        binding.ivAccountIcon.setOnClickListener(v -> {
            if ("储蓄卡".equals(accountType) || "信用卡".equals(accountType)) {
                IconAccountBottomSheet sheet = new IconAccountBottomSheet();
                sheet.setOnlyBanks(true);
                sheet.setOnIconSelectedListener(icon -> {
                    if (icon == null) return;
                    iconRes = -1; // 不再使用本地资源
                    if (icon.getName() != null && !icon.getName().isEmpty()) {
                        binding.etAccountName.setText(icon.getName());
                    }
                    selectedIconUrl = icon.getUrl();
                    if (!isFinishing() && !isDestroyed()) {
                        com.example.my_project1.utils.ImageLoaderUtils.loadThumbnail(this, icon.getUrl(), binding.ivAccountIcon);
                    }
                });
                sheet.show(getSupportFragmentManager(), "SelectBankIcon");
            }
        });

        // 日期选择使用 CustomDateTimePickerFragment
        binding.tvBillingDay.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            if (billingDay > 0) calendar.set(Calendar.DAY_OF_MONTH, billingDay);
            
            com.example.my_project1.ui.fragment.CustomDateTimePickerFragment.show(
                    getSupportFragmentManager(),
                    calendar,
                    selectedCalendar -> {
                        billingDay = selectedCalendar.get(Calendar.DAY_OF_MONTH);
                        binding.tvBillingDay.setText("每月" + billingDay + "日");
                        binding.tvBillingDay.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
                    }
            );
        });

        binding.tvRepaymentDay.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            if (repaymentDay > 0) calendar.set(Calendar.DAY_OF_MONTH, repaymentDay);

            com.example.my_project1.ui.fragment.CustomDateTimePickerFragment.show(
                    getSupportFragmentManager(),
                    calendar,
                    selectedCalendar -> {
                        repaymentDay = selectedCalendar.get(Calendar.DAY_OF_MONTH);
                        binding.tvRepaymentDay.setText("每月" + repaymentDay + "日");
                        binding.tvRepaymentDay.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
                    }
            );
        });
    }

    private void findDefaultGroup() {
        if (TextUtils.isEmpty(accountCategory)) return;

        viewModel.getAccountGroups().observe(this, groups -> {
            if (groups != null && selectedGroupId == null) {
                for (AccountGroup group : groups) {
                    if (group.getName().equals(accountCategory)) {
                        selectedGroupId = (group.getObjectId() != null && !group.getObjectId().isEmpty()) ?
                                group.getObjectId() : group.getName();
                        binding.btnMoveGroup.setText("所属分组：" + group.getName());
                        break;
                    }
                }
            }
        });
    }

    private void showSelectGroupDialog() {
        viewModel.getAccountGroups().observe(this, groups -> {
            if (groups == null || groups.isEmpty()) {
                Toast.makeText(this, "暂无分组，请先创建", Toast.LENGTH_SHORT).show();
                return;
            }
            SelectGroupBottomSheetFragment fragment = SelectGroupBottomSheetFragment.newInstance(groups, selectedGroupId);
            fragment.setOnGroupSelectedListener(group -> {
                selectedGroupId = (group.getObjectId() != null && !group.getObjectId().isEmpty()) ?
                        group.getObjectId() : group.getName();
                binding.btnMoveGroup.setText("所属分组：" + group.getName());
            });
            fragment.show(getSupportFragmentManager(), "SelectGroup");
        });
    }

    private void saveAccount() {
        String name = binding.etAccountName.getText().toString().trim();
        String balanceStr = binding.etBalance.getText().toString().trim();
        
        if (TextUtils.isEmpty(name)) {
            SnackbarUtils.showError(binding.getRoot(), "请输入账户名称");
            return;
        }

        double balance = 0;
        try {
            balance = Double.parseDouble(balanceStr);
        } catch (Exception ignored) {}

        // 如果是信用账户，余额存为负数表示欠款
        if (isCreditType && balance > 0) {
            balance = -balance;
        }

        Account account = isEditMode ? editAccount : new Account();
        account.setName(name);
        account.setBalance(balance);
        account.setRemark(binding.etAccountRemark.getText().toString().trim());
        account.setCardNumber(binding.etCardNumber.getText().toString().trim());
        account.setGroupId(selectedGroupId);
        account.setAccountType(accountType);
        account.setCategory(accountCategory);
        account.setIconUrl(selectedIconUrl);
        account.setCredit(isCreditType);
        account.setIncludeInTotal(binding.switchIncludeTotal.isChecked());
        account.setCanBeSelected(binding.switchCanBeSelected.isChecked());
        
        // 信用账户特有字段
        if (isCreditType) {
            String limitStr = binding.etCreditLimit.getText().toString().trim();
            double limit = 0;
            try {
                limit = Double.parseDouble(limitStr);
            } catch (Exception ignored) {}
            account.setCreditLimit(limit);
            account.setIncludeBill(binding.switchIncludeBill.isChecked());
            account.setBillingDay(billingDay);
            account.setRepaymentDay(repaymentDay);
        }

        BmobUser user = BmobUser.getCurrentUser();
        if (user != null) {
            account.setUserId(user.getObjectId());
        }

        if (isEditMode) {
            viewModel.updateAccount(account, (success, message) -> {
                if (success) {
                    Toast.makeText(this, "更新成功", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    SnackbarUtils.showError(binding.getRoot(), "更新失败: " + message);
                }
            });
        } else {
            viewModel.insertAccount(account, (success, message) -> {
                if (success) {
                    Toast.makeText(this, "保存成功", Toast.LENGTH_SHORT).show();
                    finish();
                } else {
                    SnackbarUtils.showError(binding.getRoot(), "保存失败: " + message);
                }
            });
        }
    }
}
