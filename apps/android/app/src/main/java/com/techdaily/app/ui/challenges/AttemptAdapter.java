package com.techdaily.app.ui.challenges;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.techdaily.app.R;
import com.techdaily.app.databinding.ItemAttemptBinding;
import com.techdaily.app.model.ChallengeAttempt;

import java.util.ArrayList;
import java.util.List;

/** Renders the user's saved challenge attempts. */
public final class AttemptAdapter extends RecyclerView.Adapter<AttemptAdapter.AttemptViewHolder> {

    private final List<ChallengeAttempt> items = new ArrayList<>();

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
        holder.bind(items.get(position));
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

        void bind(@NonNull ChallengeAttempt attempt) {
            binding.attemptTitle.setText(attempt.getChallengeTitle());
            binding.attemptMeta.setText(binding.getRoot().getContext().getString(
                    R.string.attempt_meta,
                    attempt.getLanguage().getName(),
                    attempt.isCompleted()
                            ? binding.getRoot().getContext().getString(R.string.completed_label)
                            : binding.getRoot().getContext().getString(R.string.in_progress_label)));
            binding.attemptSolution.setText(attempt.getSolutionText());
        }
    }
}
