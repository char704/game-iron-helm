package com.example.ironhelmmobile;

import android.animation.ValueAnimator;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;

import com.airbnb.lottie.LottieAnimationView;

/**
 * ChestRevealDialogFragment — Hiệu ứng rương báu trước khi mở RewardDialog.
 *
 * Người chơi chạm vào rương 5 lần để mở. Mỗi lần chạm, animation Lottie
 * tiến thêm 20%. Khi đạt 100%, rương mở hoàn toàn → dismiss → show RewardDialog.
 */
public class ChestRevealDialogFragment extends BaseImmersiveDialogFragment {

    private static final String TAG = "CHEST_REVEAL";

    // Reward data to pass to RewardDialogFragment
    private int lootCount;
    private int potionCount;
    private int goldAmount;
    private int xpAmount;

    // Nếu false, RewardDialog sẽ không pop event fragment khi dismiss
    // (vì event fragment đã tự pop trước khi show ChestReveal)
    private boolean shouldPopEventOnDismiss = true;

    // Tap-to-open state
    private float currentProgress = 0f;
    private static final float PROGRESS_INCREMENT = 0.25f; // 4 taps to open
    private boolean isOpened = false;

    // UI
    private LottieAnimationView lottieChest;
    private TextView tvTapHint;

    /**
     * Factory method — truyền dữ liệu phần thưởng.
     */
    public static ChestRevealDialogFragment newInstance(int lootCount, int potionCount,
                                                         int goldAmount, int xpAmount) {
        ChestRevealDialogFragment fragment = new ChestRevealDialogFragment();
        Bundle args = new Bundle();
        args.putInt("lootCount", lootCount);
        args.putInt("potionCount", potionCount);
        args.putInt("goldAmount", goldAmount);
        args.putInt("xpAmount", xpAmount);
        fragment.setArguments(args);
        return fragment;
    }

    /**
     * Set false khi event fragment đã tự pop trước khi show ChestReveal.
     */
    public void setShouldPopEventOnDismiss(boolean shouldPop) {
        this.shouldPopEventOnDismiss = shouldPop;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setCancelable(false); // Chặn bấm ra ngoài để tắt
        if (getArguments() != null) {
            lootCount = getArguments().getInt("lootCount", 0);
            potionCount = getArguments().getInt("potionCount", 0);
            goldAmount = getArguments().getInt("goldAmount", 0);
            xpAmount = getArguments().getInt("xpAmount", 0);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        if (dialog.getWindow() != null) {
            dialog.getWindow().requestFeature(Window.FEATURE_NO_TITLE);
        }
        return dialog;
    }

    @Override
    public void onStart() {
        super.onStart(); // BaseImmersiveDialogFragment handles immersive/nav bar hiding
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            Window window = dialog.getWindow();
            // Full screen transparent overlay
            window.setLayout(WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT);
            window.setBackgroundDrawable(new ColorDrawable(Color.parseColor("#AA000000")));
            // Dim background
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.dimAmount = 0f; // We use our own semi-transparent bg
            window.setAttributes(lp);

            // Force full immersive mode to hide navigation bar
            window.getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            );
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_chest_reveal, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        lottieChest = view.findViewById(R.id.lottieChest);
        tvTapHint = view.findViewById(R.id.tvTapHint);

        // Ensure chest starts at frame 0
        lottieChest.setProgress(0f);

        // Lottie failure listener — nếu file lỗi thì skip thẳng tới RewardDialog
        lottieChest.setFailureListener(throwable -> {
            android.util.Log.w(TAG, "Lottie chest load failed, skipping to reward: "
                    + throwable.getMessage());
            openRewardDialog();
        });

        // ── Tap to open ──
        lottieChest.setOnClickListener(v -> onChestTapped());

        // Hiệu ứng lấp lửng cho rương (floating idle)
        startIdleAnimation();
    }

    /**
     * Xử lý mỗi lần tap vào rương.
     */
    private void onChestTapped() {
        if (isOpened || !isAdded()) return;

        float oldProgress = currentProgress;
        currentProgress += PROGRESS_INCREMENT;

        if (currentProgress >= 1.0f) {
            currentProgress = 1.0f;
            isOpened = true;
            lottieChest.setOnClickListener(null); // Khóa click

            // Ẩn hint
            if (tvTapHint != null) tvTapHint.setVisibility(View.GONE);
        }

        // Animate progress từ giá trị cũ → mới (300ms)
        animateProgress(oldProgress, currentProgress);

        // Scale punch khi tap
        lottieChest.animate().cancel();
        lottieChest.setScaleX(1.1f);
        lottieChest.setScaleY(1.1f);
        lottieChest.animate()
                .scaleX(1.0f)
                .scaleY(1.0f)
                .setDuration(200)
                .start();
    }

    /**
     * Animate Lottie progress smoothly từ fromVal → toVal.
     * Khi đạt 1.0f → đợi 400ms rồi mở RewardDialog.
     */
    private void animateProgress(float fromVal, float toVal) {
        ValueAnimator animator = ValueAnimator.ofFloat(fromVal, toVal);
        animator.setDuration(300);
        animator.setInterpolator(new android.view.animation.DecelerateInterpolator());
        animator.addUpdateListener(anim -> {
            if (lottieChest != null) {
                lottieChest.setProgress((float) anim.getAnimatedValue());
            }
        });

        if (toVal >= 1.0f) {
            animator.addListener(new android.animation.AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(android.animation.Animator animation) {
                    // Rương đã mở hoàn toàn → delay ngắn rồi chuyển sang RewardDialog
                    if (isAdded() && lottieChest != null) {
                        lottieChest.postDelayed(() -> {
                            if (isAdded()) openRewardDialog();
                        }, 400);
                    }
                }
            });
        }

        animator.start();
    }

    /**
     * Hiệu ứng idle floating: rương nhẹ nhàng nhấp nhô lên xuống.
     */
    private void startIdleAnimation() {
        if (lottieChest == null) return;
        lottieChest.animate()
                .translationY(-12f)
                .setDuration(800)
                .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                .withEndAction(() -> {
                    if (lottieChest != null && isAdded()) {
                        lottieChest.animate()
                                .translationY(12f)
                                .setDuration(800)
                                .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                                .withEndAction(this::startIdleAnimation)
                                .start();
                    }
                })
                .start();
    }

    /**
     * Dismiss chest dialog và mở RewardDialogFragment với reward data.
     */
    private void openRewardDialog() {
        if (!isAdded()) return;

        // Lưu FragmentManager trước khi dismiss (sau dismiss getParentFragmentManager() có thể null)
        FragmentManager fm = getParentFragmentManager();

        dismiss();

        // Mở RewardDialog
        RewardDialogFragment rewardDialog = new RewardDialogFragment(
                lootCount, potionCount, goldAmount, xpAmount);
        rewardDialog.setShouldPopEventOnDismiss(shouldPopEventOnDismiss);
        rewardDialog.show(fm, "RewardDialog");
    }
}



