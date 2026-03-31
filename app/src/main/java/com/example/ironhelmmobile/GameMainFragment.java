package com.example.ironhelmmobile;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import java.util.Collections;

/**
 * GameMainFragment - Màn hình chơi game chính
 * Chức năng: 
 * - Xử lý logic lật bài (Door) với Animation 3D
 * - Quản lý HUD (HP, Energy, Gold, Ration)
 * - Mở Fragment sự kiện tương ứng khi bước vào cửa (Combat, Merchant, Camp, Plot)
 * - Lắng nghe khi cửa được giải quyết để bốc bài mới
 */
public class GameMainFragment extends Fragment {

    private static final String TAG = "GAME_MAIN";

    // ============ Khai báo UI Element ============
    // HUD
    private TextView tvDungeonLevel;
    private TextView tvHp;
    private TextView tvEnergy;
    private TextView tvGold;
    private TextView tvRation;
    private TextView tvPoison;
    private TextView tvBlessing;
    private TextView tvDoom;
    private TextView tvMorality;
    private TextView tvXp;

    // Bàn chơi
    private ImageView imgDoor1;
    private ImageView imgDoor2;

    // Nút Tùy chọn
    private Button btnOptions;

    // Bộ đếm bài Cửa
    private ImageView imgDiscardPile;
    private TextView tvDoorsLeft;

    // Thông báo
    private TextView tvPrompt;

    // ============ Khai báo Biến trạng thái ============
    private boolean hasFlipped = false;    // Đã lật 1 cửa nào chưa?
    private int flippedDoorIndex = 0;      // 0: chưa lật, 1: đã lật cửa 1, 2: đã lật cửa 2

    // ============ Khai báo Biến cho Lá bài Cửa hiện tại ============
    private GameDataModels.DoorData currentDoor1;  // Lá bài cửa 1 hiện tại
    private GameDataModels.DoorData currentDoor2;  // Lá bài cửa 2 hiện tại

    public GameMainFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate layout của fragment này
        return inflater.inflate(R.layout.fragment_game_main, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Ánh xạ tất cả UI Element từ XML
        initializeUIElements(view);

        // Cập nhật HUD từ thông tin Player hiện tại
        updateHUD();

        // Bốc 2 lá bài cửa mới
        drawNewDoors();

        // Thiết lập sự kiện click cho các ImageView (lá bài cửa)
        setupEventListeners();


        // ============ PHẦN 4: Cài đặt FragmentResultListener ============
        // Lắng nghe sự kiện "door_resolved_key" từ các Fragment sự kiện
        // Khi Fragment sự kiện hoàn thành, nó sẽ gửi FragmentResult với key này
        getParentFragmentManager().setFragmentResultListener("door_resolved_key",
                getViewLifecycleOwner(),
                (requestKey, result) -> {
                    Log.d(TAG, "✓ Cửa đã được giải quyết");

                    // ============ VỨT BÀI VÀO DISCARD DECK ============
                    MainActivity mainActivity = (MainActivity) getActivity();
                    if (mainActivity != null && currentDoor1 != null && currentDoor2 != null) {
                        // Vứt cả 2 lá bài vào xấp bỏ
                        mainActivity.doorDiscardDeck.add(currentDoor1);
                        mainActivity.doorDiscardDeck.add(currentDoor2);

                        Log.d(TAG, "  - Vứt " + currentDoor1.name + " vào Discard");
                        Log.d(TAG, "  - Vứt " + currentDoor2.name + " vào Discard");
                        Log.d(TAG, "  - Xấp bỏ hiện có: " + mainActivity.doorDiscardDeck.size() + " lá");
                    }

                    // Bốc 2 lá bài cửa mới
                    drawNewDoors();

                    // Cập nhật lại HUD sau sự kiện (HP, Gold... có thể đã thay đổi)
                    updateHUD();
                });
    }

    /**
     * Bốc 2 lá bài cửa mới từ doorDrawDeck
     * Nếu hết bài, xáo lại từ doorDiscardDeck (Deck Reshuffle)
     */
    private void drawNewDoors() {
        // Reset trạng thái lật bài
        hasFlipped = false;
        flippedDoorIndex = 0;

        // Set ảnh của cả 2 cửa về mặt sau (door_back)
        imgDoor1.setImageResource(R.drawable.door_back);
        imgDoor2.setImageResource(R.drawable.door_back);

        // Reset rotation về 0 (phòng trường hợp animation bị dở dang)
        imgDoor1.setRotationY(0f);
        imgDoor2.setRotationY(0f);

        // Lấy MainActivity để truy cập bộ bài
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null) {
            Log.e(TAG, "Lỗi: MainActivity NULL");
            return;
        }

