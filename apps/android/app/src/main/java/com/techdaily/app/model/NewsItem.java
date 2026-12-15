package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** A Hacker News story in the daily tech news snapshot. */
public final class NewsItem {

    private final String id;
    private final int hnId;
    private final int rank;
    private final String title;
    @Nullable
    private final String url;
    @Nullable
    private final String imageUrl;
    private final String author;
    private final int score;
    private final int commentsCount;
    @Nullable
    private final String storyTime;
    @Nullable
    private final String discussionUrl;

    public NewsItem(@NonNull String id, int hnId, int rank, @NonNull String title,
                    @Nullable String url, @Nullable String imageUrl, @NonNull String author,
                    int score, int commentsCount, @Nullable String storyTime,
                    @Nullable String discussionUrl) {
        this.id = id;
        this.hnId = hnId;
        this.rank = rank;
        this.title = title;
        this.url = url;
        this.imageUrl = imageUrl;
        this.author = author;
        this.score = score;
        this.commentsCount = commentsCount;
        this.storyTime = storyTime;
        this.discussionUrl = discussionUrl;
    }

    @NonNull
    public String getId() {
        return id;
    }

    public int getHnId() {
        return hnId;
    }

    public int getRank() {
        return rank;
    }

    @NonNull
    public String getTitle() {
        return title;
    }

    @Nullable
    public String getUrl() {
        return url;
    }

    @Nullable
    public String getImageUrl() {
        return imageUrl;
    }

    @NonNull
    public String getAuthor() {
        return author;
    }

    public int getScore() {
        return score;
    }

    public int getCommentsCount() {
        return commentsCount;
    }

    @Nullable
    public String getStoryTime() {
        return storyTime;
    }

    @Nullable
    public String getDiscussionUrl() {
        return discussionUrl;
    }

    /** The article link when the story has one, otherwise the HN discussion. */
    @Nullable
    public String getBestLink() {
        if (url != null && !url.isEmpty()) {
            return url;
        }
        return discussionUrl;
    }
}
