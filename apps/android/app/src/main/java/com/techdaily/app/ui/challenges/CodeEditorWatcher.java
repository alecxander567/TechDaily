package com.techdaily.app.ui.challenges;

import android.text.Editable;
import android.text.Selection;
import android.text.TextWatcher;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;

/**
 * Keeps the solution editor readable while typing: a new line inherits the
 * previous indentation (plus one level after an opening brace or colon), and
 * syntax colors are refreshed after every change.
 */
public final class CodeEditorWatcher implements TextWatcher {

    private static final String INDENT = "    ";

    private final int keywordColor;
    private final int stringColor;
    private final int commentColor;
    private final int numberColor;

    private boolean busy;
    private boolean pendingNewline;

    public CodeEditorWatcher(@ColorInt int keywordColor, @ColorInt int stringColor,
                             @ColorInt int commentColor, @ColorInt int numberColor) {
        this.keywordColor = keywordColor;
        this.stringColor = stringColor;
        this.commentColor = commentColor;
        this.numberColor = numberColor;
    }

    @Override
    public void beforeTextChanged(CharSequence text, int start, int count, int after) {
        // No preparation needed.
    }

    @Override
    public void onTextChanged(CharSequence text, int start, int before, int count) {
        pendingNewline = count == 1 && start < text.length() && text.charAt(start) == '\n';
    }

    @Override
    public void afterTextChanged(@NonNull Editable editable) {
        if (busy) {
            return;
        }
        busy = true;
        try {
            if (pendingNewline) {
                pendingNewline = false;
                autoIndent(editable);
            }
            CodeHighlighter.highlight(editable, keywordColor, stringColor, commentColor, numberColor);
        } finally {
            busy = false;
        }
    }

    /** Inserts indentation for the line that was just started. */
    private static void autoIndent(@NonNull Editable editable) {
        int cursor = Selection.getSelectionStart(editable);
        if (cursor < 1 || cursor > editable.length()) {
            return;
        }

        int previousLineEnd = cursor - 1;
        int lineStart = previousLineEnd - 1;
        while (lineStart >= 0 && editable.charAt(lineStart) != '\n') {
            lineStart -= 1;
        }
        lineStart += 1;

        String previousLine = editable.subSequence(lineStart, previousLineEnd).toString();
        String trimmed = previousLine.trim();
        StringBuilder indent = new StringBuilder(leadingWhitespace(previousLine));
        if (trimmed.endsWith("{") || trimmed.endsWith(":") || trimmed.endsWith("(")) {
            indent.append(INDENT);
        }

        if (indent.length() > 0) {
            editable.insert(cursor, indent);
        }
    }

    @NonNull
    private static String leadingWhitespace(@NonNull String line) {
        int index = 0;
        while (index < line.length() && Character.isWhitespace(line.charAt(index))) {
            index += 1;
        }
        return line.substring(0, index);
    }
}
