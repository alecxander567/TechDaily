package com.techdaily.app.ui.challenges;

import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight, dependency-free syntax coloring for the manual code editor and
 * code previews. It colors comments, strings, numbers, and common keywords for
 * the languages the app supports; it is presentation only and never changes
 * the underlying text.
 */
public final class CodeHighlighter {

    private static final String KEYWORDS =
            "abstract|assert|async|await|boolean|break|byte|case|catch|char|class|const|"
                    + "continue|default|def|do|double|elif|else|enum|except|export|extends|false|"
                    + "final|finally|float|for|from|fun|function|global|goto|if|implements|import|"
                    + "in|instanceof|int|interface|is|lambda|let|long|native|new|nonlocal|not|null|"
                    + "or|package|pass|private|protected|public|raise|return|short|static|super|"
                    + "switch|synchronized|this|throw|throws|transient|true|try|type|typeof|var|"
                    + "void|volatile|while|with|yield";

    private static final Pattern TOKEN = Pattern.compile(
            "(//[^\\n]*|#[^\\n]*|/\\*[\\s\\S]*?\\*/)"
                    + "|(\"(?:\\\\.|[^\"\\\\])*\"|'(?:\\\\.|[^'\\\\])*')"
                    + "|(\\b\\d+(?:\\.\\d+)?\\b)"
                    + "|(\\b(?:" + KEYWORDS + ")\\b)",
            Pattern.MULTILINE);

    private CodeHighlighter() {
    }

    /** Returns a colorized copy safe to pass to {@code TextView.setText}. */
    @NonNull
    public static CharSequence colorize(@NonNull CharSequence code, @ColorInt int keywordColor,
                                        @ColorInt int stringColor, @ColorInt int commentColor,
                                        @ColorInt int numberColor) {
        SpannableString spannable = new SpannableString(code);
        highlight(spannable, keywordColor, stringColor, commentColor, numberColor);
        return spannable;
    }

    /** Replaces this highlighter's spans on the editable text. */
    public static void highlight(@NonNull Spannable text, @ColorInt int keywordColor,
                                 @ColorInt int stringColor, @ColorInt int commentColor,
                                 @ColorInt int numberColor) {
        for (CodeColorSpan span : text.getSpans(0, text.length(), CodeColorSpan.class)) {
            text.removeSpan(span);
        }

        Matcher matcher = TOKEN.matcher(text);
        while (matcher.find()) {
            int color;
            if (matcher.group(1) != null) {
                color = commentColor;
            } else if (matcher.group(2) != null) {
                color = stringColor;
            } else if (matcher.group(3) != null) {
                color = numberColor;
            } else {
                color = keywordColor;
            }
            text.setSpan(new CodeColorSpan(color), matcher.start(), matcher.end(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    /** Marker subclass so only this highlighter's spans are removed on refresh. */
    private static final class CodeColorSpan extends ForegroundColorSpan {
        CodeColorSpan(@ColorInt int color) {
            super(color);
        }
    }
}
