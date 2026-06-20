package com.example.ironhelmmobile;

import android.app.Dialog;
import android.os.Bundle;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

/**
 * Base dialog fragment that uses FLAG_NOT_FOCUSABLE trick to preserve immersive/fullscreen
 * mode when showing dialogs so the system navigation bar does not appear and cause
 * a flicker. Other DialogFragments in the project should extend this class.
 */
public class BaseImmersiveDialogFragment extends DialogFragment {

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        // Prevent window from taking focus immediately so system UI (nav bar) isn't shown
        if (dialog != null && dialog.getWindow() != null) {
            dialog.getWindow().setFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        }
        return dialog;
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            // copy system UI visibility from activity so immersive flags are preserved
            if (getActivity() != null && getActivity().getWindow() != null) {
                dialog.getWindow().getDecorView().setSystemUiVisibility(
                        getActivity().getWindow().getDecorView().getSystemUiVisibility()
                );
            }

            // clear the not-focusable flag so dialog can receive input
            dialog.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);

            // Make background transparent by default so custom rounded layouts show correctly
            dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        }
    }
}

