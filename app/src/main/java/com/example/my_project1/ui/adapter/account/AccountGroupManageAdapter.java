package com.example.my_project1.ui.adapter.account;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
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
import com.example.my_project1.databinding.ItemAccountGroupManageBinding;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class AccountGroupManageAdapter extends ListAdapter<AccountGroup, AccountGroupManageAdapter.ViewHolder> {

    private static final Object PAYLOAD_EXPANSION = new Object();
    private static final long EXPANSION_DURATION_MS = 250L;

    private final Map<String, List<Account>> groupAccounts = new HashMap<>();
    private final Set<String> expandedGroupIds = new HashSet<>();
    private OnItemClickListener listener;

    public AccountGroupManageAdapter() {
        super(new DiffUtil.ItemCallback<AccountGroup>() {
            @Override
            public boolean areItemsTheSame(@NonNull AccountGroup oldItem, @NonNull AccountGroup newItem) {
                return oldItem.getId() == newItem.getId() || 
                       (oldItem.getObjectId() != null && oldItem.getObjectId().equals(newItem.getObjectId()));
            }

            @Override
            public boolean areContentsTheSame(@NonNull AccountGroup oldItem, @NonNull AccountGroup newItem) {
                return oldItem.getName().equals(newItem.getName()) && 
                       oldItem.getAccountCount() == newItem.getAccountCount();
            }
        });
    }

    public interface OnItemClickListener {
        void onEdit(AccountGroup group);
        void onDelete(AccountGroup group);
        void onAddAccount(AccountGroup group);
        void onAccountClick(Account account);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public void setGroups(List<AccountGroup> groups) {
        submitList(groups);
    }

    public void setGroupAccounts(String groupId, List<Account> accounts) {
        groupAccounts.put(groupId, accounts);
        // Find position and refresh
        for (int i = 0; i < getItemCount(); i++) {
            if (getItem(i).getObjectId().equals(groupId)) {
                notifyItemChanged(i);
                break;
            }
        }
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onAttachedToRecyclerView(recyclerView);
        recyclerView.setItemAnimator(null);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemAccountGroupManageBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (payloads.contains(PAYLOAD_EXPANSION)) {
            AccountGroup group = getItem(position);
            holder.bindExpansion(expandedGroupIds.contains(group.getObjectId()), group);
        } else {
            holder.bind(getItem(position));
        }
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemAccountGroupManageBinding binding;
        private final AccountSubAdapter subAdapter;
        private ValueAnimator expansionAnimator;

        ViewHolder(ItemAccountGroupManageBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            this.subAdapter = new AccountSubAdapter();
            subAdapter.setSwipeEnabled(false);
            binding.rvSubAccounts.setLayoutManager(new LinearLayoutManager(binding.getRoot().getContext()));
            binding.rvSubAccounts.setAdapter(subAdapter);
            binding.rvSubAccounts.setItemAnimator(null);
            
            subAdapter.setOnAccountClickListener(new AccountSubAdapter.OnAccountClickListener() {
                @Override public void onAccountClick(Account account) {
                    if (listener != null) listener.onAccountClick(account);
                }
                @Override public void onAccountDelete(Account account) {}
                @Override public void onAccountHide(Account account) {}
                @Override public void onAccountArchive(Account account) {}
                @Override public void onAccountEdit(Account account) {}
            });
        }

        void bind(AccountGroup group) {
            stopExpansionAnimation();
            String groupId = group.getObjectId();
            boolean isDefault = isDefaultGroup(group.getName());
            String displayName = group.getName() + (isDefault ? " (默认)" : " (自定义)");
            binding.tvGroupName.setText(displayName);
            
            boolean isExpanded = expandedGroupIds.contains(groupId);
            binding.cardAccounts.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
            binding.cardAccounts.setAlpha(isExpanded ? 1.0f : 0.0f);
            binding.cardAccounts.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
            binding.ivExpand.setRotation(isExpanded ? 180f : 0f);

            if (isExpanded) {
                List<Account> accounts = groupAccounts.get(groupId);
                if (accounts == null || accounts.isEmpty()) {
                    binding.tvEmptyHint.setVisibility(View.VISIBLE);
                    binding.rvSubAccounts.setVisibility(View.GONE);
                } else {
                    binding.tvEmptyHint.setVisibility(View.GONE);
                    binding.rvSubAccounts.setVisibility(View.VISIBLE);
                    subAdapter.setAccounts(accounts);
                }
            }

            binding.layoutHeader.setOnClickListener(v -> {
                int pos = getBindingAdapterPosition();
                if (pos == RecyclerView.NO_POSITION) return;

                if (expandedGroupIds.contains(groupId)) {
                    expandedGroupIds.remove(groupId);
                } else {
                    expandedGroupIds.add(groupId);
                }
                notifyItemChanged(pos, PAYLOAD_EXPANSION);
            });

            binding.btnMore.setOnClickListener(v -> showMoreMenu(v, group, isDefault));
            
            // 🔑 默认账户组不允许直接添加账户
            binding.btnAddAccount.setVisibility(isDefault ? View.GONE : View.VISIBLE);
            binding.btnAddAccount.setOnClickListener(v -> {
                if (listener != null) listener.onAddAccount(group);
            });
        }

        void bindExpansion(boolean isExpanded, AccountGroup group) {
            String groupId = group.getObjectId();
            if (isExpanded) {
                List<Account> accounts = groupAccounts.get(groupId);
                if (accounts == null || accounts.isEmpty()) {
                    binding.tvEmptyHint.setVisibility(View.VISIBLE);
                    binding.rvSubAccounts.setVisibility(View.GONE);
                } else {
                    binding.tvEmptyHint.setVisibility(View.GONE);
                    binding.rvSubAccounts.setVisibility(View.VISIBLE);
                    subAdapter.setAccounts(accounts);
                }
            }
            animateSection(isExpanded);
        }

        private void animateSection(boolean expand) {
            stopExpansionAnimation();

            View cardView = binding.cardAccounts;
            View arrow = binding.ivExpand;

            arrow.animate()
                    .rotation(expand ? 180f : 0f)
                    .setDuration(EXPANSION_DURATION_MS)
                    .setInterpolator(new FastOutSlowInInterpolator())
                    .start();

            if (expand) {
                cardView.setVisibility(View.VISIBLE);

                int parentWidth = binding.getRoot().getWidth();
                if (parentWidth <= 0 && binding.getRoot().getParent() instanceof View) {
                    parentWidth = ((View) binding.getRoot().getParent()).getWidth();
                }

                cardView.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
                if (parentWidth > 0) {
                    cardView.measure(
                            View.MeasureSpec.makeMeasureSpec(parentWidth, View.MeasureSpec.AT_MOST),
                            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                } else {
                    cardView.measure(
                            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
                }

                int targetHeight = cardView.getMeasuredHeight();
                if (targetHeight <= 0) {
                    cardView.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
                    cardView.setAlpha(1.0f);
                    return;
                }

                int startHeight = cardView.getHeight() > 0 ? cardView.getHeight() : 0;
                float startAlpha = cardView.getAlpha();

                expansionAnimator = ValueAnimator.ofFloat(0f, 1f);
                expansionAnimator.setDuration(EXPANSION_DURATION_MS);
                expansionAnimator.setInterpolator(new FastOutSlowInInterpolator());
                expansionAnimator.addUpdateListener(animation -> {
                    float fraction = animation.getAnimatedFraction();
                    cardView.getLayoutParams().height = (int) (startHeight + (targetHeight - startHeight) * fraction);
                    cardView.requestLayout();
                    cardView.setAlpha(startAlpha + (1.0f - startAlpha) * fraction);
                });
                expansionAnimator.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (expansionAnimator == animation) {
                            expansionAnimator = null;
                            cardView.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
                            cardView.setAlpha(1.0f);
                        }
                    }
                });
                expansionAnimator.start();
            } else {
                int startHeight = cardView.getHeight();
                float startAlpha = cardView.getAlpha();

                if (startHeight <= 0 || cardView.getVisibility() != View.VISIBLE) {
                    cardView.setVisibility(View.GONE);
                    cardView.setAlpha(0.0f);
                    cardView.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
                    return;
                }

                expansionAnimator = ValueAnimator.ofFloat(0f, 1f);
                expansionAnimator.setDuration(EXPANSION_DURATION_MS);
                expansionAnimator.setInterpolator(new FastOutSlowInInterpolator());
                expansionAnimator.addUpdateListener(animation -> {
                    float fraction = animation.getAnimatedFraction();
                    cardView.getLayoutParams().height = (int) (startHeight * (1.0f - fraction));
                    cardView.requestLayout();
                    cardView.setAlpha(startAlpha * (1.0f - fraction));
                });
                expansionAnimator.addListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        if (expansionAnimator == animation) {
                            expansionAnimator = null;
                            cardView.setVisibility(View.GONE);
                            cardView.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
                            cardView.setAlpha(1.0f);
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
            binding.ivExpand.animate().cancel();
        }

        private boolean isDefaultGroup(String name) {
            return "资金账户".equals(name) || "信用账户".equals(name) || "充值账户".equals(name);
        }

        private void showMoreMenu(View v, AccountGroup group, boolean isDefault) {
            if (listener != null) {
                listener.onEdit(group); // We change 'onEdit' to show the actions bottom sheet
            }
        }
    }
}
