package com.techdaily.app.ui.quizzes;

import android.content.Context;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.techdaily.app.R;
import com.techdaily.app.databinding.ItemQuizResultBinding;
import com.techdaily.app.databinding.ItemQuizResultOptionBinding;
import com.techdaily.app.model.QuizOption;
import com.techdaily.app.model.QuizQuestionResult;

import java.util.ArrayList;
import java.util.List;

/** Shows every choice, marks the user's answer, and colors the card by outcome. */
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
            int color = ContextCompat.getColor(context,
                    result.isCorrect() ? R.color.td_success : R.color.td_red);

            binding.resultCard.setStrokeColor(color);
            binding.resultQuestion.setText(result.getQuestionText());
            binding.resultStatus.setText(result.isCorrect()
                    ? R.string.quiz_answer_correct
                    : R.string.quiz_answer_incorrect);
            binding.resultStatus.setTextColor(color);

            binding.optionList.removeAllViews();
            for (QuizOption option : result.getOptions()) {
                ItemQuizResultOptionBinding optionBinding =
                        ItemQuizResultOptionBinding.inflate(
                                LayoutInflater.from(context), binding.optionList, false);
                boolean selected = option.getId().equals(result.getSelectedOptionId());
                // When the answer was wrong, point at the option that was expected.
                boolean showCorrect =
                        !result.isCorrect() && option.getId().equals(result.getCorrectOptionId());

                if (selected) {
                    optionBinding.optionText.setText(context.getString(
                            R.string.quiz_option_selected, option.getOptionText()));
                    optionBinding.optionText.setTypeface(Typeface.DEFAULT_BOLD);
                    optionBinding.optionText.setTextColor(color);
                } else if (showCorrect) {
                    optionBinding.optionText.setText(context.getString(
                            R.string.quiz_option_correct_answer, option.getOptionText()));
                    optionBinding.optionText.setTypeface(Typeface.DEFAULT_BOLD);
                    optionBinding.optionText.setTextColor(
                            ContextCompat.getColor(context, R.color.td_success));
                } else {
                    optionBinding.optionText.setText(option.getOptionText());
                }
                binding.optionList.addView(optionBinding.getRoot());
            }
        }
    }
}
