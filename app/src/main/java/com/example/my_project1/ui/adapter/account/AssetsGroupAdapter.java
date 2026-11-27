package com.example.my_project1.ui.adapter.account;

import android.animation.ValueAnimator;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.interpolator.view.animation.FastOutSlowInInterpolator;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.my_project1.data.model.account.Account;
import com.example.my_project1.data.model.account.AccountGroup;
import com.example.my_project1.databinding.ItemAssetGroupBinding;
import com.example.my_project1.ui.viewmodel.accountvm.AccountGroupUiModel;
import com.example.my_project1.ui.viewmodel.accountvm.AccountUiModel;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class AssetsGroupAdapter extends ListAdapter<AccountGroupUiModel, AssetsGroupAdapter.GroupViewHolder> {

    private static final Object PAYLOAD_EXPANSION = new Object();
    private static final long EXPANSION_DURATION_MS = 250L;

    private OnGroupActionClickListener groupActionClickListener;

    // ── 内部状态存储，维持与旧 Fragment 的兼容性 ──────────────────
    private boolean isAmountHidden = false;
    private List<AccountGroup> rawGroups = new ArrayList<>();
    private final Map<String, List<Account>> groupAccountsMap = new HashMap<>();
    private final Set<String> expandedGroupIds = new HashSet<>();

    public AssetsGroupAdapter() {
        super(new DiffUtil.ItemCallback<AccountGroupUiModel>() {
            @Override
            public boolean areItemsTheSame(@NonNull AccountGroupUiModel oldItem, @NonNull AccountGroupUiModel newItem) {
                return Objects.equals(oldItem.objectId, newItem.objectId);
            }

            @Override
            public boolean areContentsTheSame(@NonNull AccountGroupUiModel oldItem, @NonNull AccountGroupUiModel newItem) {
                return oldItem.equals(newItem);
            }
        });
    }

    // ==================== 维持兼容性方法 ====================

    public void setGroups(List<AccountGroup> groups) {
        this.rawGroups = groups != null ? new ArrayList<>(groups) : new ArrayList<>();
        pruneExpandedGroups();
        rebuildUiModels();
    }

    /**
     * Replaces the complete asset snapshot with a single RecyclerView update.
     * The assets screen receives groups and accounts together, so rebuilding once
     * avoids a full DiffUtil pass for every group.
     */
    public void setGroupsAndAccounts(List<AccountGroup> groups, Map<String, List<Account>> accountsByGroup) {
        this.rawGroups = groups != null ? new ArrayList<>(groups) : new ArrayList<>();
        this.groupAccountsMap.clear();
        if (accountsByGroup != null) {
            for (Map.Entry<String, List<Account>> entry : accountsByGroup.entrySet()) {
                this.groupAccountsMap.put(entry.getKey(), entry.getValue() == null
                        ? new ArrayList<>()
                        : new ArrayList<>(entry.getValue()));
            }
        }
        pruneExpandedGroups();
        rebuildUiModels();
    }

    public void setAmountHidden(boolean hidden) {
        this.isAmountHidden = hidden;
        rebuildUiModels();
    }

    public void updateAccountsForExpandedGroup(String groupId, List<Account> accounts) {
        groupAccountsMap.put(groupId, accounts != null ? new ArrayList<>(accounts) : new ArrayList<>());
        rebuildUiModels();
    }

    private void pruneExpandedGroups() {
        Set<String> visibleGroupIds = new HashSet<>();
        for (AccountGroup group : rawGroups) {
            visibleGroupIds.add(group.getObjectId());
        }
        expandedGroupIds.retainAll(visibleGroupIds);
    }

    public double getTotalPositiveAssets() {
        double total = 0;
        for (List<Account> accounts : groupAccountsMap.values()) {
            for (Account acc : accounts) {
                if (acc.isIncludeInTotal() && acc.getBalance() > 0) {
                    total += acc.getBalance();
                }
            }
        }
        return total;
    }

    public double getTotalNegativeAssets() {
        double total = 0;
        for (List<Account> accounts : groupAccountsMap.values()) {
            for (Account acc : accounts) {
                if (acc.isIncludeInTotal() && acc.getBalance() < 0) {
                    total += Math.abs(acc.getBalance());
                }
            }
        }
        return total;
    }

    private void rebuildUiModels() {
        List<AccountGroupUiModel> uiModels = new ArrayList<>();
        DecimalFormat df = new DecimalFormat("#,##0.00");

        for (AccountGroup group : rawGroups) {
            String groupId = group.getObjectId();
            List<Account> accounts = groupAccountsMap.get(groupId);
            
            double pos = 0, neg = 0;
            List<AccountUiModel> subUiModels = new ArrayList<>();
            
            if (accounts != null) {
                for (Account acc : accounts) {
                    if (acc.isIncludeInTotal()) {
                        if (acc.getBalance() > 0) pos += acc.getBalance();
                        else neg += Math.abs(acc.getBalance());
                        
                        subUiModels.add(new AccountUiModel(
                                acc.getId(),
                                acc.getObjectId(),
                                acc.getName(),
                                acc.getAccountType() != null ? acc.getAccountType() : acc.getRemark(),
                                "¥" + df.format(acc.getBalance()),
                                acc.getBalance() < 0 ? 0xFFFF6B6B : 0xFF333333,
                                "可用额度 ¥" + df.format(acc.getCreditLimit() + acc.getBalance()),
                                acc.isCredit(),
                                acc.getIconUrl(),
                                isAmountHidden,
                                true,
                                acc
                        ));
                    }
                }
            }

            uiModels.add(new AccountGroupUiModel(
                    group.getId(),
                    groupId,
                    group.getName(),
                    "(" + subUiModels.size() + ")",
                    "¥" + df.format(pos),
                    "¥" + df.format(neg),
                    neg > 0,
                    expandedGroupIds.contains(groupId),
                    subUiModels,
                    isAmountHidden,
                    group
            ));
        }
        submitList(uiModels);
    }

    public interface OnGroupActionClickListener {
        void onEditGroup(AccountGroup group);
        void onAccount(Account account);
        void onAccountDelete(Account account);
        void onAccountHide(Account account);
        void onAccountArchive(Account account);
        void onAccountEdit(Account account);
        void onGroupExpand(String groupId);
    }

    public void setOnGroupActionClickListener(OnGroupActionClickListener listener) {
        this.groupActionClickListener = listener;
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onAttachedToRecyclerView(recyclerView);
        recyclerView.setItemAnimator(null);
    }

    @NonNull
    @Override
    public GroupViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new GroupViewHolder(ItemAssetGroupBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull GroupViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    @Override
    public void onBindViewHolder(@NonNull GroupViewHolder holder, int position,
                                 @NonNull List<Object> payloads) {
        if (payloads.contains(PAYLOAD_EXPANSION)) {
            holder.bindExpansion(expandedGroupIds.contains(getItem(position).objectId));
        } else {
            holder.bind(getItem(position));
        }
    }

    class GroupViewHolder extends RecyclerView.ViewHolder {
        private final ItemAssetGroupBinding binding;
        private final AccountSubAdapter subAdapter;
        private ValueAnimator expansionAnimator;
        private String boundGroupId;
        private Runnable pendingExpansionRetry;
        private int expansionRetryCount;

        GroupViewHolder(ItemAssetGroupBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            this.subAdapter = new AccountSubAdapter();

            binding.rvSubAccounts.setLayoutManager(new LinearLayoutManager(binding.getRoot().getContext()));
            binding.rvSubAccounts.setAdapter(subAdapter);
            binding.rvSubAccounts.setNestedScrollingEnabled(false);
            binding.rvSubAccounts.setItemAnimator(null);

            subAdapter.setOnAccountClickListener(new AccountSubAdapter.OnAccountClickListener() {
                @Override public void onAccountClick(Account acc) { if (groupActionClickListener != null) groupActionClickListener.onAccount(acc); }
                @Override public void onAccountDelete(Account acc) { if (groupActionClickListener != null) groupActionClickListener.onAccountDelete(acc); }
                @Override public void onAccountHide(Account acc) { if (groupActionClickListener != null) groupActionClickListener.onAccountHide(acc); }
                @Override public void onAccountArchive(Account acc) { if (groupActionClickListener != null) groupActionClickListener.onAccountArchive(acc); }
                @Override public void onAccountEdit(Account acc) { if (groupActionClickListener != null) groupActionClickListener.onAccountEdit(acc); }
            });

            binding.layoutGroupActions.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && groupActionClickListener != null) {
                    AccountGroupUiModel uiModel = getItem(pos);
                    if (uiModel.objectId != null && uiModel.objectId.startsWith("CATEGORY_")) return;
                    groupActionClickListener.onEditGroup(uiModel.originalGroup);
                }
            });

            binding.layoutHeader.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;
                String groupId = getItem(pos).objectId;

                if (expandedGroupIds.contains(groupId)) expandedGroupIds.remove(groupId);
                else expandedGroupIds.add(groupId);

                if (groupActionClickListener != null) groupActionClickListener.onGroupExpand(groupId);
                notifyItemChanged(pos, PAYLOAD_EXPANSION);
            });
        }

        void bind(AccountGroupUiModel uiModel) {
            boundGroupId = uiModel.objectId;
            stopExpansionAnimation();

            binding.tvGroupName.setText(uiModel.name);
            binding.tvCount.setText(uiModel.countText);

            boolean expanded = expandedGroupIds.contains(uiModel.objectId);
            
            // 无动画静态重绑定 (用于滑动列表或完整刷新)
            binding.cardAccounts.setVisibility(expanded ? View.VISIBLE : View.GONE);
            binding.cardAccounts.setAlpha(expanded ? 1.0f : 0.0f);
            binding.layoutAccountsContainer.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
            binding.ivArrow.setRotation(expanded ? 180f : 0f);

            if (uiModel.isAmountHidden) {
                binding.tvGroupBalance.setText("****");
                binding.tvGroupDebt.setText("****");
            } else {
                binding.tvGroupBalance.setText(uiModel.positiveBalanceText);
                binding.tvGroupDebt.setText(uiModel.negativeBalanceText);
            }

            binding.tvDebtLabel.setVisibility(uiModel.isDebtVisible ? View.VISIBLE : View.GONE);
            binding.tvGroupDebt.setVisibility(uiModel.isDebtVisible ? View.VISIBLE : View.GONE);

            // 更新子列表内容
            subAdapter.submitList(uiModel.accounts);
        }

        void bindExpansion(boolean expanded) {
            expansionRetryCount = 0;
            animateSection(expanded);
        }

        private void animateSection(boolean expand) {
            stopExpansionAnimation();

            View cardView = binding.cardAccounts;
            View container = binding.layoutAccountsContainer;
            View arrow = binding.ivArrow;

            float targetRotation = expand ? 180f : 0f;
            arrow.animate()
                    .rotation(targetRotation)
                    .setDuration(EXPANSION_DURATION_MS)
                    .setInterpolator(new FastOutSlowInInterpolator())
                    .start();

            if (expand) {
                cardView.setVisibility(View.VISIBLE);
                
                // 计算展开后的高度
                int parentWidth = container.getWidth();
                if (parentWidth <= 0 && container.getParent() instanceof View) {
                    parentWidth = ((View) container.getParent()).getWidth();
                }
                if (parentWidth <= 0) {
                    parentWidth = binding.getRoot().getWidth();
                }

                container.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
                if (parentWidth > 0) {
                    container.measure(
                            View.MeasureSpec.makeMeasureSpec(parentWidth, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                } else {
                    container.measure(
                            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                }

                int targetHeight = container.getMeasuredHeight();
                if (targetHeight <= 0) {
                    if (expansionRetryCount++ == 0) {
                        pendingExpansionRetry = () -> {
                            pendingExpansionRetry = null;
                            if (expandedGroupIds.contains(boundGroupId)) {
                                animateSection(true);
                            }
                        };
                        container.post(pendingExpansionRetry);
                    } else {
                        container.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
                        cardView.setAlpha(1.0f);
                    }
                    return;
                }

                int startHeight = container.getHeight() > 0 ? container.getHeight() : 0;
                float startAlpha = cardView.getAlpha();

                expansionAnimator = ValueAnimator.ofFloat(0f, 1f);
                expansionAnimator.setDuration(EXPANSION_DURATION_MS);
                expansionAnimator.setInterpolator(new FastOutSlowInInterpolator());
                expansionAnimator.addUpdateListener(animation -> {
                    float fraction = animation.getAnimatedFraction();
                    int currentHeight = (int) (startHeight + (targetHeight - startHeight) * fraction);
                    container.getLayoutParams().height = currentHeight;
                    container.requestLayout();
                    cardView.setAlpha(startAlpha + (1.0f - startAlpha) * fraction);
                });
                expansionAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(android.animation.Animator animation) {
                        if (expansionAnimator == animation) {
                            expansionAnimator = null;
                            container.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
                            cardView.setAlpha(1.0f);
                        }
                    }
                });
                expansionAnimator.start();
            } else {
                int startHeight = container.getHeight();
                float startAlpha = cardView.getAlpha();

                if (startHeight <= 0 || cardView.getVisibility() != View.VISIBLE) {
                    cardView.setVisibility(View.GONE);
                    cardView.setAlpha(0.0f);
                    container.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
                    return;
                }

                expansionAnimator = ValueAnimator.ofFloat(0f, 1f);
                expansionAnimator.setDuration(EXPANSION_DURATION_MS);
                expansionAnimator.setInterpolator(new FastOutSlowInInterpolator());
                expansionAnimator.addUpdateListener(animation -> {
                    float fraction = animation.getAnimatedFraction();
                    int currentHeight = (int) (startHeight * (1.0f - fraction));
                    container.getLayoutParams().height = currentHeight;
                    container.requestLayout();
                    cardView.setAlpha(startAlpha * (1.0f - fraction));
                });
                expansionAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(android.animation.Animator animation) {
                        if (expansionAnimator == animation) {
                            expansionAnimator = null;
                            cardView.setVisibility(View.GONE);
                            container.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
                            cardView.setAlpha(1.0f);
                        }
                    }
                });
                expansionAnimator.start();
            }
        }

        private void stopExpansionAnimation() {
            if (pendingExpansionRetry != null) {
                binding.layoutAccountsContainer.removeCallbacks(pendingExpansionRetry);
                pendingExpansionRetry = null;
            }
            if (expansionAnimator != null) {
                expansionAnimator.cancel();
                expansionAnimator = null;
            }
            binding.ivArrow.animate().cancel();
        }
    }
}
