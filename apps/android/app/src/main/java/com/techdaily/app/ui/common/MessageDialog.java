package com.techdaily.app.ui.common;

import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.techdaily.app.R;

/**
 * Centered alert used for error and success messages. It is a DialogFragment so
 * it survives configuration changes and is not shown twice when LiveData
 * replays the same message after rotation.
 */
public final class MessageDialog extends DialogFragment {

    private static final String TAG = "MessageDialog";
    private static final String ARG_MESSAGE = "message";
    private static final String ARG_TITLE = "title";

    public static void show(@NonNull Fragment host, @Nullable String message) {
        show(host, null, message);
    }

    public static void show(@NonNull Fragment host, @Nullable String title,
                            @Nullable String message) {
        if (message == null || message.trim().isEmpty()) {
            return;
        }

        FragmentManager manager = host.getChildFragmentManager();
        if (manager.isStateSaved() || manager.findFragmentByTag(TAG) != null) {
            return;
        }

        MessageDialog dialog = new MessageDialog();
        Bundle arguments = new Bundle();
        arguments.putString(ARG_MESSAGE, message);
        if (title != null && !title.trim().isEmpty()) {
            arguments.putString(ARG_TITLE, title);
        }
        dialog.setArguments(arguments);
        dialog.show(manager, TAG);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        String message = getArguments() != null ? getArguments().getString(ARG_MESSAGE) : null;
        String title = getArguments() != null ? getArguments().getString(ARG_TITLE) : null;
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext())
                .setMessage(message != null ? message : getString(R.string.generic_error))
                .setPositiveButton(R.string.alert_ok_action, null);
        if (title != null) {
            builder.setTitle(title);
        }
        return builder.create();
    }
}
