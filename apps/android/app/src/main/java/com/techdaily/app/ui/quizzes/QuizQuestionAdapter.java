package com.techdaily.app.ui.quizzes;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.radiobutton.MaterialRadioButton;
import com.techdaily.app.databinding.ItemQuizQuestionBinding;
import com.techdaily.app.model.QuizOption;
import com.techdaily.app.model.QuizQuestion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Renders quiz questions with a single-choice option group per question. */
public final class QuizQuestionAdapter
        extends RecyclerView.Adapter<QuizQuestionAdapter.QuestionViewHolder> {

    public interface OnOptionSelectedListener {
        void onOptionSelected(@NonNull String questionId, @NonNull String optionId);
    }

    private final List<QuizQuestion> items = new ArrayList<>();
    private final Map<String, String> selections = new HashMap<>();
    private final OnOptionSelectedListener listener;

    public QuizQuestionAdapter(@NonNull OnOptionSelectedListener listener) {
        this.listener = listener;
    }

    public void submitList(@Nullable List<QuizQuestion> questions,
                           @NonNull Map<String, String> selectedOptions) {
        items.clear();
        if (questions != null) {
            items.addAll(questions);
        }
        selections.clear();
        selections.putAll(selectedOptions);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public QuestionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemQuizQuestionBinding binding = ItemQuizQuestionBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new QuestionViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull QuestionViewHolder holder, int position) {
        holder.bind(items.get(position), selections, listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class QuestionViewHolder extends RecyclerView.ViewHolder {

        private final ItemQuizQuestionBinding binding;

        QuestionViewHolder(@NonNull ItemQuizQuestionBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull QuizQuestion question, @NonNull Map<String, String> selections,
                  @NonNull OnOptionSelectedListener listener) {
            binding.questionText.setText(question.getQuestionText());

            MaterialRadioButton[] buttons = {
                    binding.option1, binding.option2, binding.option3, binding.option4
            };
            List<QuizOption> options = question.getOptions();
            String selected = selections.get(question.getId());

            for (int index = 0; index < buttons.length; index += 1) {
                MaterialRadioButton button = buttons[index];
                // Detach first so programmatic state changes do not fire the callback.
                button.setOnCheckedChangeListener(null);

                QuizOption option = index < options.size() ? options.get(index) : null;
                if (option == null) {
                    button.setVisibility(View.GONE);
                    continue;
                }

                button.setVisibility(View.VISIBLE);
                button.setText(option.getOptionText());
                button.setChecked(option.getId().equals(selected));
                button.setOnCheckedChangeListener((view, checked) -> {
                    if (checked) {
                        listener.onOptionSelected(question.getId(), option.getId());
                    }
                });
            }
        }
    }
}
