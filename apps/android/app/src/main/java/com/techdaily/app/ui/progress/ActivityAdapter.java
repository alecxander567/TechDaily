package com.techdaily.app.ui.progress;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.techdaily.app.R;
import com.techdaily.app.databinding.ItemActivityBinding;
import com.techdaily.app.model.ActivityEntry;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;

/** Renders completed challenge and quiz activities. */
public final class ActivityAdapter extends RecyclerView.Adapter<ActivityAdapter.ActivityViewHolder> {

    private final List<ActivityEntry> items = new ArrayList<>();

    public void submitList(@Nullable List<ActivityEntry> activities) {
        items.clear();
        if (activities != null) {
            items.addAll(activities);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ActivityViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemActivityBinding binding = ItemActivityBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ActivityViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ActivityViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class ActivityViewHolder extends RecyclerView.ViewHolder {

        private final ItemActivityBinding binding;

        ActivityViewHolder(@NonNull ItemActivityBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull ActivityEntry entry) {
            Context context = binding.getRoot().getContext();
            binding.activityTitle.setText(entry.getTitle() != null
                    ? entry.getTitle() : context.getString(R.string.activity_unknown_title));
            binding.activityDetail.setText(entry.getDetail());
            binding.activityDetail.setVisibility(
                    entry.getDetail() != null ? View.VISIBLE : View.GONE);

            String type = context.getString(entry.isChallenge()
                    ? R.string.activity_challenge_label : R.string.activity_quiz_label);
            binding.activityMeta.setText(context.getString(
                    R.string.activity_meta, formatDate(context, entry.getActivityDate()), type));
        }
    }

    @NonNull
    private static String formatDate(@NonNull Context context, @Nullable String isoDate) {
        if (isoDate == null) {
            return "";
        }
        try {
            return LocalDate.parse(isoDate).format(
                    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
                            .withLocale(context.getResources().getConfiguration().getLocales().get(0)));
        } catch (DateTimeParseException error) {
            return isoDate;
        }
    }
}
