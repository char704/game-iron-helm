package com.example.ironhelmmobile;

import android.content.ClipData;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.DragEvent;

import java.util.Random;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * InventoryFragment - Túi đồ toàn màn hình dạng Grid (5 cột)
 * Chức năng:
 * - Hiển thị khu vực trang bị (Silhouette + 4 slot: Head, Body, Primary, Off)
 * - Hiển thị vật phẩm dạng lưới 5 cột, gom nhóm cùng tên (Stacking)
 * - Drag & Drop: Kéo item từ lưới vào slot trang bị hoặc ngược lại
 * - Xử lý đặc biệt: Vũ khí 2 tay (Two-Handed) chiếm cả Primary + Off Hand
 * - Panel chi tiết bên phải khi chọn 1 item
 * - Kiểm tra giới hạn cân nặng, khóa nút Đóng nếu quá tải
 */
public class InventoryFragment extends Fragment {

    private static final String TAG = "INVENTORY";

    // ============ UI - Phần bên trái (Header) ============
    private TextView tvWeightValue;
    private ImageView imgWeightIcon;
    private TextView tvOverweightWarning;
    private TabLayout tabLayoutInventory;
    private RecyclerView rvInventoryGrid;

    // ============ UI - Khu vực Trang bị (Equipment Area) ============
    private FrameLayout slotHead;
    private FrameLayout slotBody;
    private FrameLayout slotPrimary;
    private FrameLayout slotOff;
    private ImageView imgSlotHead;
    private ImageView imgSlotBody;
    private ImageView imgSlotPrimary;
    private ImageView imgSlotOff;

    // ============ UI - Phần bên phải (Chi tiết) ============
    private LinearLayout detailsPanel;
    private TextView tvDetailPlaceholder;
    private ImageView detailsIcon;
    private TextView detailsName;
    private TextView detailsType;
    private TextView detailsDesc;
    private LinearLayout layoutActionButtons;
    private Button btnUse;
    private Button btnDrop;

    // ============ Dữ liệu ============
    private Player player;
    private InventoryGridAdapter adapter;
    private List<StackedItem> currentStackedItems = new ArrayList<>();

    // Item đang được chọn (hiển thị chi tiết)
    private StackedItem selectedStackedItem = null;

    // Tab hiện tại: false = Vật phẩm, true = Kỹ năng
    private boolean isSkillTab = false;

    // Cờ khóa đóng khi quá tải
    public boolean isOverweightLocked = false;

    // ============ Combat State ============
    /** Cờ đánh dấu đang ở trong trận chiến — cấm swap/unequip */
    private boolean isInCombat = false;

    /** Setter để Fragment khác (GameMainFragment) bật cờ combat */
    public void setInCombat(boolean inCombat) {
        this.isInCombat = inCombat;
    }

    // ============ Drag & Drop State ============
    /** Item đang được kéo */
    private StackedItem currentDraggedItem;
    /** Nguồn kéo: "GRID", "SLOT_HEAD", "SLOT_BODY", "SLOT_PRIMARY", "SLOT_OFF" */
    private String dragSource;
    /** View gốc đang kéo (để trả alpha) */
    private View dragSourceView;

    public InventoryFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_inventory, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // ============ 1. Ánh xạ UI ============
        initializeUI(view);

