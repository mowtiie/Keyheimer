package com.mowtiie.keyheimer.ui.adapters;

import android.content.Context;
import android.text.format.DateFormat;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.mowtiie.keyheimer.R;
import com.mowtiie.keyheimer.data.Secret;
import com.mowtiie.keyheimer.databinding.ItemSecretBinding;

import java.util.ArrayList;
import java.util.List;


public class SecretAdapter extends RecyclerView.Adapter<SecretAdapter.SecretViewHolder> {

    public interface Listener {
        void onSecretClicked(Secret secret);

        void onVerifyNowClicked(Secret secret);
    }

    private final Listener listener;
    private final List<Secret> secrets = new ArrayList<>();
    private long lastSubmitMinute;

    public SecretAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submitList(List<Secret> newSecrets) {
        List<Secret> oldSecrets = new ArrayList<>(secrets);
        long currentMinute = System.currentTimeMillis() / DateUtils.MINUTE_IN_MILLIS;
        boolean sameMinute = currentMinute == lastSubmitMinute;
        lastSubmitMinute = currentMinute;
        DiffUtil.DiffResult diff = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return oldSecrets.size();
            }

            @Override
            public int getNewListSize() {
                return newSecrets.size();
            }

            @Override
            public boolean areItemsTheSame(int oldPosition, int newPosition) {
                return oldSecrets.get(oldPosition).getId().equals(newSecrets.get(newPosition).getId());
            }

            @Override
            public boolean areContentsTheSame(int oldPosition, int newPosition) {
                Secret a = oldSecrets.get(oldPosition);
                Secret b = newSecrets.get(newPosition);
                return sameMinute
                        && a.getUpdatedAt() == b.getUpdatedAt()
                        && a.getNextTriggerAt() == b.getNextTriggerAt()
                        && a.getSuccessCount() == b.getSuccessCount()
                        && a.getFailCount() == b.getFailCount()
                        && a.isActive() == b.isActive()
                        && a.isDue() == b.isDue()
                        && a.getName().equals(b.getName())
                        && a.getEffectiveInterval() == b.getEffectiveInterval()
                        && a.getIntervalUnit() == b.getIntervalUnit();
            }
        });
        secrets.clear();
        secrets.addAll(newSecrets);
        diff.dispatchUpdatesTo(this);
    }

    public Secret getSecretAt(int position) {
        return secrets.get(position);
    }

    @NonNull
    @Override
    public SecretViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSecretBinding binding = ItemSecretBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new SecretViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull SecretViewHolder holder, int position) {
        holder.bind(secrets.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return secrets.size();
    }

    static class SecretViewHolder extends RecyclerView.ViewHolder {

        private final ItemSecretBinding binding;

        SecretViewHolder(@NonNull ItemSecretBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Secret secret, Listener listener) {
            binding.textSecretName.setText(secret.getName());
            binding.textSecretSubtitle.setText(buildSubtitle(secret));
            binding.textSecretDue.setVisibility(secret.isDue() ? View.VISIBLE : View.GONE);
            bindStats(secret);
            itemView.setOnClickListener(v -> listener.onSecretClicked(secret));
            binding.buttonVerifyNow.setOnClickListener(v -> listener.onVerifyNowClicked(secret));
        }

        private String buildSubtitle(Secret secret) {
            Context context = itemView.getContext();
            if (!secret.isActive()) {
                return context.getString(R.string.field_secret_paused);
            }
            String interval = context.getResources().getQuantityString(
                    intervalPluralsRes(secret.getIntervalUnit()), secret.getEffectiveInterval(), secret.getEffectiveInterval());
            CharSequence relative = DateUtils.getRelativeTimeSpanString(
                    secret.getNextTriggerAt(), System.currentTimeMillis(),
                    DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE);
            String time = DateFormat.getTimeFormat(itemView.getContext()).format(secret.getNextTriggerAt());
            return context.getString(R.string.field_secret_schedule, interval, relative, time);
        }

        private void bindStats(Secret secret) {
            int totalAttempts = secret.getSuccessCount() + secret.getFailCount();
            if (totalAttempts == 0) {
                binding.textSecretStats.setVisibility(View.GONE);
                return;
            }
            binding.textSecretStats.setVisibility(View.VISIBLE);
            binding.textSecretStats.setText(itemView.getResources().getQuantityString(
                    R.plurals.field_secret_stats, totalAttempts, secret.getSuccessCount(), totalAttempts));
        }

        private static int intervalPluralsRes(Secret.IntervalUnit unit) {
            switch (unit) {
                case WEEK:
                    return R.plurals.field_interval_weeks;
                case MONTH:
                    return R.plurals.field_interval_months;
                case DAY:
                default:
                    return R.plurals.field_interval_days;
            }
        }
    }
}