package com.techdaily.app.ui.challenges;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.color.MaterialColors;
import com.techdaily.app.R;
import com.techdaily.app.databinding.ItemAttemptBinding;
import com.techdaily.app.model.ChallengeAttempt;

import java.util.ArrayList;
import java.util.List;

/** Renders the user's saved challenge attempts with a completion status. */
public final class AttemptAdapter extends RecyclerView.Adapter<AttemptAdapter.AttemptViewHolder> {

    public interface OnAttemptClickListener {
        void onAttemptClick(@NonNull ChallengeAttempt attempt);

        /** Opens the challenge again so an incorrect solution can be improved. */
        void onAttemptRetry(@NonNull ChallengeAttempt attempt);
    }

    private final List<ChallengeAttempt> items = new ArrayList<>();
    private final OnAttemptClickListener listener;

    public AttemptAdapter(@NonNull OnAttemptClickListener listener) {
        this.listener = listener;
    }

    public void submitList(@Nullable List<ChallengeAttempt> attempts) {
        items.clear();
        if (attempts != null) {
            items.addAll(attempts);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AttemptViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemAttemptBinding binding = ItemAttemptBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new AttemptViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull AttemptViewHolder holder, int position) {
        holder.bind(items.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class AttemptViewHolder extends RecyclerView.ViewHolder {

        private final ItemAttemptBinding binding;

        AttemptViewHolder(@NonNull ItemAttemptBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull ChallengeAttempt attempt, @NonNull OnAttemptClickListener listener) {
            Context context = binding.getRoot().getContext();
            boolean reviewed = attempt.hasReview();
            boolean correct = attempt.isCorrect();

            int statusColor;
            int statusLabel;
            if (reviewed) {
                statusColor = ContextCompat.getColor(
                        context, correct ? R.color.td_success : R.color.td_red);
                statusLabel = correct
                        ? R.string.solution_correct_title
                        : R.string.solution_incorrect_title;
            } else {
                statusColor = MaterialColors.getColor(
                        binding.getRoot(), com.google.android.material.R.attr.colorOnSurfaceVariant);
                statusLabel = attempt.isCompleted()
                        ? R.string.completed_label
                        : R.string.in_progress_label;
            }

            binding.attemptTitle.setText(attempt.getChallengeTitle());
            binding.attemptMeta.setText(context.getString(
                    R.string.attempt_meta,
                    attempt.getLanguage().getName(),
                    context.getString(attempt.isCompleted()
                            ? R.string.completed_label : R.string.in_progress_label)));
            binding.attemptSolution.setText(attempt.getSolutionText());
            binding.attemptStatus.setText(statusLabel);
            binding.attemptStatus.setTextColor(statusColor);

            // Retry is only offered for a reviewed, incorrect solution.
            boolean canRetry = reviewed && !correct;
            binding.retryButton.setVisibility(canRetry ? View.VISIBLE : View.GONE);
            binding.retryButton.setOnClickListener(clicked -> listener.onAttemptRetry(attempt));

            // Green only for a reviewed correct solution; red for a wrong one.
            binding.getRoot().setStrokeColor(statusColor);
            binding.getRoot().setStrokeWidth(Math.round(
                    2 * context.getResources().getDisplayMetrics().density));
            binding.getRoot().setOnClickListener(clicked -> listener.onAttemptClick(attempt));
        }
    }
}