        // ============ 2. Lấy dữ liệu Player ============
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity != null && mainActivity.currentPlayer != null) {
            player = mainActivity.currentPlayer;
        } else {
            Log.e(TAG, "Lỗi: Không tìm thấy Player!");
            Toast.makeText(getContext(), "Error: no player data!", Toast.LENGTH_SHORT).show();
            return;
        }

        // ============ 3. Setup RecyclerView với GridLayoutManager (5 cột) ============
        if (rvInventoryGrid != null) {
            rvInventoryGrid.setLayoutManager(new GridLayoutManager(getContext(), 5));
        } else {
            Log.e(TAG, "rvInventoryGrid is null — layout may be missing or not inflated correctly");
        }

        // Khởi tạo Adapter với listener
        adapter = new InventoryGridAdapter(getContext(), currentStackedItems,
                (stackedItem, position) -> {
                    selectedStackedItem = stackedItem;
                    showItemDetails(stackedItem.item, false, stackedItem.count);
                    detailsPanel.setVisibility(View.VISIBLE);
                });

        // Gán drag listener cho adapter (kéo từ lưới)
        adapter.setOnItemDragListener((item, itemView) -> {
            currentDraggedItem = item;
            dragSource = "GRID";
            dragSourceView = itemView;
            itemView.setAlpha(0.5f);
            Log.d(TAG, "Drag bắt đầu từ GRID: " + item.item.name
                    + " (slot=" + item.item.getEquipSlot() + ")");
        });

        if (rvInventoryGrid != null) {
            rvInventoryGrid.setAdapter(adapter);
        } else {
            Log.e(TAG, "Cannot set adapter: rvInventoryGrid is null");
        }

        // ============ 4. Setup TabLayout ============
        setupTabLayout();

        // ============ 5. Load dữ liệu tab mặc định (Vật phẩm) ============
        isSkillTab = false;
        groupItems(false);
        updateWeightUI();
        updateEquipmentUI();

        // ============ 6. Setup sự kiện nút ============
        setupButtonListeners();

        // ============ 7. Setup Drag & Drop ============
        setupDragAndDrop();
    }

    // =====================================================================
    //  KHỞI TẠO UI
    // =====================================================================

    private void initializeUI(View view) {
        // Phần trái (Header)
        tvWeightValue = view.findViewById(R.id.tvWeightValue);
        imgWeightIcon = view.findViewById(R.id.imgWeightIcon);
        tvOverweightWarning = view.findViewById(R.id.tvOverweightWarning);
        tabLayoutInventory = view.findViewById(getResources().getIdentifier("tabLayoutInventory", "id", requireContext().getPackageName()));
        // Use resource lookup for rvInventoryGrid to avoid build issues if R is out-of-date
        int rvId = getResources().getIdentifier("rvInventoryGrid", "id", requireContext().getPackageName());
        if (rvId != 0) {
            rvInventoryGrid = view.findViewById(rvId);
        } else {
            // If id not found via getIdentifier, leave rvInventoryGrid null to avoid compile-time R reference
            rvInventoryGrid = null;
        }

        // Khu vực Trang bị (Equipment Area)
        slotHead = view.findViewById(R.id.slotHead);
        slotBody = view.findViewById(R.id.slotBody);
        slotPrimary = view.findViewById(R.id.slotPrimary);
        slotOff = view.findViewById(R.id.slotOff);
        imgSlotHead = view.findViewById(R.id.imgSlotHead);
        imgSlotBody = view.findViewById(R.id.imgSlotBody);
        imgSlotPrimary = view.findViewById(R.id.imgSlotPrimary);
        imgSlotOff = view.findViewById(R.id.imgSlotOff);

        // Phần phải (Chi tiết)
        detailsPanel = view.findViewById(R.id.detailsPanel);
        tvDetailPlaceholder = view.findViewById(R.id.tvDetailPlaceholder);
        detailsIcon = view.findViewById(R.id.detailsIcon);
        detailsName = view.findViewById(R.id.detailsName);
        detailsType = view.findViewById(R.id.detailsType);
        detailsDesc = view.findViewById(R.id.detailsDesc);
        btnUse = view.findViewById(R.id.btnUse);
        btnDrop = view.findViewById(R.id.btnDrop);
        layoutActionButtons = view.findViewById(R.id.layoutActionButtons);

        // Click phóng to ảnh trong detail panel
        detailsIcon.setOnClickListener(v -> {
            Object tag = v.getTag();
            if (tag instanceof Integer && (int) tag != 0 && getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showImagePreviewDialog((int) tag);
            }
        });

        // ══════════ Setup Weight Tooltip ══════════
        if (imgWeightIcon != null) {
            imgWeightIcon.setOnClickListener(v -> {
                if (player != null) {
                    int currentWeight = player.getCurrentWeight();
                    int maxWeight = player.getMaxWeight();
                    String tooltipText = "Weight: " + currentWeight + "/" + maxWeight + "\n\n"
                            + "Each item has its own weight\n"
                            + "Each equipped item only: +1 weight\n";
                    TooltipHelper.showTooltip(v.getContext(), v, "Weight System", tooltipText);
                }
            });
        }
    }

    // =====================================================================
    //  TABS
    // =====================================================================

    private void setupTabLayout() {
        if (tabLayoutInventory == null) {
            Log.w(TAG, "tabLayoutInventory is null — skipping tab setup");
            return;
        }

        // Tab labels
        tabLayoutInventory.addTab(tabLayoutInventory.newTab().setText("Items"));
        tabLayoutInventory.addTab(tabLayoutInventory.newTab().setText("Skills"));

        tabLayoutInventory.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                isSkillTab = (tab.getPosition() == 1);
                groupItems(isSkillTab);
                hideItemDetails();
                Log.d(TAG, "Switched tab: " + (isSkillTab ? "Skills" : "Items"));
            }

            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });
    }

    // =====================================================================
    //  NÚT BẤM
    // =====================================================================

    private void setupButtonListeners() {

        // Use button with click SFX + scale animation
        btnUse.setOnClickListener(v -> {
            // Play click SFX
            playSFX("sfx_btn_click");

            // Quick scale animation for click feedback (shrink then restore)
            v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(80).withEndAction(() -> {
                v.animate().scaleX(1f).scaleY(1f).setDuration(80).start();

                // Execute original action after animation started
                if (selectedStackedItem != null && player != null) {
                    useItem(selectedStackedItem);
                }
            }).start();
        });

// Drop button with click SFX + scale animation
        btnDrop.setOnClickListener(v -> {
            // Play click SFX
            playSFX("sfx_btn_click");

            // Quick scale animation for click feedback (shrink then restore)
            v.animate().scaleX(0.95f).scaleY(0.95f).setDuration(80).withEndAction(() -> {
                v.animate().scaleX(1f).scaleY(1f).setDuration(80).start();

                // Execute original action after animation started
                if (selectedStackedItem != null && player != null) {
                    dropItem(selectedStackedItem);
                }
            }).start();
        });


        // ─── Click vào ô trang bị để xem chi tiết ───
        slotHead.setOnClickListener(v -> {
            if (player != null && player.equipment.head != null) {
                selectedStackedItem = null; // Đồ đang mặc, không phải grid item
                showItemDetails(player.equipment.head, true, 1);
                detailsPanel.setVisibility(View.VISIBLE);
            }
        });

        slotBody.setOnClickListener(v -> {
            if (player != null && player.equipment.body != null) {
                selectedStackedItem = null;
                showItemDetails(player.equipment.body, true, 1);
                detailsPanel.setVisibility(View.VISIBLE);
            }
        });

        slotPrimary.setOnClickListener(v -> {
            if (player != null && player.equipment.primaryHand != null) {
                selectedStackedItem = null;
                showItemDetails(player.equipment.primaryHand, true, 1);
                detailsPanel.setVisibility(View.VISIBLE);
            }
        });

        slotOff.setOnClickListener(v -> {
            if (player != null && player.equipment.offHand != null) {
                selectedStackedItem = null;
                showItemDetails(player.equipment.offHand, true, 1);
                detailsPanel.setVisibility(View.VISIBLE);
            }
        });
    }

    // =====================================================================
    //  DRAG & DROP — TOÀN BỘ LOGIC
    // =====================================================================

    /**
     * Thiết lập toàn bộ cơ chế Drag & Drop:
     *  1) Kéo từ Ô Trang bị (Long-click trên slotHead/slotBody/slotPrimary/slotOff)
     *  2) Thả vào Ô Trang bị (OnDragListener trên 4 slot)
     *  3) Thả vào Lưới để Unequip (OnDragListener trên rvInventoryGrid)
     */
    private void setupDragAndDrop() {

        // ──────────────────────────────────────────────
        // 1) KÉO TỪ Ô TRANG BỊ (Long-click trên 4 slot)
        // ──────────────────────────────────────────────
        setupSlotLongClick(slotHead, "SLOT_HEAD", () -> player.equipment.head);
        setupSlotLongClick(slotBody, "SLOT_BODY", () -> player.equipment.body);
        setupSlotLongClick(slotPrimary, "SLOT_PRIMARY", () -> player.equipment.primaryHand);
        setupSlotLongClick(slotOff, "SLOT_OFF", () -> player.equipment.offHand);

        // ──────────────────────────────────────────────
        // 2) THẢ VÀO Ô TRANG BỊ (OnDragListener trên 4 slot)
        // ──────────────────────────────────────────────
        setSlotDropListener(slotHead, "head");
        setSlotDropListener(slotBody, "body");
        setSlotDropListener(slotPrimary, "primary_hand");
        setSlotDropListener(slotOff, "off_hand");

        // ──────────────────────────────────────────────
        // 3) THẢ VÀO LƯỚI ĐỂ UNEQUIP
        // ──────────────────────────────────────────────
        if (rvInventoryGrid != null) {
            rvInventoryGrid.setOnDragListener((v, event) -> {
            switch (event.getAction()) {
                case DragEvent.ACTION_DRAG_STARTED:
                    return true;

                case DragEvent.ACTION_DRAG_ENTERED:
                    v.setBackgroundColor(0xFF3A3A3A); // highlight nhẹ lưới
                    return true;

                case DragEvent.ACTION_DRAG_EXITED:
                    v.setBackgroundColor(0x00000000);
                    return true;

                case DragEvent.ACTION_DROP:
                    v.setBackgroundColor(0x00000000);
                    handleDropToGrid();
                    return true;

                case DragEvent.ACTION_DRAG_ENDED:
                    v.setBackgroundColor(0x00000000);
                    restoreDragSourceAlpha();
                    return true;
            }
            return false;
            });
        } else {
            Log.w(TAG, "rvInventoryGrid is null — cannot set OnDragListener");
        }
    }

    // ─── Helper: Long-click trên slot để bắt đầu kéo ra ───

    /** Functional interface để lấy card từ slot */
    private interface SlotCardGetter {
        GameDataModels.Card get();
    }

    private void setupSlotLongClick(FrameLayout slot, String source, SlotCardGetter getter) {
        slot.setOnLongClickListener(v -> {
            GameDataModels.Card card = getter.get();
            if (card == null) return false; // Slot trống → không kéo

            currentDraggedItem = new StackedItem(card, 1);
            dragSource = source;
            dragSourceView = v;

            ClipData clipData = ClipData.newPlainText(source, "");
            View.DragShadowBuilder shadow = new View.DragShadowBuilder(v);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                v.startDragAndDrop(clipData, shadow, null, 0);
            } else {
                v.startDrag(clipData, shadow, null, 0);
            }

            v.setAlpha(0.5f);
            Log.d(TAG, "Drag bắt đầu từ " + source + ": " + card.name);
            return true;
        });
    }

    // ─── Helper: Listener thả vào 1 slot ───

    /**
     * Gắn OnDragListener cho 1 slot trang bị.
     * @param slotView  FrameLayout của slot
     * @param slotType  Loại slot: "head", "body", "primary_hand", "off_hand"
     */
    private void setSlotDropListener(FrameLayout slotView, String slotType) {
        slotView.setOnDragListener((v, event) -> {
            switch (event.getAction()) {
                case DragEvent.ACTION_DRAG_STARTED:
                    return true;

                case DragEvent.ACTION_DRAG_ENTERED:
                    v.setAlpha(0.6f);
                    return true;

                case DragEvent.ACTION_DRAG_EXITED:
                    v.setAlpha(1.0f);
                    return true;

                case DragEvent.ACTION_DROP:
                    v.setAlpha(1.0f);
                    handleDropToSlot(slotType);
                    return true;

                case DragEvent.ACTION_DRAG_ENDED:
                    v.setAlpha(1.0f);
                    restoreDragSourceAlpha();
                    return true;
            }
            return false;
        });
    }

    // ─── Trả alpha cho view gốc khi drag kết thúc ───

    private void restoreDragSourceAlpha() {
        if (dragSourceView != null) {
            dragSourceView.setAlpha(1.0f);
            dragSourceView = null;
        }
    }

    // =====================================================================
    //  XỬ LÝ THẢ VÀO SLOT (EQUIP)
    // =====================================================================

    /**
     * Xử lý khi thả item vào 1 ô trang bị.
     * Bao gồm:
     *  - Kiểm tra slot hợp lệ
     *  - Logic Two-Handed đặc biệt
     *  - Swap đồ cũ về inventory
     *
     * @param targetSlot Slot đích: "head", "body", "primary_hand", "off_hand"
     */
    private void handleDropToSlot(String targetSlot) {
        if (currentDraggedItem == null || player == null) return;

        GameDataModels.Card card = currentDraggedItem.item;
        String itemSlot = card.getEquipSlot();
        if (itemSlot == null) return;

        // ─── COMBAT CHECK: Cấm swap khi slot đã có đồ ───
        if (isInCombat) {
            GameDataModels.Card existingCard = getEquippedCardInSlot(targetSlot);
            if (existingCard != null) {
                Log.w(TAG, "Combat block: Cannot swap equipment in slot [" + targetSlot + "] during combat.");
                Toast.makeText(getContext(), "Cannot swap equipment during combat!", Toast.LENGTH_SHORT).show();
                return;
            }
            // Thêm check cho two-hand: nếu đang equip two-hand thì cả 2 tay đều occupied
            if ((targetSlot.equals("primary_hand") || targetSlot.equals("off_hand")) && isCurrentlyTwoHanded()) {
                Log.w(TAG, "Combat block: Cannot swap two-handed weapon during combat.");
                Toast.makeText(getContext(), "Cannot swap equipment during combat!", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        // ─── Nếu nguồn kéo là từ chính 1 slot khác, xử lý swap giữa slot ───
        if (dragSource != null && dragSource.startsWith("SLOT_")) {
            handleSlotToSlotDrop(targetSlot, itemSlot, card);
            return;
        }

        // ─── Nguồn kéo từ GRID ───

        // === CASE 1: Item "two_hand" → thả vào Primary hoặc Off đều OK ===
            if (itemSlot.equals("two_hand")) {
            if (!targetSlot.equals("primary_hand") && !targetSlot.equals("off_hand")) {
                Toast.makeText(getContext(), "Two-handed weapons can only be equipped in hands!", Toast.LENGTH_SHORT).show();
                return;
            }
            // Cất đồ đang cầm ở CẢ 2 TAY về inventory
            unequipBothHands();
            // Gán card vào CẢ 2 tay (cùng 1 object)
            player.equipment.primaryHand = card;
            player.equipment.offHand = card;
            // Trừ 1 từ inventory
            removeOneFromInventory(card);
            Log.d(TAG, "✓ Trang bị TWO-HAND: " + card.name);
        }
        // === CASE 2: Item "primary_hand" ===
        else if (itemSlot.equals("primary_hand")) {
            if (!targetSlot.equals("primary_hand")) {
                Toast.makeText(getContext(), "This item can only be equipped to Primary Hand!", Toast.LENGTH_SHORT).show();
                return;
            }
            // Nếu Primary đang cầm two-hand → tháo cả 2 tay
            if (isCurrentlyTwoHanded()) {
                returnTwoHandToInventory();
            } else {
                // Swap bình thường: cất đồ cũ ở Primary
                returnSlotToInventory("primary_hand");
            }
            player.equipment.primaryHand = card;
            removeOneFromInventory(card);
            Log.d(TAG, "✓ Trang bị PRIMARY: " + card.name);
        }
        // === CASE 3: Item "off_hand" ===
        else if (itemSlot.equals("off_hand")) {
            if (!targetSlot.equals("off_hand")) {
                Toast.makeText(getContext(), "This item can only be equipped to Off Hand!", Toast.LENGTH_SHORT).show();
                return;
            }
            // Nếu Off đang cầm two-hand → tháo cả 2 tay
            if (isCurrentlyTwoHanded()) {
                returnTwoHandToInventory();
            } else {
                returnSlotToInventory("off_hand");
            }
            player.equipment.offHand = card;
            removeOneFromInventory(card);
            Log.d(TAG, "✓ Trang bị OFF-HAND: " + card.name);
        }
        // === CASE 4: Item "head" ===
        else if (itemSlot.equals("head")) {
            if (!targetSlot.equals("head")) {
                Toast.makeText(getContext(), "This item can only be equipped to Head!", Toast.LENGTH_SHORT).show();
                return;
            }
            returnSlotToInventory("head");
            player.equipment.head = card;
            removeOneFromInventory(card);
            Log.d(TAG, "✓ Trang bị HEAD: " + card.name);
        }
        // === CASE 5: Item "body" ===
        else if (itemSlot.equals("body")) {
            if (!targetSlot.equals("body")) {
                Toast.makeText(getContext(), "This item can only be equipped to Body!", Toast.LENGTH_SHORT).show();
                return;
            }
            returnSlotToInventory("body");
            player.equipment.body = card;
            removeOneFromInventory(card);
            Log.d(TAG, "✓ Trang bị BODY: " + card.name);
        }
        else {
            Toast.makeText(getContext(), "Cannot equip this item!", Toast.LENGTH_SHORT).show();
            return;
        }

        // Refresh UI
        refreshAllUI();
    }

    /**
     * Xử lý kéo từ 1 slot sang slot khác (VD: swap Primary ↔ Off).
     * Phần lớn case sẽ bị từ chối vì item đã có slot cố định.
     */
    private void handleSlotToSlotDrop(String targetSlot, String itemSlot, GameDataModels.Card card) {
        // Two-hand → thả vào tay kia cũng OK (đã ở cả 2 tay rồi → bỏ qua)
        if (itemSlot.equals("two_hand")) {
            if (targetSlot.equals("primary_hand") || targetSlot.equals("off_hand")) {
                // Đã chiếm cả 2 tay, không cần làm gì
                return;
            }
            Toast.makeText(getContext(), "Two-handed weapons can only be equipped in hands!", Toast.LENGTH_SHORT).show();
            return;
        }

        // Kiểm tra slot phải khớp
            if (!itemSlot.equals(targetSlot)) {
            Toast.makeText(getContext(), "Wrong slot!", Toast.LENGTH_SHORT).show();
            return;
        }
        // Nếu cùng slot → không cần swap
    }

    // =====================================================================
    //  XỬ LÝ THẢ VÀO LƯỚI (UNEQUIP)
    // =====================================================================

    /**
     * Xử lý khi thả item từ slot trang bị xuống lưới → tháo đồ (unequip).
     * LƯU Ý: Nếu tháo two-hand, chỉ add 1 object về inventory, set null CẢ 2 tay.
     */
    private void handleDropToGrid() {
        if (currentDraggedItem == null || player == null) return;

        // Chỉ xử lý nếu nguồn là SLOT
        if (dragSource == null || !dragSource.startsWith("SLOT_")) return;

        // ─── COMBAT CHECK: Cấm tháo đồ khi đang trong trận ───
        if (isInCombat) {
            Log.w(TAG, "Combat block: Cannot unequip items during combat. Source=" + dragSource);
            Toast.makeText(getContext(), "Cannot unequip items during combat!", Toast.LENGTH_SHORT).show();
            return;
        }

        GameDataModels.Card card = currentDraggedItem.item;
        String itemSlot = card.getEquipSlot();

        switch (dragSource) {
            case "SLOT_HEAD":
                if (player.equipment.head != null) {
                    player.addItemToInventory(player.equipment.head);
                    player.equipment.head = null;
                    Log.d(TAG, "✓ Tháo HEAD: " + card.name);
                }
                break;

            case "SLOT_BODY":
                if (player.equipment.body != null) {
                    player.addItemToInventory(player.equipment.body);
                    player.equipment.body = null;
                    Log.d(TAG, "✓ Tháo BODY: " + card.name);
                }
                break;

            case "SLOT_PRIMARY":
                if (isCurrentlyTwoHanded()) {
                    // Tháo two-hand: CHỈ add 1 object, set null CẢ 2 tay
                    returnTwoHandToInventory();
                    Log.d(TAG, "✓ Tháo TWO-HAND (từ Primary): " + card.name);
                } else if (player.equipment.primaryHand != null) {
                    player.addItemToInventory(player.equipment.primaryHand);
                    player.equipment.primaryHand = null;
                    Log.d(TAG, "✓ Tháo PRIMARY: " + card.name);
                }
                break;

            case "SLOT_OFF":
                if (isCurrentlyTwoHanded()) {
                    returnTwoHandToInventory();
                    Log.d(TAG, "✓ Tháo TWO-HAND (từ Off): " + card.name);
                } else if (player.equipment.offHand != null) {
                    player.addItemToInventory(player.equipment.offHand);
                    player.equipment.offHand = null;
                    Log.d(TAG, "✓ Tháo OFF-HAND: " + card.name);
                }
                break;
        }

        refreshAllUI();
    }

    // =====================================================================
    //  HELPER METHODS — TWO-HAND & INVENTORY
    // =====================================================================

    /**
     * Kiểm tra xem tay hiện tại có đang cầm vũ khí 2 tay không.
     * Điều kiện: primaryHand != null VÀ primaryHand == offHand (cùng 1 object).
     */
    private boolean isCurrentlyTwoHanded() {
        return player.equipment.primaryHand != null
                && player.equipment.primaryHand == player.equipment.offHand;
    }

    /**
     * Cất vũ khí 2 tay về inventory — CHỈ add 1 object (tránh nhân bản!).
     * Set null cho CẢ primaryHand và offHand.
     */
    private void returnTwoHandToInventory() {
        if (player.equipment.primaryHand != null) {
            // Chỉ add 1 lần duy nhất (vì primary == off cùng 1 object)
            player.addItemToInventory(player.equipment.primaryHand);
            player.equipment.primaryHand = null;
            player.equipment.offHand = null;
        }
    }

    /**
     * Cất đồ đang ở CẢ 2 TAY về inventory (dùng trước khi gắn two-hand mới).
     * Xử lý cả trường hợp: 2 tay cầm 2 item 1-tay khác nhau.
     */
    private void unequipBothHands() {
        if (isCurrentlyTwoHanded()) {
            // Đang cầm two-hand → chỉ trả 1 object
            returnTwoHandToInventory();
        } else {
            // Cầm 2 item riêng biệt
            if (player.equipment.primaryHand != null) {
                player.addItemToInventory(player.equipment.primaryHand);
                player.equipment.primaryHand = null;
            }
            if (player.equipment.offHand != null) {
                player.addItemToInventory(player.equipment.offHand);
                player.equipment.offHand = null;
            }
        }
    }

    /**
     * Cất đồ cũ ở 1 slot cụ thể về inventory rồi set null.
     * @param slotType "head", "body", "primary_hand", "off_hand"
     */
    private void returnSlotToInventory(String slotType) {
        GameDataModels.Card old = null;
        switch (slotType) {
            case "head":
                old = player.equipment.head;
                player.equipment.head = null;
                break;
            case "body":
                old = player.equipment.body;
                player.equipment.body = null;
                break;
            case "primary_hand":
                old = player.equipment.primaryHand;
                player.equipment.primaryHand = null;
                break;
            case "off_hand":
                old = player.equipment.offHand;
                player.equipment.offHand = null;
                break;
        }
        if (old != null) {
            player.addItemToInventory(old);
            Log.d(TAG, "Cất đồ cũ về inventory: " + old.name);
        }
    }

    /**
     * Trả về Card hiện đang được trang bị ở slot chỉ định, hoặc null nếu slot trống.
     * @param slotType "head", "body", "primary_hand", "off_hand"
     */
    private GameDataModels.Card getEquippedCardInSlot(String slotType) {
        if (player == null || player.equipment == null) return null;
        switch (slotType) {
            case "head":          return player.equipment.head;
            case "body":          return player.equipment.body;
            case "primary_hand":  return player.equipment.primaryHand;
            case "off_hand":      return player.equipment.offHand;
            default:              return null;
        }
    }

    /**
     * Xóa 1 bản sao của card khỏi inventory (sau khi trang bị).
     * Tìm theo tên + class type để xóa đúng.
     */
    private void removeOneFromInventory(GameDataModels.Card card) {
        if (card == null) return;
        List<GameDataModels.Card> inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            GameDataModels.Card c = inv.get(i);
            if (c.name != null && c.name.equals(card.name)
                    && c.getClass().equals(card.getClass())) {
                inv.remove(i);
                return;
            }
        }
    }

    // =====================================================================
    //  CẬP NHẬT UI TRANG BỊ
    // =====================================================================

    /**
     * Cập nhật hình ảnh trên 4 ô trang bị từ player.equipment.
     * Nếu two-hand (primaryHand == offHand), hiện CÙNG ẢNH lên cả 2 slot.
     */
    private void updateEquipmentUI() {
        if (player == null) return;

        setSlotImage(imgSlotHead, player.equipment.head);
        setSlotImage(imgSlotBody, player.equipment.body);
        setSlotImage(imgSlotPrimary, player.equipment.primaryHand);
        setSlotImage(imgSlotOff, player.equipment.offHand);
    }

    /**
     * Set ảnh cho 1 ImageView slot. Nếu card == null → xóa ảnh.
     * Ưu tiên ảnh br_ (tách nền), fallback sang ảnh gốc.
     */
    private void setSlotImage(ImageView imgView, GameDataModels.Card card) {
        if (card == null || card.imageName == null || card.imageName.isEmpty()) {
            imgView.setImageDrawable(null);
            return;
        }
        String brImageName = "br_" + card.imageName.toLowerCase();
        int brResId = getResources().getIdentifier(
                brImageName, "drawable", requireContext().getPackageName());
        int originalResId = getResources().getIdentifier(
                card.imageName, "drawable", requireContext().getPackageName());
        int displayResId = brResId != 0 ? brResId : originalResId;
        if (displayResId != 0) {
            imgView.setImageResource(displayResId);
        } else {
            imgView.setImageResource(android.R.drawable.ic_menu_gallery);
        }
    }

    /**
     * Refresh toàn bộ UI sau khi thay đổi trang bị / inventory.
     */
    private void refreshAllUI() {
        updateEquipmentUI();
        groupItems(isSkillTab);
        updateWeightUI();
        hideItemDetails();
    }

    /**
     * Equip a Loot item that was used from the inventory grid.
     * Handles two-hand logic, swapping with existing equipped items, and avoids duplication.
     * @param loot Loot item to equip (must be in inventory)
     * @return true if equipped successfully
     */
    private boolean equipFromGrid(GameDataModels.LootData loot) {
        if (loot == null || player == null) return false;

        String itemSlot = loot.getEquipSlot();
        if (itemSlot == null) return false;

        // Combat checks: do not allow swapping when in combat if target slot occupied
        if (isInCombat) {
            GameDataModels.Card existing = null;
            switch (itemSlot) {
                case "primary_hand": existing = player.equipment.primaryHand; break;
                case "off_hand": existing = player.equipment.offHand; break;
                case "body": existing = player.equipment.body; break;
                case "head": existing = player.equipment.head; break;
                case "two_hand": existing = player.equipment.primaryHand; break;
            }
            if (existing != null) {
                Toast.makeText(getContext(), "Cannot swap equipment during combat!", Toast.LENGTH_SHORT).show();
                return false;
            }
        }

        // === two_hand ===
        if ("two_hand".equals(itemSlot)) {
            // Only equip to hands; unequip current hands (both) first
            unequipBothHands();
            player.equipment.primaryHand = loot;
            player.equipment.offHand = loot;
            removeOneFromInventory(loot);
            Log.d(TAG, "✓ Equipped TWO-HAND via Use: " + loot.name);
            return true;
        }

        // === primary_hand ===
        if ("primary_hand".equals(itemSlot)) {
            if (isCurrentlyTwoHanded()) {
                // current two-hand -> return it to inventory
                returnTwoHandToInventory();
            } else {
                // swap: return existing primary to inventory if any
                returnSlotToInventory("primary_hand");
            }
            player.equipment.primaryHand = loot;
            removeOneFromInventory(loot);
            Log.d(TAG, "✓ Equipped PRIMARY via Use: " + loot.name);
            return true;
        }

        // === off_hand ===
        if ("off_hand".equals(itemSlot)) {
            if (isCurrentlyTwoHanded()) {
                returnTwoHandToInventory();
            } else {
                returnSlotToInventory("off_hand");
            }
            player.equipment.offHand = loot;
            removeOneFromInventory(loot);
            Log.d(TAG, "✓ Equipped OFF-HAND via Use: " + loot.name);
            return true;
        }

        // === body ===
        if ("body".equals(itemSlot)) {
            returnSlotToInventory("body");
            player.equipment.body = loot;
            removeOneFromInventory(loot);
            Log.d(TAG, "✓ Equipped BODY via Use: " + loot.name);
            return true;
        }

        // === head ===
        if ("head".equals(itemSlot)) {
            returnSlotToInventory("head");
            player.equipment.head = loot;
            removeOneFromInventory(loot);
            Log.d(TAG, "✓ Equipped HEAD via Use: " + loot.name);
            return true;
        }

        return false;
    }

    // =====================================================================
    //  GOM NHÓM ITEMS (STACKING)
    // =====================================================================

    /**
     * Gom nhóm các vật phẩm trong inventory thành danh sách StackedItem.
     * Lọc theo tab: Vật phẩm (Loot/Potion) hoặc Kỹ năng (Skill).
     */
    private void groupItems(boolean isSkillTab) {
        if (player == null) return;

        List<GameDataModels.Card> allItems = player.getInventory();
        Map<String, StackedItem> groupMap = new LinkedHashMap<>();

        for (GameDataModels.Card card : allItems) {
            boolean shouldInclude;

            if (isSkillTab) {
                shouldInclude = (card instanceof GameDataModels.SkillData);
            } else {
                shouldInclude = (card instanceof GameDataModels.LootData)
                        || (card instanceof GameDataModels.PotionData);
            }

            if (shouldInclude) {
                String key = card.name;
                if (groupMap.containsKey(key)) {
                    groupMap.get(key).count++;
                } else {
                    groupMap.put(key, new StackedItem(card, 1));
                }
            }
        }

        currentStackedItems = new ArrayList<>(groupMap.values());
        adapter.updateData(currentStackedItems);

        Log.d(TAG, "Gom nhóm xong: " + currentStackedItems.size() + " loại"
                + " (Tab: " + (isSkillTab ? "Kỹ năng" : "Vật phẩm") + ")");
    }

    // =====================================================================
    //  CÂN NẶNG
    // =====================================================================

    private void updateWeightUI() {
        if (player == null) return;

        int currentWeight = player.getCurrentWeight();
        int maxWeight = player.getMaxWeight();
        // Show only numeric weight in the small right-side TextView (e.g. "3/14")
        if (tvWeightValue != null) {
            tvWeightValue.setText(currentWeight + "/" + maxWeight);
        }

        if (player.isOverweight()) {
            tvOverweightWarning.setVisibility(View.VISIBLE);
            isOverweightLocked = true;
            if (tvWeightValue != null) tvWeightValue.setTextColor(0xFFFF4444);
            Log.d(TAG, "⚠ Quá tải! Weight: " + currentWeight + "/" + maxWeight);
        } else {
            tvOverweightWarning.setVisibility(View.INVISIBLE);
            isOverweightLocked = false;
            if (tvWeightValue != null) tvWeightValue.setTextColor(0xFF4A148C );
        }
    }

    // =====================================================================
    //  CHI TIẾT VẬT PHẨM
    // =====================================================================

    /**
     * Hiển thị chi tiết vật phẩm lên panel bên phải.
     *
     * @param item       Card cần hiển thị
     * @param isEquipped true nếu đang trang bị (ẩn nút Dùng/Vứt), false nếu trong lưới
     * @param count      Số lượng (dùng cho hiển thị stacking)
     */
    private void showItemDetails(GameDataModels.Card item, boolean isEquipped, int count) {
        if (item == null) return;

        detailsPanel.setVisibility(View.VISIBLE);
        tvDetailPlaceholder.setVisibility(View.GONE);

        // Set ảnh (ưu tiên br_ tách nền, fallback sang gốc)
        if (item.imageName != null && !item.imageName.isEmpty()) {
            String brImageName = "br_" + item.imageName.toLowerCase();
            int brResId = getResources().getIdentifier(
                    brImageName, "drawable", requireContext().getPackageName());
            int originalResId = getResources().getIdentifier(
                    item.imageName, "drawable", requireContext().getPackageName());
            int displayResId = brResId != 0 ? brResId : originalResId;
            if (displayResId != 0) {
                detailsIcon.setImageResource(displayResId);
                // Lưu ảnh GỐC cho preview dialog (click phóng to xem artwork đầy đủ)
                detailsIcon.setTag(originalResId != 0 ? originalResId : displayResId);
            } else {
                detailsIcon.setImageResource(android.R.drawable.ic_menu_gallery);
                detailsIcon.setTag(0);
            }
        }

        // Set tên
        if (count > 1) {
            detailsName.setText(item.name + " (x" + count + ")");
        } else {
            detailsName.setText(item.name);
        }

        // Set loại và mô tả
            if (item instanceof GameDataModels.LootData) {
            GameDataModels.LootData loot = (GameDataModels.LootData) item;
            // Translated: "Loot | Slot: X | Weight: Y"
            detailsType.setText("Loot | Slot: " + loot.slot + " | Weight: " + loot.weight);
            detailsDesc.setText(loot.eff1 != null ? loot.eff1 : "No description.");
        } else if (item instanceof GameDataModels.PotionData) {
            GameDataModels.PotionData potion = (GameDataModels.PotionData) item;
            // Translated: "Potion | Weight: Y"
            detailsType.setText("Potion | Weight: " + potion.weight);
            detailsDesc.setText(potion.eff1 != null ? potion.eff1 : "No description.");
        } else if (item instanceof GameDataModels.SkillData) {
            GameDataModels.SkillData skill = (GameDataModels.SkillData) item;
            detailsType.setText("Skill | Weight: 0");
            detailsDesc.setText(skill.eff1 != null ? skill.eff1 : "No description.");
        } else {
            detailsType.setText("Unknown");
            detailsDesc.setText("");
        }

        // Cấu hình nút hành động
        if (isEquipped) {
            // Đồ đang mặc → ẩn nút (muốn vứt/dùng phải tháo ra trước)
            layoutActionButtons.setVisibility(View.GONE);
        } else if (item instanceof GameDataModels.SkillData || isSkillTab) {
            // Skill tab / Skill item → hide both Use and Drop buttons
            layoutActionButtons.setVisibility(View.GONE);
//            layoutActionButtons.setVisibility(View.VISIBLE);
//            btnUse.setVisibility(View.GONE);
//            btnDrop.setVisibility(View.GONE);
        } else {
            // Normal items (Loot, Potion, Equipment) → show both buttons
            layoutActionButtons.setVisibility(View.VISIBLE);
            btnUse.setVisibility(View.VISIBLE);
            btnDrop.setVisibility(View.VISIBLE);
            btnUse.setText("USE");

            // Cursed Horn (loot_49): cannot be dropped
            if ("loot_49".equals(item.id)) {
                btnDrop.setVisibility(View.GONE);
            }
        }
    }

    private void hideItemDetails() {
        detailsPanel.setVisibility(View.INVISIBLE);
        tvDetailPlaceholder.setVisibility(View.VISIBLE);
        selectedStackedItem = null;
        adapter.clearSelection();
    }

    // =====================================================================
    //  SỬ DỤNG VẬT PHẨM
    // =====================================================================

    /**
     * Xử lý sử dụng 1 vật phẩm.
     * - PotionData: Áp dụng hiệu ứng → xóa khỏi inventory → chuyển vào Discard.
     * - Các loại khác: Hiện Toast tạm (TODO: logic cụ thể sau).
     */
    private void useItem(StackedItem stackedItem) {
        GameDataModels.Card item = stackedItem.item;

        if (item instanceof GameDataModels.PotionData) {
            // ─── Sử dụng Potion ───
            GameDataModels.PotionData potion = (GameDataModels.PotionData) item;
            // Áp dụng hiệu ứng theo tên; applyPotionEffect sẽ xử lý việc xóa khỏi inventory và đưa vào potionDiscardDeck
            boolean applied = applyPotionEffect(potion);

            if (applied) {
                // Play drinking SFX
                playSFX("sfx_drink_potion");
                Toast.makeText(getContext(), "Used: " + item.name, Toast.LENGTH_SHORT).show();

                // Refresh UI
                hideItemDetails();
                groupItems(isSkillTab);
                updateWeightUI();
            } else {
                // Potion không dùng được ngoài combat
                Toast.makeText(getContext(), "Cannot use here: " + item.name, Toast.LENGTH_SHORT).show();
            }
        } else if (item instanceof GameDataModels.LootData) {
            GameDataModels.LootData loot = (GameDataModels.LootData) item;

            // If this loot is an equippable item (two_hand, primary_hand, off_hand, body, head), equip it
            String equipSlot = loot.getEquipSlot();
            if (equipSlot != null && (equipSlot.equals("two_hand") || equipSlot.equals("primary_hand")
                    || equipSlot.equals("off_hand") || equipSlot.equals("body") || equipSlot.equals("head"))) {
                boolean equipped = equipFromGrid(loot);
                if (equipped) {
                    Toast.makeText(getContext(), "Equipped: " + item.name, Toast.LENGTH_SHORT).show();
                    refreshAllUI();
                    updateHUD();
                } else {
                    // equipFromGrid will show appropriate Toast/log when it fails
                }
                return;
            }

            // ─── Sử dụng Consumable Loot ───
            boolean applied = applyLootConsumableEffect(loot);

            if (applied) {
                Toast.makeText(getContext(), "Used: " + item.name, Toast.LENGTH_SHORT).show();
                hideItemDetails();
                groupItems(isSkillTab);
                updateWeightUI();
                updateHUD();
            } else {
                Toast.makeText(getContext(), "Cannot use: " + item.name, Toast.LENGTH_SHORT).show();
            }
        } else {
            // Các loại khác (Skill) — không sử dụng được
            Toast.makeText(getContext(),
                    "Use: " + item.name + " (no effect yet)",
                    Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Apply consumable Loot item effect and discard it.
     * @return true if the item was successfully used
     */
    private boolean applyLootConsumableEffect(GameDataModels.LootData loot) {
        if (loot == null || loot.id == null || player == null) return false;

        MainActivity mainActivity = (MainActivity) getActivity();
        Random random = new Random();

        switch (loot.id) {

            // ── Consumables changed: these items now permanently increase Max HP by 1 ──
            case "loot_15": // Rations
            case "loot_16": // Trail Mix
            case "loot_24": // Jerky
                // Permanently increase Max HP and also heal current HP by 1
                player.modifyMaxHp(1);
                player.modifyHp(1);
                playSFX("sfx_eat");
                Log.d(TAG, "✓ " + loot.name + ": +1 Max HP, +1 HP");
                break;

            // ── Wrenna's Remedy: +4 HP, +2 Energy, +1 Poison ──
            case "loot_46":
                player.modifyHp(4);
                player.modifyEnergy(2);
                player.modifyPoison(1);
                Log.d(TAG, "✓ Wrenna's Remedy: +4 HP, +2 Energy, +1 Poison");
                break;

            // ── Helgen's Elixir: +3 HP, +3 Energy, -2 Poison ──
            case "loot_58":
                player.modifyHp(3);
                player.modifyEnergy(3);
                player.modifyPoison(-2);
                playSFX("sfx_drink_potion");
                Log.d(TAG, "✓ Helgen's Elixir: +3 HP, +3 Energy, -2 Poison");
                break;

            // ── Dusk Shroom: +2 Energy, +2 HP,+1 Blessing ──
            case "loot_63":
                player.modifyEnergy(2);
                player.modifyHp(2);
                player.modifyBlessing(1);
                playSFX("sfx_eat");
                Log.d(TAG, "✓ Dusk Shroom: +2 Energy, +2 HP,+1 Blessing");
                break;

            // ── Hulnot's Brew: +4 Energy ──
            case "loot_70":
                player.modifyEnergy(4);
                playSFX("sfx_drink_potion");
                Log.d(TAG, "✓ Hulnot's Brew: +4 Energy");
                break;

            // ── Potion of Luck: -2 XP, 50% chance learn 2 skills + 2 Max HP, or learn 1 skill ──
            case "loot_77":
                if (player.xp < 2) {
                    Toast.makeText(getContext(), "Not enough XP! (Need 3)", Toast.LENGTH_SHORT).show();
                    return false;
                }
                player.addXp(-2);
                if (mainActivity != null) {
                    boolean lucky = random.nextBoolean();
                    if (lucky) {
                        // Option 1: Learn 2 skills + 2 Max HP
                        drawAndLearnRandomSkill(mainActivity);
                        drawAndLearnRandomSkill(mainActivity);
                        Log.d(TAG, "✓ Potion of Luck (Lucky!): Learned 2 skills ");
                        Toast.makeText(getContext(), "Lucky! Learned 2 skills", Toast.LENGTH_SHORT).show();
                    } else {
                        // Option 2: Learn 1 skill
                        player.modifyMaxHp(2);
                        Log.d(TAG, "✓ Potion of Luck: +2 Max HP");
                        Toast.makeText(getContext(), "Get +2 Max HP", Toast.LENGTH_SHORT).show();
                    }
                }
                break;

            // ── Sharpening Stone: -2 XP, +4 Max Weight (permanent) ──
            case "loot_80":
                if (player.xp < 2) {
                    Toast.makeText(getContext(), "Not enough XP! (Need 2)", Toast.LENGTH_SHORT).show();
                    return false;
                }
                player.addXp(-2);
                player.modifyMaxWeight(4);
                Log.d(TAG, "✓ Sharpening Stone: -2 XP, +4 Max Weight");
                break;

            // ── Witches' Bread: Lose all Blessings, heal HP & Energy equal to 2x Blessings lost ──
            case "loot_83":
                int blessingsLost = player.getBlessing();
                if (blessingsLost <= 0) {
                    Toast.makeText(getContext(), "No Blessings to sacrifice!", Toast.LENGTH_SHORT).show();
                    return false;
                }
                player.blessing = 0;
                player.modifyHp(blessingsLost*2);
                player.modifyEnergy(blessingsLost*2);
                playSFX("sfx_eat");
                Log.d(TAG, "✓ Witches' Bread: Lost " + blessingsLost + " Blessings, +" + blessingsLost + " HP, +" + blessingsLost + " Energy");
                break;

            // ── Dragon dung: random 6-10 Gold──
            case "loot_90":
                int goldRoll = random.nextInt(4) + 7;
                player.modifyGold(goldRoll);
                Log.d(TAG, "✓ Dragon dung: +" + goldRoll + " Gold (d6).");
                break;

            // ── Heart of Capsule: -2 XP → +6 HP, +6 Max HP ──
            case "loot_92":
                if (player.xp < 2) {
                    Toast.makeText(getContext(), "Not enough XP! (Need 2)", Toast.LENGTH_SHORT).show();
                    return false;
                }
                player.addXp(-2);
                player.modifyMaxHp(6);
                player.modifyHp(6);
                Log.d(TAG, "Heart of Capsule: -2 XP, +6 Max HP, +6 HP");
                break;

            // ── Golden Morel (loot_91): Eat to heal full health ──
            case "loot_91":
                player.modifyHp(player.getMaxHp());
                playSFX("sfx_eat");
                Log.d(TAG, "✓ Golden Morel: Healed to full HP (" + player.getCurrentHp() + "/" + player.getMaxHp() + ")");
                break;

            // ── Flask (loot_68): Heal 2 HP, once per level. NOT discarded. ──
            case "loot_68":
                if (!player.usedItemsThisLevel.contains("loot_68")) {
                    player.modifyHp(2);
                    playSFX ("sfx_drink_potion");
                    player.usedItemsThisLevel.add("loot_68");
                    Log.d(TAG, "✓ Flask used: +2 HP");
                    Toast.makeText(getContext(), "🍶 Flask used! +2 HP.", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(getContext(), "Your Flask is empty!", Toast.LENGTH_SHORT).show();
                    return false;
                }
                // Flask is NOT consumed — skip discardLootItem
                updateHUD();
                return true;

            default:
                // Not a consumable loot
                return false;
        }

        // Discard the used item
        discardLootItem(loot, mainActivity);
        return true;
    }

    /**
     * Draw a random skill from skillDrawDeck and add it directly to player inventory.
     */
    private void drawAndLearnRandomSkill(MainActivity mainActivity) {
        // Reshuffle if draw deck is empty
        if (mainActivity.skillDrawDeck.isEmpty() && !mainActivity.skillDiscardDeck.isEmpty()) {
            mainActivity.skillDrawDeck.addAll(mainActivity.skillDiscardDeck);
            mainActivity.skillDiscardDeck.clear();
            java.util.Collections.shuffle(mainActivity.skillDrawDeck);
        }
        if (!mainActivity.skillDrawDeck.isEmpty()) {
            GameDataModels.SkillData skill = mainActivity.skillDrawDeck.remove(0);
            player.addItemToInventory(skill);
            Log.d(TAG, "✓ Learned skill: " + skill.name);
        } else {
            Log.d(TAG, "⚠ No skills available to learn!");
        }
    }

    /**
     * Remove a loot item from inventory and move it to the loot discard deck.
     */
    private void discardLootItem(GameDataModels.LootData loot, MainActivity mainActivity) {
        GameDataModels.Card removed = removeAndReturnFromInventory(loot);
        if (removed != null && mainActivity != null) {
            mainActivity.moveItemToDiscard(removed);
            Log.d(TAG, "✓ Discarded loot: " + removed.name);
        }
    }

    /**
     * Áp dụng hiệu ứng potion dựa trên tên.
     * Mở rộng thêm case khi cần.
     */
    private boolean applyPotionEffect(GameDataModels.PotionData potion) {
        if (potion == null || potion.name == null) return false;

        MainActivity mainActivity = (MainActivity) getActivity();

        switch (potion.name) {
            case "Health Potion": {
                int healAmount = 4;
                if (player != null && player.equipment.head != null
                        && "Circlet".equals(player.equipment.head.name)) {
                    healAmount += 2;
                    Log.d(TAG, "Circlet bonus: +2 HP khi dùng Health Potion");
                }
                if (player != null) player.modifyHp(healAmount);
                // ══════════ SKILL: Fortitude (skill_15) — +1 HP when using Health Potion ══════════
                if (player != null && player.hasSkill("skill_15")) {
                    player.modifyHp(2);
                    Log.d(TAG, "💪 Fortitude: +1 bonus HP from Health Potion");
                }
                // Mortar and Pestle (loot_35): +1 HP when using Health Potion
                if (player != null && player.hasItem("loot_35")) {
                    player.modifyHp(1);
                    Log.d(TAG, "🧪 Mortar and Pestle: +1 bonus HP from Health Potion");
                }
                Log.d(TAG, "✓ Health Potion: Hồi " + healAmount + " HP");
                updateHUD();
                break;
            }

            case "Antidote": {
                // ══════════ SKILL: Herbalism (skill_11) — clear ALL Poison instead of 3 ══════════
                if (player != null && player.hasSkill("skill_11")) {
                    player.setPoison(0);
                    Log.d(TAG, "🌿 Herbalism: Antidote clears ALL Poison!");
                } else {
                    if (player != null) player.modifyPoison(-3);
                    Log.d(TAG, "✓ Antidote: Giảm 3 Poison");
                }
                updateHUD();
                break;
            }

            case "Energy Potion": {
                if (player != null) player.modifyEnergy(2);
                Log.d(TAG, "✓ Energy Potion: +2 Energy");
                updateHUD();
                break;
            }

            // Combat-only potions
            case "Holy Water":
            case "Ice Shard":
            case "Spark Bomb":
                Log.e(TAG, "Chỉ có thể dùng trong chiến đấu! Potion: " + potion.name);
                return false;

            default:
                Log.d(TAG, "Dùng potion: " + potion.name + " (hiệu ứng chưa cài đặt)");
                break;
        }

        // Nếu tới đây nghĩa là potion đã được áp dụng ngoài combat → xóa khỏi inventory và đưa vào potionDiscardDeck
        GameDataModels.Card removed = removeAndReturnFromInventory(potion);
        if (removed != null && mainActivity != null) {
            mainActivity.potionDiscardDeck.add((GameDataModels.PotionData) removed);
            Log.d(TAG, "✓ Đưa potion vào potionDiscardDeck: " + removed.name);
        }

        return true;
    }

    // =====================================================================
    //  VỨT ĐỒ
    // =====================================================================

    /**
     * Xử lý vứt 1 vật phẩm:
     * 1. Kiểm tra item có đang TRANG BỊ trên người không → gỡ ra trước.
     * 2. Xóa 1 bản sao khỏi player.inventory.
     * 3. Chuyển item đó vào Discard Deck (moveItemToDiscard).
     * 4. Refresh UI.
     */
    private void dropItem(StackedItem stackedItem) {
        GameDataModels.Card targetItem = stackedItem.item;

        // ─── Bước 1: Gỡ khỏi Equipment nếu đang mặc ───
        GameDataModels.Card unequippedItem = unequipIfWearing(targetItem);

        // ─── Bước 2: Xóa 1 bản sao khỏi inventory ───
        GameDataModels.Card removedItem;
        if (unequippedItem != null) {
            // Đã gỡ từ equipment → dùng chính object đó
            removedItem = unequippedItem;
        } else {
            // Tìm và xóa từ inventory
            removedItem = removeAndReturnFromInventory(targetItem);
        }

        if (removedItem != null) {
            // ─── Bước 3: Chuyển vào Discard Deck ───
            MainActivity mainActivity = (MainActivity) getActivity();
            if (mainActivity != null) {
                mainActivity.moveItemToDiscard(removedItem);
            }

            Toast.makeText(getContext(), "Dropped: " + targetItem.name, Toast.LENGTH_SHORT).show();
            Log.d(TAG, "✓ Đã vứt → Discard: " + targetItem.name);

            // ─── Bước 4: Refresh UI ───
            hideItemDetails();
            groupItems(isSkillTab);
            updateWeightUI();
            updateEquipmentUI();
        } else {
            Toast.makeText(getContext(), "No item found to drop!", Toast.LENGTH_SHORT).show();
        }
    }

    /**
     * Kiểm tra item có đang trang bị không → nếu có thì gỡ ra và trả về object.
     * Xử lý cả two-hand: gỡ set null CẢ 2 tay, trả về 1 object duy nhất.
     *
     * @return Card object đã gỡ, hoặc null nếu item không đang trang bị
     */
    private GameDataModels.Card unequipIfWearing(GameDataModels.Card target) {
        if (target == null || player == null) return null;

        // Kiểm tra Head
        if (player.equipment.head != null
                && player.equipment.head.name.equals(target.name)
                && player.equipment.head.getClass().equals(target.getClass())) {
            GameDataModels.Card removed = player.equipment.head;
            player.equipment.head = null;
            Log.d(TAG, "Gỡ trang bị HEAD: " + removed.name);
            return removed;
        }

        // Kiểm tra Body
        if (player.equipment.body != null
                && player.equipment.body.name.equals(target.name)
                && player.equipment.body.getClass().equals(target.getClass())) {
            GameDataModels.Card removed = player.equipment.body;
            player.equipment.body = null;
            Log.d(TAG, "Gỡ trang bị BODY: " + removed.name);
            return removed;
        }

        // Kiểm tra Primary Hand (bao gồm two-hand)
        if (player.equipment.primaryHand != null
                && player.equipment.primaryHand.name.equals(target.name)
                && player.equipment.primaryHand.getClass().equals(target.getClass())) {
            GameDataModels.Card removed = player.equipment.primaryHand;
            if (isCurrentlyTwoHanded()) {
                // Two-hand: set null CẢ 2 tay, trả 1 object
                player.equipment.primaryHand = null;
                player.equipment.offHand = null;
                Log.d(TAG, "Gỡ trang bị TWO-HAND: " + removed.name);
            } else {
                player.equipment.primaryHand = null;
                Log.d(TAG, "Gỡ trang bị PRIMARY: " + removed.name);
            }
            return removed;
        }

        // Kiểm tra Off Hand (nếu không phải two-hand đã xử lý ở trên)
        if (player.equipment.offHand != null
                && player.equipment.offHand.name.equals(target.name)
                && player.equipment.offHand.getClass().equals(target.getClass())) {
            GameDataModels.Card removed = player.equipment.offHand;
            player.equipment.offHand = null;
            Log.d(TAG, "Gỡ trang bị OFF-HAND: " + removed.name);
            return removed;
        }

        return null; // Không đang trang bị
    }

    /**
     * Tìm và xóa 1 bản sao của card khỏi inventory, TRẢ VỀ object đã xóa.
     * Dùng cho cả dropItem và useItem để có object chuyển vào Discard.
     *
     * @return Card object đã xóa, hoặc null nếu không tìm thấy
     */
    private GameDataModels.Card removeAndReturnFromInventory(GameDataModels.Card target) {
        if (target == null) return null;
        List<GameDataModels.Card> inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            GameDataModels.Card c = inv.get(i);
            if (c.name != null && c.name.equals(target.name)
                    && c.getClass().equals(target.getClass())) {
                return inv.remove(i);
            }
        }
        return null;
    }

    /**
     * Update the HUD on the parent GameMainFragment (if available).
     */
    private void updateHUD() {
        Fragment parent = getParentFragment();
        if (parent instanceof GameMainFragment) {
            ((GameMainFragment) parent).updateHUD();
        }
    }

    /**
     * Convenience wrapper to play a sound effect via MainActivity.soundManager if available.
     * Use this inside the fragment to simplify SFX calls.
     * @param name sound key (e.g. "sfx_btn_click", "sfx_drink_potion")
     */
    private void playSFX(String name) {
        MainActivity ma = (MainActivity) getActivity();
        if (ma != null && ma.soundManager != null) {
            try {
                ma.soundManager.playSFX(name);
            } catch (Exception ignored) {
                // Ignore sound playback exceptions to avoid crashing UI flows
            }
        }
    }
}
