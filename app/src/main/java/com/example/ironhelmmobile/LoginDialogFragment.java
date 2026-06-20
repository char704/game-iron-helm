package com.example.ironhelmmobile;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
// use immersive base dialog to preserve fullscreen UI

import com.google.firebase.auth.FirebaseUser;

/**
 * LoginDialogFragment — Dialog đăng nhập Firebase.
 *
 * Mode-based UI:
 *   Mode 0 (Select)   → Show 3 buttons, hide input fields
 *   Mode 1 (Login)     → Show Email + Password, hide other buttons
 *   Mode 2 (Register)  → Show DisplayName + Email + Password, hide other buttons
 *   Mode 3 (Guest)     → Show DisplayName only, hide other buttons
 */
public class LoginDialogFragment extends BaseImmersiveDialogFragment {

    private static final String TAG = "LOGIN_DIALOG";
    private static final String PREFS_NAME = "IronHelmSave";
    private static final String PREF_PLAYER_NAME = "PREF_PLAYER_NAME";

    // Mode constants
    private static final int MODE_SELECT = 0;
    private static final int MODE_LOGIN = 1;
    private static final int MODE_REGISTER = 2;
    private static final int MODE_GUEST = 3;

    private int currentMode = MODE_SELECT;

    // UI
    private TextView tvLoginTitle, tvCurrentStatus, tvBack;
    private EditText edtDisplayName, etEmail, etPassword;
    private Button btnLoginEmail, btnRegister, btnPlayGuest, btnLogout;
    private View viewSeparator;
    private ProgressBar progressLogin;

    // Callback báo cho MenuFragment biết khi trạng thái auth thay đổi
    public interface OnAuthChangedListener {
        void onAuthChanged();
    }

    private OnAuthChangedListener authChangedListener;

