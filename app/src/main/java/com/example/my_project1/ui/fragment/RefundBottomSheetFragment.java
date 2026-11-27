package com.example.my_project1.ui.fragment;

import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.my_project1.R;
import com.example.my_project1.data.model.SyncState;
import com.example.my_project1.data.model.account.Account;
import com.example.my_project1.data.model.bill.Bill;
import com.example.my_project1.databinding.LayoutRefundBottomSheetBinding;
import com.example.my_project1.ui.viewmodel.billvm.BillViewModel;
import com.example.my_project1.utils.ImageLoaderUtils;
import com.example.my_project1.utils.SnackbarUtils;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * RefundBottomSheetFragment - 退款底部弹窗 Fragment
 * -------------------------------------------------------
 * 功能：
 * 1. 展示原账单金额与类别信息
 * 2. 支持调整退款金额、退款到账账户、退款时间及输入退款备注
 * 3. 确认后更新原账单退款状态，并生成“退款入账”账单且联动账户余额与 Bmob 云端同步
 */
public class RefundBottomSheetFragment extends BottomSheetDialogFragment {

    public interface OnRefundCompletedListener {
        void onCompleted(Bill updatedBill);
    }

    private static final String ARG_BILL = "arg_bill";

    private LayoutRefundBottomSheetBinding binding;
    private Bill bill;
    private BillViewModel billViewModel;

    private double refundAmount;
    private Date refundTime;
    private String refundAccountId;
    private String refundAccountName;
    private Account selectedRefundAccount;

    private OnRefundCompletedListener listener;

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

