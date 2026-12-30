package com.mowtiie.keyheimer.ui.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;
import com.mowtiie.keyheimer.R;
import com.mowtiie.keyheimer.data.Check;
import com.mowtiie.keyheimer.databinding.ItemCheckBinding;

import java.util.List;

public class CheckAdapter extends RecyclerView.Adapter<CheckAdapter.CheckViewHolder> {

    private final List<Check> checks;

    public CheckAdapter(List<Check> newestFirst) {
        this.checks = newestFirst;
    }

    @NonNull
    @Override
    public CheckViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new CheckViewHolder(ItemCheckBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull CheckViewHolder holder, int position) {
        holder.bind(checks.get(position));
    }

    @Override
    public int getItemCount() {
        return checks.size();
    }

    static class CheckViewHolder extends RecyclerView.ViewHolder {

        private final ItemCheckBinding binding;

        CheckViewHolder(ItemCheckBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Check check) {
            Context context = itemView.getContext();
            binding.imageResult.setImageResource(
                    check.isPassed() ? R.drawable.ic_check_circle : R.drawable.ic_error);
            binding.imageResult.setImageTintList(ColorStateList.valueOf(MaterialColors.getColor(itemView,
                    check.isPassed() ? androidx.appcompat.R.attr.colorPrimary
                            : androidx.appcompat.R.attr.colorError)));
            binding.textResult.setText(check.isPassed() ? R.string.check_passed : R.string.check_missed);
            binding.textCheckedAt.setText(DateUtils.formatDateTime(context, check.getCheckedAt(),
                    DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_TIME
                            | DateUtils.FORMAT_SHOW_WEEKDAY | DateUtils.FORMAT_ABBREV_ALL));
        }
    }
}
