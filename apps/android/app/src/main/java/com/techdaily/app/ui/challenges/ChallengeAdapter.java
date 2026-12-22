package com.techdaily.app.ui.challenges;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.techdaily.app.R;
import com.techdaily.app.databinding.ItemChallengeBinding;
import com.techdaily.app.model.Challenge;

import java.util.ArrayList;
import java.util.List;

/** Renders challenge summaries in the browser list. */
public final class ChallengeAdapter
        extends RecyclerView.Adapter<ChallengeAdapter.ChallengeViewHolder> {

    public interface OnChallengeClickListener {
        void onChallengeClick(@NonNull Challenge challenge);
    }

    private final List<Challenge> items = new ArrayList<>();
    private final OnChallengeClickListener listener;

    public ChallengeAdapter(@NonNull OnChallengeClickListener listener) {
        this.listener = listener;
    }

    public void submitList(@Nullable List<Challenge> challenges) {
        items.clear();
        if (challenges != null) {
            items.addAll(challenges);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ChallengeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemChallengeBinding binding = ItemChallengeBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ChallengeViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ChallengeViewHolder holder, int position) {
        holder.bind(items.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class ChallengeViewHolder extends RecyclerView.ViewHolder {

        private final ItemChallengeBinding binding;

        ChallengeViewHolder(@NonNull ItemChallengeBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull Challenge challenge, @NonNull OnChallengeClickListener listener) {
            binding.challengeTitle.setText(challenge.getTitle());
            binding.challengeMeta.setText(binding.getRoot().getContext().getString(
                    R.string.challenge_meta,
                    challenge.getDifficulty(),
                    challenge.getCategory(),
                    binding.getRoot().getResources().getQuantityString(
                            R.plurals.hints_count, challenge.getHintsCount(),
                            challenge.getHintsCount())));
            binding.challengeDescription.setText(challenge.getDescription());
            binding.challengeDone.setVisibility(
                    challenge.isCompleted() ? View.VISIBLE : View.GONE);
            binding.getRoot().setOnClickListener(clicked -> listener.onChallengeClick(challenge));
        }
    }
}