    public void setOnAuthChangedListener(OnAuthChangedListener listener) {
        this.authChangedListener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(STYLE_NO_FRAME, android.R.style.Theme_Translucent_NoTitleBar);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.dialog_login, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // ── Ánh xạ UI ──
        tvLoginTitle   = view.findViewById(R.id.tvLoginTitle);
        tvCurrentStatus = view.findViewById(R.id.tvCurrentStatus);
        tvBack         = view.findViewById(R.id.tvBack);
        edtDisplayName = view.findViewById(R.id.edtDisplayName);
        etEmail        = view.findViewById(R.id.etEmail);
        etPassword     = view.findViewById(R.id.etPassword);
        btnLoginEmail  = view.findViewById(R.id.btnLoginEmail);
        btnRegister    = view.findViewById(R.id.btnRegister);
        btnPlayGuest   = view.findViewById(R.id.btnPlayGuest);
        btnLogout      = view.findViewById(R.id.btnLogout);
        viewSeparator  = view.findViewById(R.id.viewSeparator);
        progressLogin  = view.findViewById(R.id.progressLogin);

        FirebaseManager fm = FirebaseManager.getInstance();

        // ── Kiểm tra trạng thái hiện tại → cập nhật UI ──
        if (fm.isLoggedIn()) {
            updateUIForLoggedIn(fm);
        } else {
            switchToMode(MODE_SELECT);
        }

        // ════════════════════════════════════════════
        //  NÚT LOGIN
        // ════════════════════════════════════════════
        btnLoginEmail.setOnClickListener(v -> {
            if (currentMode == MODE_SELECT) {
                // Lần nhấn đầu → chuyển sang chế độ Login
                switchToMode(MODE_LOGIN);
                return;
            }
            // Lần nhấn thứ 2 → thực hiện đăng nhập
            String displayName = edtDisplayName.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(requireContext(),
                        "Please enter email and password", Toast.LENGTH_SHORT).show();
                return;
            }
            if (password.length() < 6) {
                Toast.makeText(requireContext(),
                        "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
                return;
            }

            setLoading(true);
            fm.loginWithEmail(email, password, new FirebaseManager.AuthCallback() {
                @Override
                public void onSuccess(FirebaseUser user) {
                    if (!isAdded()) return;
                    setLoading(false);
                    String nameToSave = !displayName.isEmpty() ? displayName : email.split("@")[0];
                    saveDisplayName(nameToSave);
                    fm.updateDisplayName(user.getUid(), nameToSave);
                    Toast.makeText(requireContext(),
                            "✓ Logged in as " + nameToSave, Toast.LENGTH_SHORT).show();
                    Log.d(TAG, "✓ Email login successful: " + user.getEmail());
                    notifyAndDismiss();
                }

                @Override
                public void onFailure(String errorMessage) {
                    if (!isAdded()) return;
                    setLoading(false);
                    Toast.makeText(requireContext(),
                            "Login failed: " + errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        });

        // ════════════════════════════════════════════
        //  NÚT REGISTER
        // ════════════════════════════════════════════
        btnRegister.setOnClickListener(v -> {
            if (currentMode == MODE_SELECT) {
                switchToMode(MODE_REGISTER);
                return;
            }
            String displayName = edtDisplayName.getText().toString().trim();
            String email = etEmail.getText().toString().trim();
            String password = etPassword.getText().toString().trim();

            if (displayName.isEmpty()) {
                Toast.makeText(requireContext(),
                        "Please enter a Display Name", Toast.LENGTH_SHORT).show();
                return;
            }
            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(requireContext(),
                        "Please enter email and password", Toast.LENGTH_SHORT).show();
                return;
            }
            if (password.length() < 6) {
                Toast.makeText(requireContext(),
                        "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
                return;
            }

            setLoading(true);
            fm.registerWithEmail(email, password, new FirebaseManager.AuthCallback() {
                @Override
                public void onSuccess(FirebaseUser user) {
                    if (!isAdded()) return;
                    setLoading(false);
                    saveDisplayName(displayName);
                    fm.updateDisplayName(user.getUid(), displayName);
                    Toast.makeText(requireContext(),
                            "✓ Account created! Welcome, " + displayName,
                            Toast.LENGTH_SHORT).show();
                    Log.d(TAG, "✓ Registration successful: " + user.getEmail() + " as " + displayName);
                    notifyAndDismiss();
                }

                @Override
                public void onFailure(String errorMessage) {
                    if (!isAdded()) return;
                    setLoading(false);
                    Toast.makeText(requireContext(),
                            "Registration failed: " + errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        });

        // ════════════════════════════════════════════
        //  NÚT PLAY AS GUEST
        // ════════════════════════════════════════════
        btnPlayGuest.setOnClickListener(v -> {
            if (currentMode == MODE_SELECT) {
                switchToMode(MODE_GUEST);
                return;
            }
            String displayName = edtDisplayName.getText().toString().trim();
            if (displayName.isEmpty()) {
                Toast.makeText(requireContext(),
                        "Please enter a Display Name", Toast.LENGTH_SHORT).show();
                return;
            }

            setLoading(true);
            fm.loginAnonymously(new FirebaseManager.AuthCallback() {
                @Override
                public void onSuccess(FirebaseUser user) {
                    if (!isAdded()) return;
                    setLoading(false);
                    saveDisplayName(displayName);
                    fm.updateDisplayName(user.getUid(), displayName);
                    Toast.makeText(requireContext(),
                            "✓ Playing as " + displayName, Toast.LENGTH_SHORT).show();
                    Log.d(TAG, "✓ Anonymous login: " + user.getUid() + " as " + displayName);
                    notifyAndDismiss();
                }

                @Override
                public void onFailure(String errorMessage) {
                    if (!isAdded()) return;
                    setLoading(false);
                    Toast.makeText(requireContext(),
                            "Guest login failed: " + errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        });

        // ════════════════════════════════════════════
        //  NÚT BACK → quay về mode chọn
        // ════════════════════════════════════════════
        tvBack.setOnClickListener(v -> switchToMode(MODE_SELECT));

        // ════════════════════════════════════════════
        //  NÚT LOGOUT
        // ════════════════════════════════════════════
        btnLogout.setOnClickListener(v -> {
            fm.logout();
            Toast.makeText(requireContext(), "Logged out", Toast.LENGTH_SHORT).show();
            Log.d(TAG, "✓ User logged out");
            switchToMode(MODE_SELECT);
            if (authChangedListener != null) authChangedListener.onAuthChanged();
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null) {
            dialog.setCanceledOnTouchOutside(true);
            if (dialog.getWindow() != null) {
                Window window = dialog.getWindow();
                // background handled by BaseImmersiveDialogFragment
                window.setLayout(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
        }
    }

    // =====================================================================
    //  CHUYỂN ĐỔI GIỮA CÁC MODE
    // =====================================================================

    /**
     * Chuyển đổi UI giữa các mode:
     *   MODE_SELECT   → Hiện 3 nút, ẩn input fields
     *   MODE_LOGIN    → Hiện Email + Password + nút LOGIN, ẩn các nút khác
     *   MODE_REGISTER → Hiện DisplayName + Email + Password + nút REGISTER
     *   MODE_GUEST    → Hiện DisplayName + nút GUEST
     */
    private void switchToMode(int mode) {
        currentMode = mode;

        // Reset tất cả về GONE trước
        edtDisplayName.setVisibility(View.GONE);
        etEmail.setVisibility(View.GONE);
        etPassword.setVisibility(View.GONE);
        btnLoginEmail.setVisibility(View.GONE);
        btnRegister.setVisibility(View.GONE);
        btnPlayGuest.setVisibility(View.GONE);
        viewSeparator.setVisibility(View.GONE);
        tvBack.setVisibility(View.GONE);
        btnLogout.setVisibility(View.GONE);

        switch (mode) {
            case MODE_SELECT:
                // Hiện 3 nút, ẩn fields
                tvLoginTitle.setText("SIGN IN");
                tvCurrentStatus.setVisibility(View.GONE);
                btnLoginEmail.setVisibility(View.VISIBLE);
                btnRegister.setVisibility(View.VISIBLE);
                viewSeparator.setVisibility(View.VISIBLE);
                btnPlayGuest.setVisibility(View.VISIBLE);
                break;

            case MODE_LOGIN:
                // Chỉ hiện Email + Password + LOGIN
                tvLoginTitle.setText("LOGIN");
                etEmail.setVisibility(View.VISIBLE);
                etPassword.setVisibility(View.VISIBLE);
                btnLoginEmail.setVisibility(View.VISIBLE);
                tvBack.setVisibility(View.VISIBLE);
                break;

            case MODE_REGISTER:
                // Hiện tất cả fields + REGISTER
                tvLoginTitle.setText("REGISTER");
                edtDisplayName.setVisibility(View.VISIBLE);
                etEmail.setVisibility(View.VISIBLE);
                etPassword.setVisibility(View.VISIBLE);
                btnRegister.setVisibility(View.VISIBLE);
                tvBack.setVisibility(View.VISIBLE);
                break;

            case MODE_GUEST:
                // Chỉ hiện DisplayName + GUEST
                tvLoginTitle.setText("GUEST");
                edtDisplayName.setVisibility(View.VISIBLE);
                btnPlayGuest.setVisibility(View.VISIBLE);
                tvBack.setVisibility(View.VISIBLE);
                break;
        }
    }

    /**
     * UI khi đã đăng nhập → hiện trạng thái + nút Logout
     */
    private void updateUIForLoggedIn(FirebaseManager fm) {
        currentMode = -1; // Không ở mode nào

        tvLoginTitle.setText("ACCOUNT");
        tvCurrentStatus.setVisibility(View.VISIBLE);

        if (fm.isAnonymous()) {
            String uid = fm.getCurrentUid();
            String shortUid = (uid != null && uid.length() >= 8) ? uid.substring(0, 8) : "???";
            String savedName = getSavedDisplayName();
            tvCurrentStatus.setText("Logged in as: " +
                    (savedName != null ? savedName : "Guest (" + shortUid + "...)"));
        } else {
            String savedName = getSavedDisplayName();
            String displayText = savedName != null ? savedName : fm.getCurrentDisplayInfo();
            tvCurrentStatus.setText("Logged in as: " + displayText);
        }

        // Ẩn tất cả form
        edtDisplayName.setVisibility(View.GONE);
        etEmail.setVisibility(View.GONE);
        etPassword.setVisibility(View.GONE);
        btnLoginEmail.setVisibility(View.GONE);
        btnRegister.setVisibility(View.GONE);
        btnPlayGuest.setVisibility(View.GONE);
        viewSeparator.setVisibility(View.GONE);
        tvBack.setVisibility(View.GONE);

        // Hiện nút Logout
        btnLogout.setVisibility(View.VISIBLE);
    }

    // =====================================================================
    //  HELPER
    // =====================================================================

    private void setLoading(boolean loading) {
        progressLogin.setVisibility(loading ? View.VISIBLE : View.GONE);
        btnLoginEmail.setEnabled(!loading);
        btnRegister.setEnabled(!loading);
        btnPlayGuest.setEnabled(!loading);
    }

    private void saveDisplayName(String name) {
        if (getContext() == null) return;
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putString(PREF_PLAYER_NAME, name).apply();
        Log.d(TAG, "✓ Display name saved: " + name);
    }

    private String getSavedDisplayName() {
        if (getContext() == null) return null;
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(PREF_PLAYER_NAME, null);
    }

    public static String getPlayerName(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(PREF_PLAYER_NAME, "Unknown");
    }

    private void notifyAndDismiss() {
        if (authChangedListener != null) authChangedListener.onAuthChanged();
        dismiss();
    }
}

