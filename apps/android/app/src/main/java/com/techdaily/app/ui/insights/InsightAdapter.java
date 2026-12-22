package com.techdaily.app.ui.insights;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.techdaily.app.R;
import com.techdaily.app.databinding.ItemInsightBinding;
import com.techdaily.app.model.Insight;

import java.util.ArrayList;
import java.util.List;

/** Renders insight summaries in the browser list. */
public final class InsightAdapter
        extends RecyclerView.Adapter<InsightAdapter.InsightViewHolder> {

    public interface OnInsightClickListener {
        void onInsightClick(@NonNull Insight insight);
    }

    private final List<Insight> items = new ArrayList<>();
    private final OnInsightClickListener listener;

    public InsightAdapter(@NonNull OnInsightClickListener listener) {
        this.listener = listener;
    }

    public void submitList(@Nullable List<Insight> insights) {
        items.clear();
        if (insights != null) {
            items.addAll(insights);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public InsightViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemInsightBinding binding = ItemInsightBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new InsightViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull InsightViewHolder holder, int position) {
        holder.bind(items.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class InsightViewHolder extends RecyclerView.ViewHolder {

        private final ItemInsightBinding binding;

        InsightViewHolder(@NonNull ItemInsightBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull Insight insight, @NonNull OnInsightClickListener listener) {
            binding.insightTitle.setText(insight.getTitle());
            binding.insightMeta.setText(binding.getRoot().getContext().getString(
                    R.string.insight_meta,
                    insight.getCategory().getName(),
                    binding.getRoot().getResources().getQuantityString(
                            R.plurals.minutes_read,
                            insight.getEstimatedReadMinutes(),
                            insight.getEstimatedReadMinutes())));
            binding.insightIntroduction.setText(insight.getIntroduction());
            binding.insightDone.setVisibility(
                    insight.isQuizCompleted() ? View.VISIBLE : View.GONE);
            binding.getRoot().setOnClickListener(clicked -> listener.onInsightClick(insight));
        }
    }
}
