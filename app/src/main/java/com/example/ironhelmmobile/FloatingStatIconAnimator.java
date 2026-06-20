package com.example.ironhelmmobile;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;

/**
 * FloatingStatIconAnimator - Tạo animation cho icon chỉ số tăng.
 *
 * Quy trình:
 * 1. Icon xuất hiện từ giữa fragment
 * 2. Di chuyển từ từ (slow) đến icon tương ứng trên top HUD
 * 3. Khi đến đích, chỉ số tăng (update text) và icon biến mất
 *
 * Dùng cho: HP, Energy, Gold, Ration, Poison, Blessing, Curse, Morality, XP
 */
public class FloatingStatIconAnimator {

    public static class StatIcon {
        public final int iconDrawableRes;
        public final View targetIcon;

        public StatIcon(int drawableRes, View targetIcon) {
            this.iconDrawableRes = drawableRes;
            this.targetIcon = targetIcon;
        }
    }

    /**
     * Phát animation cho 1 icon chỉ số TĂNG (bay lên từ giữa).
     *
     * @param context Context
     * @param rootLayout Root ViewGroup của fragment (để add floating icon)
     * @param fragmentCenter Center position của fragment
     * @param statIcon Thông tin icon (drawable + target view trên HUD)
     * @param onAnimationComplete Callback khi animation kết thúc (để update chỉ số)
     */
    public static void animateStatIconIncrease(
            Context context,
            ViewGroup rootLayout,
            android.graphics.Point fragmentCenter,
            StatIcon statIcon,
            Runnable onAnimationComplete) {

        if (rootLayout == null || statIcon == null) return;

        // Tạo ImageView tạm cho icon nổi
        ImageView floatingIcon = new ImageView(context);
        floatingIcon.setImageResource(statIcon.iconDrawableRes);
        floatingIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);

        // Size icon: 40dp
        int iconSize = dpToPx(context, 40);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(iconSize, iconSize);
        floatingIcon.setLayoutParams(params);

        // Vị trí ban đầu: giữa fragment
        float startX = fragmentCenter.x - iconSize / 2f;
        float startY = fragmentCenter.y - iconSize / 2f;
        floatingIcon.setX(startX);
        floatingIcon.setY(startY);

        // Elevation cao để nổi trên mọi thứ
        floatingIcon.setElevation(100f);

        // Độ trong suốt ban đầu: 30%
        floatingIcon.setAlpha(0.3f);

        rootLayout.addView(floatingIcon);

        // ── Tính vị trí đích (trên icon tương ứng ở top HUD) ──
        if (statIcon.targetIcon != null && statIcon.targetIcon.isAttachedToWindow()) {
            int[] targetLoc = new int[2];
            int[] rootLoc = new int[2];
            statIcon.targetIcon.getLocationInWindow(targetLoc);
            rootLayout.getLocationInWindow(rootLoc);

            float targetX = targetLoc[0] - rootLoc[0] + statIcon.targetIcon.getWidth() / 2f - iconSize / 2f;
            float targetY = targetLoc[1] - rootLoc[1] + statIcon.targetIcon.getHeight() / 2f - iconSize / 2f;

            // ── Animation Phase 1: Move + Fade in (1000ms) ──
            ObjectAnimator moveX = ObjectAnimator.ofFloat(floatingIcon, "x", startX, targetX);
            ObjectAnimator moveY = ObjectAnimator.ofFloat(floatingIcon, "y", startY, targetY);
            ObjectAnimator fadeIn = ObjectAnimator.ofFloat(floatingIcon, "alpha", 0.3f, 1.0f);

            moveX.setDuration(1000);
            moveY.setDuration(1000);
            fadeIn.setDuration(800);

            moveX.setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f));
            moveY.setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f));
            fadeIn.setInterpolator(new android.view.animation.LinearInterpolator());

            // ── Animation Phase 2: Scale up pulse (150ms) ──
            ObjectAnimator scaleUpX = ObjectAnimator.ofFloat(floatingIcon, "scaleX", 1.0f, 1.3f);
            ObjectAnimator scaleUpY = ObjectAnimator.ofFloat(floatingIcon, "scaleY", 1.0f, 1.3f);

            scaleUpX.setDuration(150);
            scaleUpY.setDuration(150);
            scaleUpX.setInterpolator(new android.view.animation.OvershootInterpolator(1.5f));
            scaleUpY.setInterpolator(new android.view.animation.OvershootInterpolator(1.5f));

            // ── Animation Phase 3: Scale down + Fade out (300ms) ──
            ObjectAnimator scaleDownX = ObjectAnimator.ofFloat(floatingIcon, "scaleX", 1.3f, 0.5f);
            ObjectAnimator scaleDownY = ObjectAnimator.ofFloat(floatingIcon, "scaleY", 1.3f, 0.5f);
            ObjectAnimator fadeOut = ObjectAnimator.ofFloat(floatingIcon, "alpha", 1.0f, 0f);

            scaleDownX.setDuration(300);
            scaleDownY.setDuration(300);
            fadeOut.setDuration(300);

            scaleDownX.setInterpolator(new android.view.animation.AccelerateInterpolator());
            scaleDownY.setInterpolator(new android.view.animation.AccelerateInterpolator());
            fadeOut.setInterpolator(new android.view.animation.AccelerateInterpolator());

            // ── Chuỗi animation ──
            // Phase 1: Move + Fade in (chạy song song)
            AnimatorSet phase1 = new AnimatorSet();
            phase1.playTogether(moveX, moveY, fadeIn);

            // Phase 2: Scale up (chạy độc lập)
            AnimatorSet phase2 = new AnimatorSet();
            phase2.playTogether(scaleUpX, scaleUpY);

            // Phase 3: Scale down + Fade out (chạy song song)
            AnimatorSet phase3 = new AnimatorSet();
            phase3.playTogether(scaleDownX, scaleDownY, fadeOut);

            // ── Kết hợp tất cả phases ──
            AnimatorSet fullAnimation = new AnimatorSet();
            fullAnimation.playSequentially(phase1, phase2, phase3);

            // ── Cleanup + Callback ──
            fullAnimation.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    rootLayout.removeView(floatingIcon);
                    if (onAnimationComplete != null) {
                        onAnimationComplete.run();
                    }
                }
            });

            fullAnimation.start();
        } else {
            // Target icon không tìm thấy → xóa ngay
            rootLayout.removeView(floatingIcon);
        }
    }

    /**
     * Phát animation cho nhiều icons cùng lúc (khi tăng nhiều chỉ số).
     * Để tránh overlap, mỗi icon delay một chút so với cái trước.
     *
     * @param context Context
     * @param rootLayout Root ViewGroup
     * @param fragmentCenter Center position
     * @param statIcons List của StatIcon
     * @param onAllComplete Callback khi tất cả animation xong
     */