        // ============ KIỂM TRA & RESHUFFLE NẾU HẾT BÀI ============
        if (mainActivity.doorDrawDeck.size() < 2) {
            // Tăng tầng hầm ngục
            mainActivity.currentPlayer.dungeonLevel++;
            Log.d(TAG, "⬆️ Tăng Dungeon Level lên: " + mainActivity.currentPlayer.dungeonLevel);

            Toast.makeText(requireContext(),
                    "Tiến vào Dungeon Level " + mainActivity.currentPlayer.dungeonLevel + " - Đang xáo lại bài!",
                    Toast.LENGTH_SHORT).show();

            // Chuyển hết bài từ Discard sang Draw
            mainActivity.doorDrawDeck.addAll(mainActivity.doorDiscardDeck);
            mainActivity.doorDiscardDeck.clear();

            // Xáo trộn lại
            Collections.shuffle(mainActivity.doorDrawDeck);

            Log.d(TAG, "✓ Đã xáo lại xong. Bài còn: " + mainActivity.doorDrawDeck.size());

            // Cập nhật HUD ngay lập tức để hiển thị tầng mới
            updateHUD();
        }

        // ============ RÚT 2 LÁ BÀI TỪ DRAW DECK ============
        if (mainActivity.doorDrawDeck.size() >= 2) {
            currentDoor1 = mainActivity.doorDrawDeck.remove(0);
            currentDoor2 = mainActivity.doorDrawDeck.remove(0);

            Log.d(TAG, "✓ Bốc 2 cửa mới: " + currentDoor1.name + " & " + currentDoor2.name);
            Log.d(TAG, "  - Xấp rút còn: " + mainActivity.doorDrawDeck.size() + " lá");
        } else {
            Log.e(TAG, "❌ Lỗi: Không đủ bài để rút!");
            Toast.makeText(requireContext(), "Lỗi: Không đủ bài Cửa!", Toast.LENGTH_SHORT).show();
            return;
        }

        // Cập nhật thông báo
        tvPrompt.setText("Hãy chọn lật 1 cửa bất kỳ!");

