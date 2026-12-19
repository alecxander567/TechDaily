package com.techdaily.app.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Result of running a solution in the isolated execution sandbox. */
public final class CodeExecution {

    private final String language;
    private final String stdout;
    private final String stderr;
    private final String compileOutput;
    @Nullable
    private final Integer exitCode;
    @Nullable
    private final String status;
    private final boolean timedOut;

    public CodeExecution(@NonNull String language, @NonNull String stdout, @NonNull String stderr,
                         @NonNull String compileOutput, @Nullable Integer exitCode,
                         @Nullable String status, boolean timedOut) {
        this.language = language;
        this.stdout = stdout;
        this.stderr = stderr;
        this.compileOutput = compileOutput;
        this.exitCode = exitCode;
        this.status = status;
        this.timedOut = timedOut;
    }

    @NonNull
    public String getLanguage() {
        return language;
    }

    @NonNull
    public String getStdout() {
        return stdout;
    }

    @NonNull
    public String getStderr() {
        return stderr;
    }

    @NonNull
    public String getCompileOutput() {
        return compileOutput;
    }

    @Nullable
    public Integer getExitCode() {
        return exitCode;
    }

    @Nullable
    public String getStatus() {
        return status;
    }

    public boolean isTimedOut() {
        return timedOut;
    }
}
