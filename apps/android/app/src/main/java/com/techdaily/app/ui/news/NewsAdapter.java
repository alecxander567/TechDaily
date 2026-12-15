package com.techdaily.app.ui.news;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.color.MaterialColors;
import com.techdaily.app.R;
import com.techdaily.app.databinding.ItemNewsBinding;
import com.techdaily.app.model.NewsItem;

import java.util.ArrayList;
import java.util.List;

/** Renders the daily Hacker News stories. */
public final class NewsAdapter extends RecyclerView.Adapter<NewsAdapter.NewsViewHolder> {

    public interface OnNewsClickListener {
        void onNewsClick(@NonNull NewsItem item);
    }

    private final List<NewsItem> items = new ArrayList<>();
    private final OnNewsClickListener listener;

    public NewsAdapter(@NonNull OnNewsClickListener listener) {
        this.listener = listener;
    }

    public void submitList(@Nullable List<NewsItem> news) {
        items.clear();
        if (news != null) {
            items.addAll(news);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public NewsViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemNewsBinding binding = ItemNewsBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new NewsViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull NewsViewHolder holder, int position) {
        holder.bind(items.get(position), listener);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class NewsViewHolder extends RecyclerView.ViewHolder {

        private final ItemNewsBinding binding;

        NewsViewHolder(@NonNull ItemNewsBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull NewsItem item, @NonNull OnNewsClickListener listener) {
            binding.newsTitle.setText(item.getTitle());
            binding.newsMeta.setText(binding.getRoot().getContext().getString(
                    R.string.news_meta,
                    item.getAuthor(),
                    binding.getRoot().getResources().getQuantityString(
                            R.plurals.points, item.getScore(), item.getScore()),
                    binding.getRoot().getResources().getQuantityString(
                            R.plurals.comments, item.getCommentsCount(),
                            item.getCommentsCount())));
            String link = item.getUrl() != null ? item.getUrl() : item.getDiscussionUrl();
            binding.newsUrl.setText(link != null ? link : "");

            if (item.getImageUrl() != null && !item.getImageUrl().isEmpty()) {
                binding.newsImage.setImageTintList(null);
                Glide.with(binding.newsImage)
                        .load(item.getImageUrl())
                        .centerCrop()
                        .into(binding.newsImage);
            } else {
                Glide.with(binding.newsImage).clear(binding.newsImage);
                int color = MaterialColors.getColor(
                        binding.newsImage, androidx.appcompat.R.attr.colorPrimary);
                binding.newsImage.setImageTintList(ColorStateList.valueOf(color));
                binding.newsImage.setImageResource(R.drawable.ic_news);
            }

            binding.getRoot().setOnClickListener(clicked -> listener.onNewsClick(item));
        }
    }
}
