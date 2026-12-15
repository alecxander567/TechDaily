package com.techdaily.app.ui.insights;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.techdaily.app.R;
import com.techdaily.app.databinding.ItemBookmarkBinding;
import com.techdaily.app.model.Bookmark;

import java.util.ArrayList;
import java.util.List;

/** Renders saved insight bookmarks with open and remove actions. */
public final class BookmarkAdapter
        extends RecyclerView.Adapter<BookmarkAdapter.BookmarkViewHolder> {

    public interface OnBookmarkActionListener {
        void onBookmarkOpen(@NonNull Bookmark bookmark);

        void onBookmarkRemove(@NonNull Bookmark bookmark);
    }

    private final List<Bookmark> items = new ArrayList<>();
    private final OnBookmarkActionListener listener;

    public BookmarkAdapter(@NonNull OnBookmarkActionListener listener) {
        this.listener = listener;
    }

    public void submitList(@Nullable List<Bookmark> bookmarks) {
        items.clear();
        if (bookmarks != null) {
            items.addAll(bookmarks);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BookmarkViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemBookmarkBinding binding = ItemBookmarkBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new BookmarkViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull BookmarkViewHolder holder, int position) {
        holder.bind(items.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class BookmarkViewHolder extends RecyclerView.ViewHolder {

        private final ItemBookmarkBinding binding;

        BookmarkViewHolder(@NonNull ItemBookmarkBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull Bookmark bookmark, @NonNull OnBookmarkActionListener listener) {
            binding.bookmarkTitle.setText(bookmark.getInsight().getTitle());
            binding.bookmarkMeta.setText(binding.getRoot().getContext().getString(
                    R.string.insight_meta,
                    bookmark.getInsight().getCategory().getName(),
                    binding.getRoot().getResources().getQuantityString(
                            R.plurals.minutes_read,
                            bookmark.getInsight().getEstimatedReadMinutes(),
                            bookmark.getInsight().getEstimatedReadMinutes())));
            binding.getRoot().setOnClickListener(clicked -> listener.onBookmarkOpen(bookmark));
            binding.removeBookmarkButton.setOnClickListener(
                    clicked -> listener.onBookmarkRemove(bookmark));
        }
    }
}
