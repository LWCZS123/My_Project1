package com.example.my_project1.ui.adapter.account;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.interpolator.view.animation.FastOutSlowInInterpolator;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.my_project1.R;
import com.example.my_project1.data.model.account.Account;
import com.example.my_project1.data.model.account.AccountGroup;
import com.example.my_project1.databinding.ItemAccountGroupBinding;
import com.example.my_project1.ui.viewmodel.accountvm.AccountGroupUiModel;
import com.example.my_project1.ui.viewmodel.accountvm.AccountUiModel;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.reactivex.annotations.NonNull;

/**
 * AccountGroupAdapter
 * -----------------------------------------------------
 * 展示账户组及其子账户的折叠式列表适配器。
 * 支持点击展开组、加载子账户、编辑组、子项点击。
 */
public class AccountGroupAdapter extends ListAdapter<AccountGroupUiModel, AccountGroupAdapter.GroupViewHolder> {

    private static final String TAG = "AccountGroupAdapter";
    private static final Object PAYLOAD_EXPANSION = new Object();
    private static final long EXPANSION_DURATION_MS = 250L;

    private OnGroupActionClickListener groupActionClickListener;
    
    // ── 临时存储状态，用于兼容旧的 Activity 调用 ──────────────────
    private List<AccountGroup> rawGroups = new ArrayList<>();
    private final Map<String, List<Account>> groupAccountsMap = new HashMap<>();
    private final Set<String> expandedGroupIds = new HashSet<>();
    private String currentExpandedGroupId = null;
    // ────────────────────────────────────────────────────────────

    // ---------------- 外部接口 ----------------
    public interface OnGroupActionClickListener {
        void onEditGroup(AccountGroup group);
        void onAccount(Account account);
        void onAccountDelete(Account account);
        void onAccountHide(Account account);
        void onAccountEdit(Account account);
        void onGroupExpand(String groupId); // 通知 Activity 加载账户
    }

    public String getCurrentExpandedGroupId() {
        return currentExpandedGroupId;
    }

    public AccountGroupAdapter() {
        super(new DiffUtil.ItemCallback<AccountGroupUiModel>() {
            @Override
            public boolean areItemsTheSame(@NonNull AccountGroupUiModel oldItem, @NonNull AccountGroupUiModel newItem) {
                return oldItem.id == newItem.id || (oldItem.objectId != null && oldItem.objectId.equals(newItem.objectId));
            }

            @Override
            public boolean areContentsTheSame(@NonNull AccountGroupUiModel oldItem, @NonNull AccountGroupUiModel newItem) {
                return oldItem.equals(newItem);
            }
        });
    }

    public void setOnGroupActionClickListener(OnGroupActionClickListener listener) {
        this.groupActionClickListener = listener;
    }

    public void setGroups(List<AccountGroup> groups) {
        this.rawGroups = groups != null ? new ArrayList<>(groups) : new ArrayList<>();
        rebuildUiModels();
    }

    /**
     * 【关键修复】更新指定账户组的账户列表
     */
    public void updateAccountsForExpandedGroup(String groupId, List<Account> accounts) {
        groupAccountsMap.put(groupId, accounts != null ? new ArrayList<>(accounts) : new ArrayList<>());
        rebuildUiModels();
    }

    private void rebuildUiModels() {
        List<AccountGroupUiModel> uiModels = new ArrayList<>();
        DecimalFormat df = new DecimalFormat("#,##0.00");

        for (AccountGroup group : rawGroups) {
            String groupId = group.getObjectId();
            List<Account> accounts = groupAccountsMap.get(groupId);
            
            List<AccountUiModel> subUiModels = new ArrayList<>();
            if (accounts != null) {
                for (Account acc : accounts) {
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
                            false,
                            true,
                            acc
                    ));
                }
            }