//    public static void animateMultipleStatIcons(
//            Context context,
//            ViewGroup rootLayout,
//            android.graphics.Point fragmentCenter,
//            java.util.List<StatIcon> statIcons,
//            Runnable onAllComplete) {
//
//        if (statIcons == null || statIcons.isEmpty()) {
//            if (onAllComplete != null) onAllComplete.run();
//            return;
//        }
//
//        int totalCount = statIcons.size();
//        java.util.concurrent.atomic.AtomicInteger completedCount =
//                new java.util.concurrent.atomic.AtomicInteger(0);
//
//        Runnable checkAllComplete = () -> {
//            if (completedCount.incrementAndGet() == totalCount && onAllComplete != null) {
//                onAllComplete.run();
//            }
//        };
//
//        for (int i = 0; i < statIcons.size(); i++) {
//            final int delay = i * 100; // Mỗi icon delay 100ms so với trước
//            StatIcon statIcon = statIcons.get(i);
//
//            rootLayout.postDelayed(() ->
//                animateStatIconIncrease(context, rootLayout, fragmentCenter, statIcon, checkAllComplete),
//                delay);
//        }
//    }

    /**
     * Phát animation cho 1 icon chỉ số GIẢM (rơi xuống từ top HUD).
     * 
     * Quy trình:
     * 1. Icon xuất hiện tại vị trí top HUD icon tương ứng
     * 2. Rơi xuống ~1/3 màn hình với gravity effect
     * 3. Fade out khi rơi
     * 4. Biến mất hoàn toàn
     * 
     * @param context Context
     * @param rootLayout Root ViewGroup
     * @param statIcon Thông tin icon (drawable + target view trên HUD)
     * @param screenHeight Chiều cao màn hình (để tính 1/3)
     * @param onAnimationComplete Callback khi animation kết thúc
     */
    public static void animateStatIconDecrease(
            Context context,
            ViewGroup rootLayout,
            StatIcon statIcon,
            int screenHeight,
            Runnable onAnimationComplete) {

        if (rootLayout == null || statIcon == null || statIcon.targetIcon == null) return;
        if (!statIcon.targetIcon.isAttachedToWindow()) return;

        // Tạo ImageView tạm cho icon rơi
        ImageView fallingIcon = new ImageView(context);
        fallingIcon.setImageResource(statIcon.iconDrawableRes);
        fallingIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);

        // Size icon: 40dp
        int iconSize = dpToPx(context, 40);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(iconSize, iconSize);
        fallingIcon.setLayoutParams(params);

        // Tính vị trí ban đầu: từ target icon trên top HUD
        int[] targetLoc = new int[2];
        int[] rootLoc = new int[2];
        statIcon.targetIcon.getLocationInWindow(targetLoc);
        rootLayout.getLocationInWindow(rootLoc);

        float startX = targetLoc[0] - rootLoc[0] + statIcon.targetIcon.getWidth() / 2f - iconSize / 2f;
        float startY = targetLoc[1] - rootLoc[1] + statIcon.targetIcon.getHeight() / 2f - iconSize / 2f;

        fallingIcon.setX(startX);
        fallingIcon.setY(startY);

        // Elevation cao để nổi trên mọi thứ
        fallingIcon.setElevation(100f);

        // Độ trong suốt ban đầu: 100%
        fallingIcon.setAlpha(1.0f);

        // Scale: normal
        fallingIcon.setScaleX(1.0f);
        fallingIcon.setScaleY(1.0f);

        rootLayout.addView(fallingIcon);

        // ── Tính vị trí rơi xuống (~1/3 màn hình) ──
        float fallDistance = screenHeight / 3f;
        float endY = startY + fallDistance;

        // ── Phase 1: Pop lên nhẹ từ HUD (150ms) — làm nổi bật điểm xuất phát ──
        ObjectAnimator popScaleX = ObjectAnimator.ofFloat(fallingIcon, "scaleX", 1.0f, 1.25f);
        ObjectAnimator popScaleY = ObjectAnimator.ofFloat(fallingIcon, "scaleY", 1.0f, 1.25f);
        popScaleX.setDuration(150);
        popScaleY.setDuration(150);
        popScaleX.setInterpolator(new android.view.animation.OvershootInterpolator(2f));
        popScaleY.setInterpolator(new android.view.animation.OvershootInterpolator(2f));

        AnimatorSet phase1 = new AnimatorSet();
        phase1.playTogether(popScaleX, popScaleY);

        // ── Phase 2: Rơi xuống, thu nhỏ về 0.5 (1200ms) — vẫn rõ ràng, chưa mờ ──
        ObjectAnimator dropY   = ObjectAnimator.ofFloat(fallingIcon, "y", startY, endY);
        ObjectAnimator shrinkX = ObjectAnimator.ofFloat(fallingIcon, "scaleX", 1.25f, 0.5f);
        ObjectAnimator shrinkY = ObjectAnimator.ofFloat(fallingIcon, "scaleY", 1.25f, 0.5f);
        dropY  .setDuration(1200);
        shrinkX.setDuration(1200);
        shrinkY.setDuration(1200);
        dropY  .setInterpolator(new android.view.animation.AccelerateInterpolator(1.8f));
        shrinkX.setInterpolator(new android.view.animation.AccelerateInterpolator());
        shrinkY.setInterpolator(new android.view.animation.AccelerateInterpolator());

        AnimatorSet phase2 = new AnimatorSet();
        phase2.playTogether(dropY, shrinkX, shrinkY);

        // ── Phase 3: Fade out nhanh (300ms) — chỉ mờ ở cuối ──
        ObjectAnimator fadeOut = ObjectAnimator.ofFloat(fallingIcon, "alpha", 1.0f, 0f);
        fadeOut.setDuration(300);
        fadeOut.setInterpolator(new android.view.animation.AccelerateInterpolator());

        // ── Ghép chuỗi ──
        AnimatorSet full = new AnimatorSet();
        full.playSequentially(phase1, phase2, fadeOut);

        // ── Cleanup + Callback ──
        full.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                rootLayout.removeView(fallingIcon);
                if (onAnimationComplete != null) {
                    onAnimationComplete.run();
                }
            }
        });

        full.start();
    }

    /**
     * Phát animation cho vật phẩm nhặt được: icon to (64dp) bay từ giữa màn hình
     * đến nút btnInventory trên top HUD — giống stat increase nhưng to hơn.
     *
     * @param context      Context
     * @param rootLayout   Root ViewGroup của GameMainFragment
     * @param fragmentCenter Tâm màn hình (điểm xuất phát)
     * @param itemDrawableRes Drawable resource ID của item (ưu tiên br_xxx)
     * @param btnInventory  View đích (nút Inventory trên HUD)
     * @param onComplete    Callback sau khi animation kết thúc (nullable)
     */
    public static void animateItemToInventory(
            Context context,
            ViewGroup rootLayout,
            android.graphics.Point fragmentCenter,
            int itemDrawableRes,
            View btnInventory,
            Runnable onComplete) {

        if (rootLayout == null || itemDrawableRes == 0 || btnInventory == null) {
            if (onComplete != null) onComplete.run();
            return;
        }
        if (!btnInventory.isAttachedToWindow()) {
            if (onComplete != null) onComplete.run();
            return;
        }

        // ── Tạo floating ImageView ──
        ImageView floatingIcon = new ImageView(context);
        floatingIcon.setImageResource(itemDrawableRes);
        floatingIcon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);

        // 64dp — lớn hơn stat icon (40dp) để item nổi bật hơn
        int iconSize = dpToPx(context, 64);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(iconSize, iconSize);
        floatingIcon.setLayoutParams(params);

        // Vị trí ban đầu: giữa fragment
        float startX = fragmentCenter.x - iconSize / 2f;
        float startY = fragmentCenter.y - iconSize / 2f;
        floatingIcon.setX(startX);
        floatingIcon.setY(startY);
        floatingIcon.setAlpha(0f);
        floatingIcon.setScaleX(0.5f);
        floatingIcon.setScaleY(0.5f);
        floatingIcon.setElevation(110f); // nổi hơn cả stat icons (100f)

        rootLayout.addView(floatingIcon);

        // ── Tính tọa độ đích: tâm btnInventory ──
        int[] targetLoc = new int[2];
        int[] rootLoc  = new int[2];
        btnInventory.getLocationInWindow(targetLoc);
        rootLayout.getLocationInWindow(rootLoc);

        float targetX = targetLoc[0] - rootLoc[0] + btnInventory.getWidth()  / 2f - iconSize / 2f;
        float targetY = targetLoc[1] - rootLoc[1] + btnInventory.getHeight() / 2f - iconSize / 2f;

        // ── Phase 1: Xuất hiện tại giữa (200ms) ──
        ObjectAnimator popInScaleX = ObjectAnimator.ofFloat(floatingIcon, "scaleX", 0.5f, 1.2f);
        ObjectAnimator popInScaleY = ObjectAnimator.ofFloat(floatingIcon, "scaleY", 0.5f, 1.2f);
        ObjectAnimator popInAlpha  = ObjectAnimator.ofFloat(floatingIcon, "alpha",  0f,   1.0f);
        popInScaleX.setDuration(200);
        popInScaleY.setDuration(200);
        popInAlpha .setDuration(200);
        popInScaleX.setInterpolator(new android.view.animation.OvershootInterpolator(2f));
        popInScaleY.setInterpolator(new android.view.animation.OvershootInterpolator(2f));
        popInAlpha .setInterpolator(new android.view.animation.LinearInterpolator());

        // ── Phase 2: Thu nhỏ về chuẩn (100ms) ──
        ObjectAnimator popNorm = ObjectAnimator.ofFloat(floatingIcon, "scaleX", 1.2f, 1.0f);
        ObjectAnimator popNormY= ObjectAnimator.ofFloat(floatingIcon, "scaleY", 1.2f, 1.0f);
        popNorm .setDuration(100);
        popNormY.setDuration(100);

        // ── Phase 3: Bay đến btnInventory (1000ms) ──
        ObjectAnimator moveX   = ObjectAnimator.ofFloat(floatingIcon, "x", startX, targetX);
        ObjectAnimator moveY   = ObjectAnimator.ofFloat(floatingIcon, "y", startY, targetY);
        ObjectAnimator shrinkX = ObjectAnimator.ofFloat(floatingIcon, "scaleX", 1.0f, 0.5f);
        ObjectAnimator shrinkY = ObjectAnimator.ofFloat(floatingIcon, "scaleY", 1.0f, 0.5f);
        ObjectAnimator fadeOut = ObjectAnimator.ofFloat(floatingIcon, "alpha", 1.0f, 0f);
        moveX  .setDuration(1000);
        moveY  .setDuration(1000);
        shrinkX.setDuration(1000);
        shrinkY.setDuration(1000);
        fadeOut.setDuration(700);
        fadeOut.setStartDelay(300); // bắt đầu mờ dần sau 300ms bay
        android.view.animation.DecelerateInterpolator decel = new android.view.animation.DecelerateInterpolator(1.5f);
        moveX.setInterpolator(decel);
        moveY.setInterpolator(decel);
        shrinkX.setInterpolator(new android.view.animation.AccelerateInterpolator());
        shrinkY.setInterpolator(new android.view.animation.AccelerateInterpolator());
        fadeOut.setInterpolator(new android.view.animation.AccelerateInterpolator());

        // ── Ghép chuỗi ──
        AnimatorSet phase1 = new AnimatorSet();
        phase1.playTogether(popInScaleX, popInScaleY, popInAlpha);

        AnimatorSet phase2 = new AnimatorSet();
        phase2.playTogether(popNorm, popNormY);

        AnimatorSet phase3 = new AnimatorSet();
        phase3.playTogether(moveX, moveY, shrinkX, shrinkY, fadeOut);

        AnimatorSet full = new AnimatorSet();
        full.playSequentially(phase1, phase2, phase3);

        full.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                rootLayout.removeView(floatingIcon);
                if (onComplete != null) onComplete.run();
            }
        });

        full.start();
    }

    // ...existing code...
    private static int dpToPx(Context context, int dp) {
        float density = context.getResources().getDisplayMetrics().density;
        return Math.round(dp * density);
    }
}




