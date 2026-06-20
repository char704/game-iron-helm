package com.example.ironhelmmobile;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

/**
 * Helper to show a common confirm dialog (Yes / No) across the app.
 */
public class GameDialogHelper {

    public static void showConfirmDialog(Context context, String title, String message,
                                         String yesText, String noText,
                                         Runnable onYesClicked, Runnable onNoClicked) {
        if (context == null) return;

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        LayoutInflater inflater = LayoutInflater.from(context);
        View view = inflater.inflate(R.layout.dialog_game_confirm, null);

        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        TextView tvMessage = view.findViewById(R.id.tvDialogMessage);
        Button btnNo = view.findViewById(R.id.btnDialogNo);
        Button btnYes = view.findViewById(R.id.btnDialogYes);

        if (tvTitle != null) tvTitle.setText(title != null ? title : "");
        if (tvMessage != null) tvMessage.setText(message != null ? message : "");
        if (btnYes != null) btnYes.setText(yesText != null ? yesText : "Yes");

        if (noText == null || noText.trim().isEmpty()) {
            if (btnNo != null) btnNo.setVisibility(View.GONE);
        } else {
            if (btnNo != null) btnNo.setText(noText);
        }

        builder.setView(view);
        AlertDialog dialog = builder.create();
        // Ensure rounded corners from layout are visible
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.setCancelable(false);

        // Apply simple game button effect consistent with other fragments
        if (btnYes != null) UIUtils.addGameButtonEffect(btnYes);
        if (btnNo != null) UIUtils.addGameButtonEffect(btnNo);

        if (btnYes != null) {
            btnYes.setOnClickListener(v -> {
                // Play click SFX if available (like MenuFragment)
                try {
                    if (context instanceof MainActivity) {
                        MainActivity ma = (MainActivity) context;
                        if (ma.soundManager != null) ma.soundManager.playSFX("sfx_btn_click");
                    }
                } catch (Exception ignored) {}

                dialog.dismiss();
                if (onYesClicked != null) {
                    try { onYesClicked.run(); } catch (Exception ignored) {}
                }
            });
        }
        if (btnNo != null) {
            btnNo.setOnClickListener(v -> {
                // Play click SFX if available (like MenuFragment)
                try {
                    if (context instanceof MainActivity) {
                        MainActivity ma = (MainActivity) context;
                        if (ma.soundManager != null) ma.soundManager.playSFX("sfx_btn_click");
                    }
                } catch (Exception ignored) {}

                dialog.dismiss();
                if (onNoClicked != null) {
                    try { onNoClicked.run(); } catch (Exception ignored) {}
                }
            });
        }

        // Prefer MainActivity.showDialogPreservingSystemUi when available so immersive/fullscreen is preserved
        try {
            android.app.Activity activity = null;
            // Try to unwrap Activity from possibly themed Context
            android.content.Context ctx = context;
            while (ctx instanceof android.content.ContextWrapper) {
                if (ctx instanceof android.app.Activity) {
                    activity = (android.app.Activity) ctx;
                    break;
                }
                ctx = ((android.content.ContextWrapper) ctx).getBaseContext();
            }

            if (activity instanceof MainActivity) {
                ((MainActivity) activity).showDialogPreservingSystemUi(dialog);
            } else {
                dialog.show();
            }
        } catch (Exception e) {
            // Fallback to normal show on any failure
            try { dialog.show(); } catch (Exception ignored) {}
        }
    }
}


