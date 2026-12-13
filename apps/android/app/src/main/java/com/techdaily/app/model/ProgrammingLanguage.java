package com.techdaily.app.model;

import androidx.annotation.NonNull;

/** A programming language the user can select for challenges. */
public final class ProgrammingLanguage {

    private final String id;
    private final String name;
    private final String slug;

    public ProgrammingLanguage(@NonNull String id, @NonNull String name, @NonNull String slug) {
        this.id = id;
        this.name = name;
        this.slug = slug;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public String getName() {
        return name;
    }

    @NonNull
    public String getSlug() {
        return slug;
    }
}