    public static RefundBottomSheetFragment newInstance(Bill bill) {
        RefundBottomSheetFragment fragment = new RefundBottomSheetFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_BILL, bill);
        fragment.setArguments(args);
        return fragment;
    }

    public void setOnRefundCompletedListener(OnRefundCompletedListener listener) {
        this.listener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            bill = (Bill) getArguments().getSerializable(ARG_BILL);
        }
        if (bill != null) {
            refundAmount = bill.isRefunded() && bill.getRefundAmount() > 0 ? bill.getRefundAmount() : bill.getAmount();
            refundTime = bill.getRefundTime() != null ? bill.getRefundTime() : new Date();
            refundAccountId = bill.getRefundAccountId();
            refundAccountName = bill.getRefundAccountName();
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        dialog.setOnShowListener(dialogInterface -> {
            BottomSheetDialog d = (BottomSheetDialog) dialogInterface;
            View bottomSheet = d.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (bottomSheet != null) {
                bottomSheet.setBackgroundResource(android.R.color.transparent);
                BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(bottomSheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            }
        });

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = LayoutRefundBottomSheetBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        billViewModel = new ViewModelProvider(requireActivity()).get(BillViewModel.class);

        bindBillHeader();
        bindFormValues();
        setupClickListeners();
    }

    private void bindBillHeader() {
        if (bill == null) return;

        String categoryName = bill.getCategoryName();
        binding.tvCategoryName.setText(categoryName != null ? categoryName : "未分类");

        ImageLoaderUtils.loadHomeBillCategoryIcon(requireContext(), bill.getCategoryIconUrl(), binding.ivCategoryIcon);
        binding.ivCategoryIcon.setBackground(null);

        if (bill.getCategoryIconBackgroundColor() != null && !bill.getCategoryIconBackgroundColor().trim().isEmpty()) {
            try {
                int color = Color.parseColor(bill.getCategoryIconBackgroundColor().trim());
                binding.cardCategoryIcon.setCardBackgroundColor(color);
            } catch (Exception e) {
                binding.cardCategoryIcon.setCardBackgroundColor(Color.parseColor("#2563EB"));
            }
        } else {
            binding.cardCategoryIcon.setCardBackgroundColor(Color.parseColor("#2563EB"));
        }

        if (bill.getBillTime() != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
            binding.tvBillTime.setText(sdf.format(bill.getBillTime()));
        }

        if (bill.isRefunded()) {
            binding.tvStatusTag.setText("已退款");
            binding.tvStatusTag.setBackgroundResource(R.drawable.bg_pill_category);
        } else {
            binding.tvStatusTag.setText("待退款");
            binding.tvStatusTag.setBackgroundResource(R.drawable.bg_pill_category);
        }

        binding.tvBillAmount.setText(String.format(Locale.getDefault(), "¥%.2f", bill.getAmount()));

        if (bill.getAccountId() != null || bill.getLocalAccountId() > 0) {
            com.example.my_project1.ui.viewmodel.accountvm.AccountViewModel accountViewModel =
                    new ViewModelProvider(requireActivity()).get(com.example.my_project1.ui.viewmodel.accountvm.AccountViewModel.class);
            accountViewModel.getAccountLive(bill.getAccountId(), bill.getLocalAccountId()).observe(getViewLifecycleOwner(), account -> {
                if (account != null && account.getName() != null && !account.getName().isEmpty()) {
                    binding.tvBillAccount.setText(account.getName());
                    if (refundAccountName == null || refundAccountName.isEmpty()) {
                        refundAccountName = account.getName();
                        refundAccountId = account.getObjectId() != null ? account.getObjectId() : String.valueOf(account.getId());
                        selectedRefundAccount = account;
                        binding.tvRefundAccount.setText(refundAccountName);
                        binding.tvRefundAccount.setTextColor(Color.parseColor("#1E293B"));
                    }
                } else {
                    binding.tvBillAccount.setText("原付款账户");
                }
            });
        } else {
            binding.tvBillAccount.setText("原付款账户");
        }
    }

    private void bindFormValues() {
        binding.tvRefundAmount.setText(formatAmountString(refundAmount));
        binding.tvRefundTime.setText(dateFormat.format(refundTime));

        if (refundAccountName != null && !refundAccountName.trim().isEmpty()) {
            binding.tvRefundAccount.setText(refundAccountName);
            binding.tvRefundAccount.setTextColor(Color.parseColor("#1E293B"));
        } else {
            binding.tvRefundAccount.setText("未选择");
            binding.tvRefundAccount.setTextColor(Color.parseColor("#64748B"));
        }

        if (bill.getRefundRemark() != null) {
            binding.etRefundRemark.setText(bill.getRefundRemark());
        }
    }

    private void setupClickListeners() {
        binding.cardBack.setOnClickListener(v -> dismiss());

        // 确认保存退款
        binding.cardConfirm.setOnClickListener(v -> performSaveRefund());

        // 修改退款金额
        binding.rowRefundAmount.setOnClickListener(v -> showAmountDialog());

        // 修改退款时间
        binding.rowRefundTime.setOnClickListener(v -> showDatePicker());

        // 选择到账账户
        binding.rowRefundAccount.setOnClickListener(v -> showAccountPicker());
    }

    private String formatAmountString(double amount) {
        if (amount % 1 == 0) {
            return String.format(Locale.getDefault(), "%.0f", amount);
        } else {
            return String.format(Locale.getDefault(), "%.2f", amount);
        }
    }

    private void showAmountDialog() {
        BalanceAdjustmentBottomSheetFragment fragment = BalanceAdjustmentBottomSheetFragment.newInstance(refundAmount, "退款金额");
        fragment.setOnBalanceAdjustedListener((newAmount, recordAsTransaction) -> {
            if (newAmount <= 0) {
                SnackbarUtils.showWarning(binding.getRoot(), "退款金额必须大于0");
                return;
            }
            if (newAmount > bill.getAmount()) {
                SnackbarUtils.showWarning(binding.getRoot(), "退款金额不能超过账单原金额");
                return;
            }
            refundAmount = newAmount;
            binding.tvRefundAmount.setText(formatAmountString(refundAmount));
        });
        fragment.show(getChildFragmentManager(), "refund_amount_dialog");
    }

    private void showDatePicker() {
        Calendar cal = Calendar.getInstance();
        if (refundTime != null) {
            cal.setTime(refundTime);
        }
        CustomDateTimePickerFragment.show(
                getChildFragmentManager(),
                cal,
                selectedCal -> {
                    refundTime = selectedCal.getTime();
                    binding.tvRefundTime.setText(dateFormat.format(refundTime));
                }
        );
    }

    private void showAccountPicker() {
        BillChooseAccountFragment fragment = BillChooseAccountFragment.newInstance();
        fragment.setOnAccountChooseListener((account, iconUrl, accountName) -> {
            selectedRefundAccount = account;
            if (account != null) {
                refundAccountId = account.getObjectId() != null ? account.getObjectId() : String.valueOf(account.getId());
                refundAccountName = accountName;
            } else {
                refundAccountId = null;
                refundAccountName = accountName;
            }
            binding.tvRefundAccount.setText(refundAccountName != null ? refundAccountName : "未选择");
            binding.tvRefundAccount.setTextColor(Color.parseColor("#1E293B"));
        });
        fragment.show(getChildFragmentManager(), "choose_account");
    }

    private void performSaveRefund() {
        if (bill == null) return;

        bill.setRefunded(true);
        bill.setRefundAmount(refundAmount);
        bill.setRefundTime(refundTime);
        bill.setRefundAccountId(refundAccountId);
        bill.setRefundAccountName(refundAccountName);
        bill.setRefundRemark(binding.etRefundRemark.getText().toString().trim());
        bill.setSyncState(SyncState.TO_UPDATE);

        billViewModel.updateBill(bill);

        // 创建名为 "退款入账" 的入账账单（具备完整云端同步与余额联动）
        Bill refundIncomeBill = new Bill();
        refundIncomeBill.setType(1); // 1 = 收入
        refundIncomeBill.setCategoryName("退款入账");
        refundIncomeBill.setCategoryId("refund_income");
        refundIncomeBill.setCategoryIconUrl("ic_cashback");
        refundIncomeBill.setAmount(refundAmount);
        refundIncomeBill.setBillTime(refundTime != null ? refundTime : new Date());

        String userId = bill.getUserId() != null ? bill.getUserId() : billViewModel.getCurrentUserId();
        refundIncomeBill.setUserId(userId);
        refundIncomeBill.setBookId(bill.getBookId());
        refundIncomeBill.setSyncState(SyncState.TO_CREATE);

        String refBillKey = (bill.getId() > 0) ? String.valueOf(bill.getId()) : (bill.getObjectId() != null ? bill.getObjectId() : "");
        refundIncomeBill.setReimburseRemark("REF_BILL_ID:" + refBillKey);
        refundIncomeBill.setRefundRemark("REF_BILL_ID:" + refBillKey);

        if (selectedRefundAccount != null) {
            if (selectedRefundAccount.getObjectId() != null && !selectedRefundAccount.getObjectId().isEmpty()) {
                refundIncomeBill.setAccountId(selectedRefundAccount.getObjectId());
            }
            refundIncomeBill.setLocalAccountId(selectedRefundAccount.getId());
        } else if (refundAccountId != null && !refundAccountId.trim().isEmpty()) {
            try {
                long localId = Long.parseLong(refundAccountId.trim());
                refundIncomeBill.setLocalAccountId(localId);
            } catch (NumberFormatException e) {
                refundIncomeBill.setAccountId(refundAccountId.trim());
            }
        } else if (bill.getAccountId() != null || bill.getLocalAccountId() > 0) {
            refundIncomeBill.setAccountId(bill.getAccountId());
            refundIncomeBill.setLocalAccountId(bill.getLocalAccountId());
        }

        String customRemark = binding.etRefundRemark.getText().toString().trim();
        if (!customRemark.isEmpty()) {
            refundIncomeBill.setRemark("退款入账: " + customRemark);
        } else if (bill.getRemark() != null && !bill.getRemark().trim().isEmpty()) {
            refundIncomeBill.setRemark("退款入账: " + bill.getRemark());
        } else {
            refundIncomeBill.setRemark("账单退款入账");
        }

        refundIncomeBill.setCategoryIconBackgroundColor("#2563EB");
        billViewModel.insertBill(refundIncomeBill);

        View rootView = requireActivity().findViewById(android.R.id.content);
        if (rootView != null) {
            SnackbarUtils.showSuccess(rootView, "退款处理成功，已生成退款入账账单！");
        }

        if (listener != null) {
            listener.onCompleted(bill);
        }

        dismiss();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