        // Cập nhật bộ đếm bài Cửa còn lại
        tvDoorsLeft.setText("Cửa còn lại: " + mainActivity.doorDrawDeck.size());
    }

    /**
     * Ánh xạ tất cả UI Element từ layout XML
     *
     * @param view View gốc của fragment
     */
    private void initializeUIElements(View view) {
        // HUD - Hiển thị thông tin nhân vật
        tvDungeonLevel = view.findViewById(R.id.tvDungeonLevel);
        tvHp = view.findViewById(R.id.tvHp);
        tvEnergy = view.findViewById(R.id.tvEnergy);
        tvGold = view.findViewById(R.id.tvGold);
        tvRation = view.findViewById(R.id.tvRation);
        tvPoison = view.findViewById(R.id.tvPoison);
        tvBlessing = view.findViewById(R.id.tvBlessing);
        tvDoom = view.findViewById(R.id.tvDoom);
        tvMorality = view.findViewById(R.id.tvMorality);
        tvXp = view.findViewById(R.id.tvXp);

        // Bàn chơi
        imgDoor1 = view.findViewById(R.id.imgDoor1);
        imgDoor2 = view.findViewById(R.id.imgDoor2);

        // Nút Tùy chọn
        btnOptions = view.findViewById(R.id.btnOptions);

        // Bộ đếm bài Cửa
        imgDiscardPile = view.findViewById(R.id.imgDiscardPile);
        tvDoorsLeft = view.findViewById(R.id.tvDoorsLeft);

        // Thông báo
        tvPrompt = view.findViewById(R.id.tvPrompt);
    }

    /**
     * Thiết lập sự kiện click cho các lá bài cửa
     */
    private void setupEventListeners() {
        // Sự kiện click cho lá bài cửa 1
        imgDoor1.setOnClickListener(v -> handleDoor1Click());

        // Sự kiện click cho lá bài cửa 2
        imgDoor2.setOnClickListener(v -> handleDoor2Click());

        // Sự kiện click nút Tùy chọn: Mở OptionsDialogFragment
        btnOptions.setOnClickListener(v -> {
            OptionsDialogFragment optionsDialog = new OptionsDialogFragment();
            optionsDialog.show(getParentFragmentManager(), "OptionsDialog");
        });

        // Sự kiện click ảnh xấp bài bỏ: Mở DiscardDialogFragment
        imgDiscardPile.setOnClickListener(v -> {
            DiscardDialogFragment discardDialog = new DiscardDialogFragment();
            discardDialog.show(getParentFragmentManager(), "DiscardDialog");
        });
    }

    /**
     * Xử lý sự kiện click trên lá bài cửa 1 (bên trái)
     */
    private void handleDoor1Click() {
        if (!hasFlipped) {
            flipCard(imgDoor1, currentDoor1.imageName, null);
            hasFlipped = true;
            flippedDoorIndex = 1;
            tvPrompt.setText("VÀO cửa này, hoặc BỎ QUA để vào cửa kia?");
            Log.d(TAG, "Đã lật lá bài cửa 1: " + currentDoor1.name);
        } else if (flippedDoorIndex == 1) {
            Log.d(TAG, "Bước vào cửa 1 (đã lật): " + currentDoor1.name);
            openDoorEvent(currentDoor1);
        } else if (flippedDoorIndex == 2) {
            Log.d(TAG, "Bỏ qua cửa 2, lật cửa 1 và bước vào: " + currentDoor1.name);
            flipCard(imgDoor1, currentDoor1.imageName, () -> openDoorEvent(currentDoor1));
        }
    }

    /**
     * Xử lý sự kiện click trên lá bài cửa 2 (bên phải)
     */
    private void handleDoor2Click() {
        if (!hasFlipped) {
            flipCard(imgDoor2, currentDoor2.imageName, null);
            hasFlipped = true;
            flippedDoorIndex = 2;
            tvPrompt.setText("VÀO cửa này, hoặc BỎ QUA để vào cửa kia?");
            Log.d(TAG, "Đã lật lá bài cửa 2: " + currentDoor2.name);
        } else if (flippedDoorIndex == 2) {
            Log.d(TAG, "Bước vào cửa 2 (đã lật): " + currentDoor2.name);
            openDoorEvent(currentDoor2);
        } else if (flippedDoorIndex == 1) {
            Log.d(TAG, "Bỏ qua cửa 1, lật cửa 2 và bước vào: " + currentDoor2.name);
            flipCard(imgDoor2, currentDoor2.imageName, () -> openDoorEvent(currentDoor2));
        }
    }

    /**
     * PHẦN 1: Hàm hiệu ứng lật bài 3D
     */
    private void flipCard(ImageView cardView, String imageName, Runnable onFlipComplete) {
        cardView.animate()
                .rotationY(90f)
                .setDuration(150)
                .withEndAction(() -> {
                    int resId = getResources().getIdentifier(imageName, "drawable",
                            getContext().getPackageName());

                    if (resId != 0) {
                        cardView.setImageResource(resId);
                        Log.d(TAG, "Đã đổi ảnh lá bài: " + imageName);
                    } else {
                        Log.e(TAG, "Không tìm thấy file ảnh: " + imageName);
                        cardView.setImageResource(android.R.drawable.ic_menu_help);
                    }

                    cardView.setRotationY(-90f);
                    cardView.animate()
                            .rotationY(0f)
                            .setDuration(150)
                            .withEndAction(() -> {
                                if (onFlipComplete != null) {
                                    onFlipComplete.run();
                                }
                            })
                            .start();
                })
                .start();
    }

    /**
     * PHẦN 3: Hàm mở Fragment sự kiện tương ứng với loại cửa
     */
    private void openDoorEvent(GameDataModels.DoorData door) {
        Log.d(TAG, "Mở Fragment sự kiện cho cửa: " + door.name + " (image: " + door.imageName + ")");

        String imageNameLower = door.imageName.toLowerCase();
        Fragment fragment;

        boolean doorRevealed;
        if (door == currentDoor1) {
            doorRevealed = (flippedDoorIndex == 1);
        } else {
            doorRevealed = (flippedDoorIndex == 2);
        }

        if (imageNameLower.contains("skirmish") || imageNameLower.contains("ambush")) {
            String combatDoorType = imageNameLower.contains("ambush") ? "ambush" : "skirmish";
            fragment = CombatFragment.newInstance(combatDoorType, doorRevealed);
            Log.d(TAG, "  -> Loại: COMBAT (" + combatDoorType + ", revealed=" + doorRevealed + ")");
        } else if (imageNameLower.contains("merchant")) {
            fragment = new MerchantFragment();
            Log.d(TAG, "  -> Loại: MERCHANT");
        } else if (imageNameLower.contains("camp")) {
            fragment = new CampFragment();
            Log.d(TAG, "  -> Loại: CAMP");
        } else if (imageNameLower.contains("altar")) {
            fragment = new AltarFragment();
            Log.d(TAG, "  -> Loại: ALTAR");
        } else if (imageNameLower.contains("arrowtrap")) {
            fragment = new ArrowTrapFragment();
            Log.d(TAG, "  -> Loại: ARROW TRAP");
        } else if (imageNameLower.contains("labyrinth")) {
            fragment = new LabyrinthFragment();
            Log.d(TAG, "  -> Loại: LABYRINTH");
        } else if (imageNameLower.contains("clearing")) {
            fragment = new ClearingFragment();
            Log.d(TAG, "  -> Loại: CLEARING");
        } else if (imageNameLower.contains("musbroomgrove") || imageNameLower.contains("mushroomgrove")) {
            fragment = new MushroomGroveFragment();
            Log.d(TAG, "  -> Loại: MUSHROOM GROVE");
        } else if (imageNameLower.contains("treasure")) {
            fragment = new TreasureFragment();
            Log.d(TAG, "  -> Loại: TREASURE");
        } else if (imageNameLower.contains("falseidol")) {
            fragment = new FalseIdolFragment();
            Log.d(TAG, "  -> Loại: FALSE IDOL");
        } else if (imageNameLower.contains("mysticalfountain")) {
            fragment = new MysticalFountainFragment();
            Log.d(TAG, "  -> Loại: MYSTICAL FOUNTAIN");
        } else if (imageNameLower.contains("archangel")) {
            fragment = new ArchangelFragment();
            Log.d(TAG, "  -> Loại: ARCHANGEL");
        } else {
            fragment = CombatFragment.newInstance("skirmish", doorRevealed);
            Log.d(TAG, "  -> Loại: UNKNOWN (default COMBAT, revealed=" + doorRevealed + ")");
        }

        getParentFragmentManager()
                .beginTransaction()
                .add(R.id.fragment_container, fragment)
                .addToBackStack(null)
                .commit();
    }

    /**
     * Cập nhật HUD (Đã thêm Emojis cho đẹp mắt, giữ nguyên logic lấy dữ liệu)
     */
    public void updateHUD() {
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity != null && mainActivity.currentPlayer != null) {
            Player player = mainActivity.currentPlayer;

            tvDungeonLevel.setText("🏰 TẦNG " + player.dungeonLevel);
            tvHp.setText("❤️ HP: " + player.getCurrentHp() + "/" + player.getMaxHp());
            tvEnergy.setText("⚡ Grit: " + player.getEnergy());
            tvGold.setText("💰 Vàng: " + player.getGold());
            tvRation.setText("🍖 Lương thực: " + player.getRation());
            tvPoison.setText("☠️ Độc: " + player.getPoison());

            if (player.getPoison() >= player.getCurrentHp()) {
                tvPoison.setTextColor(android.graphics.Color.RED);
            } else if (player.getPoison() > 0) {
                tvPoison.setTextColor(android.graphics.Color.parseColor("#9C27B0"));
            } else {
                tvPoison.setTextColor(android.graphics.Color.parseColor("#9C27B0"));
            }

            tvBlessing.setText("✨ Phúc: " + player.getBlessing());
            tvDoom.setText("🔥 Diệt vong: " + player.getDoom());

            if (player.getDoom() >= 5) {
                tvDoom.setTextColor(android.graphics.Color.RED);
            } else {
                tvDoom.setTextColor(android.graphics.Color.parseColor("#FF5555"));
            }

            tvMorality.setText("⚖️ Đạo đức: " + player.getMorality());
            if (player.getMorality() < 0) {
                tvMorality.setTextColor(android.graphics.Color.parseColor("#FF6347"));
            } else {
                tvMorality.setTextColor(android.graphics.Color.parseColor("#87CEEB"));
            }

            tvXp.setText("🌟 XP: " + player.getXp());
            tvDoorsLeft.setText("Cửa còn lại: " + mainActivity.doorDrawDeck.size());
        }
    }
}