            uiModels.add(new AccountGroupUiModel(
                    group.getId(),
                    groupId,
                    group.getName(),
                    String.valueOf(group.getAccountCount()),
                    "", "", false, // Not used in this item layout but part of model
                    expandedGroupIds.contains(groupId),
                    subUiModels,
                    false,
                    group
            ));
        }
        submitList(uiModels);
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onAttachedToRecyclerView(recyclerView);
        recyclerView.setItemAnimator(null);
    }

    @NonNull
    @Override
    public GroupViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAccountGroupBinding binding = ItemAccountGroupBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new GroupViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull GroupViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    @Override
    public void onBindViewHolder(@NonNull GroupViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (payloads.contains(PAYLOAD_EXPANSION)) {
            holder.bindExpansion(expandedGroupIds.contains(getItem(position).objectId));
        } else {
            holder.bind(getItem(position));
        }
    }

    @Override
    public int getItemCount() {
        return getCurrentList().size();
    }

    // ---------------- ViewHolder ----------------
    class GroupViewHolder extends RecyclerView.ViewHolder {
        private final ItemAccountGroupBinding binding;
        private final AccountSubAdapter subAdapter;
        private ValueAnimator expansionAnimator;

        GroupViewHolder(ItemAccountGroupBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            this.subAdapter = new AccountSubAdapter();

            binding.rvSubAccounts.setLayoutManager(
                    new LinearLayoutManager(binding.getRoot().getContext()));
            binding.rvSubAccounts.setAdapter(subAdapter);
            binding.rvSubAccounts.setItemAnimator(null);

            subAdapter.setOnAccountClickListener(new AccountSubAdapter.OnAccountClickListener() {
                @Override
                public void onAccountClick(Account account) {
                    if (groupActionClickListener != null)
                        groupActionClickListener.onAccount(account);
                }

                @Override
                public void onAccountDelete(Account account) {
                    if (groupActionClickListener != null)
                        groupActionClickListener.onAccountDelete(account);
                }

                @Override
                public void onAccountHide(Account account) {
                    if (groupActionClickListener != null)
                        groupActionClickListener.onAccountHide(account);
                }

                @Override
                public void onAccountArchive(Account account) {

                }

                @Override
                public void onAccountEdit(Account account) {
                    if (groupActionClickListener != null)
                        groupActionClickListener.onAccountEdit(account);
                }
            });

            binding.layoutGroupActions.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos != RecyclerView.NO_POSITION && groupActionClickListener != null) {
                    groupActionClickListener.onEditGroup(getItem(pos).originalGroup);
                }
            });

            binding.layoutHeader.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;

                AccountGroupUiModel uiModel = getItem(pos);
                String groupId = uiModel.objectId;
                boolean currentlyExpanded = expandedGroupIds.contains(groupId);

                if (currentlyExpanded) {
                    expandedGroupIds.remove(groupId);
                    currentExpandedGroupId = null;
                } else {
                    expandedGroupIds.add(groupId);
                    currentExpandedGroupId = groupId;

                    if (groupActionClickListener != null)
                        groupActionClickListener.onGroupExpand(groupId);

                    List<Account> cachedAccounts = groupAccountsMap.get(groupId);
                    if (cachedAccounts != null) {
                        subAdapter.setAccounts(cachedAccounts);
                    } else {
                        subAdapter.setAccounts(new ArrayList<>());
                    }
                }
                notifyItemChanged(pos, PAYLOAD_EXPANSION);
            });
        }

        void bind(AccountGroupUiModel uiModel) {
            stopExpansionAnimation();
            binding.tvGroupName.setText(uiModel.name);
            binding.tvCount.setText(uiModel.countText);

            if (uiModel.originalGroup.getIconUrl() != null && !uiModel.originalGroup.getIconUrl().isEmpty()) {
                binding.ivGroup.setVisibility(View.VISIBLE);
                Glide.with(binding.ivGroup.getContext())
                        .load(uiModel.originalGroup.getIconUrl())
                        .placeholder(R.drawable.ic_cross)
                        .into(binding.ivGroup);
            } else {
                binding.ivGroup.setVisibility(View.GONE);
            }

            boolean isExpanded = uiModel.isExpanded;
            binding.layoutAccountsContainer.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
            binding.layoutAccountsContainer.setAlpha(isExpanded ? 1.0f : 0.0f);
            binding.layoutAccountsContainer.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
            binding.ivArrow.setRotation(isExpanded ? 90f : 0f);

            if (isExpanded) {
                subAdapter.submitList(uiModel.accounts);
            }
        }

        void bindExpansion(boolean expanded) {
            animateSection(expanded);
        }

        private void animateSection(boolean expand) {
            stopExpansionAnimation();

            View container = binding.layoutAccountsContainer;
            View arrow = binding.ivArrow;

            arrow.animate()
                    .rotation(expand ? 90f : 0f)
                    .setDuration(EXPANSION_DURATION_MS)
                    .setInterpolator(new FastOutSlowInInterpolator())
                    .start();

            if (expand) {
                container.setVisibility(View.VISIBLE);

                int parentWidth = binding.getRoot().getWidth();
                if (parentWidth <= 0 && binding.getRoot().getParent() instanceof View) {
                    parentWidth = ((View) binding.getRoot().getParent()).getWidth();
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
                    container.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
                    container.setAlpha(1.0f);
                    return;
                }

                int startHeight = container.getHeight() > 0 ? container.getHeight() : 0;
                float startAlpha = container.getAlpha();

                expansionAnimator = ValueAnimator.ofFloat(0f, 1f);
                expansionAnimator.setDuration(EXPANSION_DURATION_MS);
                expansionAnimator.setInterpolator(new FastOutSlowInInterpolator());
                expansionAnimator.addUpdateListener(animation -> {
                    float fraction = animation.getAnimatedFraction();
                    container.getLayoutParams().height = (int) (startHeight + (targetHeight - startHeight) * fraction);
                    container.requestLayout();
                    container.setAlpha(startAlpha + (1.0f - startAlpha) * fraction);
                });
                expansionAnimator.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (expansionAnimator == animation) {
                            expansionAnimator = null;
                            container.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
                            container.setAlpha(1.0f);
                        }
                    }
                });
                expansionAnimator.start();
            } else {
                int startHeight = container.getHeight();
                float startAlpha = container.getAlpha();

                if (startHeight <= 0 || container.getVisibility() != View.VISIBLE) {
                    container.setVisibility(View.GONE);
                    container.setAlpha(0.0f);
                    container.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
                    return;
                }

                expansionAnimator = ValueAnimator.ofFloat(0f, 1f);
                expansionAnimator.setDuration(EXPANSION_DURATION_MS);
                expansionAnimator.setInterpolator(new FastOutSlowInInterpolator());
                expansionAnimator.addUpdateListener(animation -> {
                    float fraction = animation.getAnimatedFraction();
                    container.getLayoutParams().height = (int) (startHeight * (1.0f - fraction));
                    container.requestLayout();
                    container.setAlpha(startAlpha * (1.0f - fraction));
                });
                expansionAnimator.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (expansionAnimator == animation) {
                            expansionAnimator = null;
                            container.setVisibility(View.GONE);
                            container.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
                            container.setAlpha(1.0f);
                        }
                    }
                });
                expansionAnimator.start();
            }
        }

        private void stopExpansionAnimation() {
            if (expansionAnimator != null) {
                expansionAnimator.cancel();
                expansionAnimator = null;
            }
            binding.ivArrow.animate().cancel();
        }
    }
}