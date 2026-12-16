package com.techdaily.app.ui.quizzes;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.techdaily.app.R;
import com.techdaily.app.databinding.ItemQuizResultBinding;
import com.techdaily.app.model.QuizQuestionResult;

import java.util.ArrayList;
import java.util.List;

/** Shows the graded answer, the correct answer, and the explanation. */
public final class QuizResultAdapter
        extends RecyclerView.Adapter<QuizResultAdapter.ResultViewHolder> {

    private final List<QuizQuestionResult> items = new ArrayList<>();

    public void submitList(@Nullable List<QuizQuestionResult> results) {
        items.clear();
        if (results != null) {
            items.addAll(results);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ResultViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemQuizResultBinding binding = ItemQuizResultBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ResultViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ResultViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class ResultViewHolder extends RecyclerView.ViewHolder {

        private final ItemQuizResultBinding binding;

        ResultViewHolder(@NonNull ItemQuizResultBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull QuizQuestionResult result) {
            Context context = binding.getRoot().getContext();
            binding.resultQuestion.setText(result.getQuestionText());
            binding.resultStatus.setText(result.isCorrect()
                    ? R.string.quiz_answer_correct
                    : R.string.quiz_answer_incorrect);

            binding.yourAnswer.setText(context.getString(
                    R.string.quiz_your_answer, result.getSelectedOptionText()));
            binding.correctAnswer.setText(context.getString(
                    R.string.quiz_correct_answer, result.getCorrectOptionText()));
            binding.resultExplanation.setText(result.getExplanation());
        }
    }
}
