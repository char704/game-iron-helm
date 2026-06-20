package com.example.ironhelmmobile;

import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import java.util.List;

/**
 * MerchantFragment - Màn hình thương nhân (Mua / Bán)
 * Giao diện ĐẢO NGƯỢC: Chi tiết bên TRÁI, Lưới bên PHẢI.
 * Tab MUA: hiển thị hàng cửa hàng (shopItems), cho phép mua.
 * Tab BÁN: hiển thị inventory người chơi, cho phép bán lấy 1 vàng.
 * Khi rời đi, tất cả hàng còn lại trong shop sẽ bị discard.
 */
public class MerchantFragment extends Fragment {

    private static final String TAG = "MERCHANT";

    // ============ UI — Vùng Phải (Chi tiết) ============
    private LinearLayout detailsPanel;
    private LinearLayout tvDetailPlaceholder;
    private ImageView detailsIcon;
    private TextView detailsName;
    private TextView detailsType;
    private TextView detailsDesc;

    // ============ UI — Nút bấm ============
    private LinearLayout btnBuy;
    private LinearLayout btnSell;
    private LinearLayout btnLeaveMerchant;
    private TextView tvBuy;
    private TextView tvSell;
    private TextView tvMerchantGold;

    // ============ UI — Vùng Giữa (Tab & Grid) ============
    private TabLayout tabMerchant;
    private RecyclerView rvMerchantGrid;
    // imgGridBackground removed from layout. Keep a null field to avoid compile errors
    // existing runtime checks (imgGridBackground != null) will prevent usage.
    private ImageView imgGridBackground;

    // ============ Dữ liệu ============
    private Player player;
    private MainActivity mainActivity;

    /** Danh sách hàng hóa cửa hàng (rút từ deck khi khởi tạo) */
    private List<GameDataModels.Card> shopItems = new ArrayList<>();

    /** Item đang được chọn hiển thị chi tiết */
    private GameDataModels.Card selectedItem = null;

    /** Tab hiện tại: false = MUA, true = BÁN */
    private boolean isSellTab = false;

    /** Adapter cho RecyclerView */
    private MerchantGridAdapter adapter;

    public MerchantFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_merchant, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "MerchantFragment đã được khởi tạo");

        // ============ 1. Lấy dữ liệu ============
        mainActivity = (MainActivity) getActivity();
        if (mainActivity != null && mainActivity.currentPlayer != null) {
            player = mainActivity.currentPlayer;
        } else {
            Log.e(TAG, "Error: Player not found!");
            Toast.makeText(getContext(), "Error: No player data!", Toast.LENGTH_SHORT).show();
            return;
        }

        // ============ 2. Ánh xạ UI ============
        initializeUI(view);

        // ============ 3. Khởi tạo hàng hóa cửa hàng (CHỈ KHI CHƯA CÓ) ============
        if (shopItems.isEmpty()) {
            initializeShop();
        } else {
            Log.d(TAG, "♻ Giữ nguyên hàng hóa đã rút: " + shopItems.size() + " món");
        }

        // ============ 4. Setup RecyclerView (GridLayoutManager 4 cột) ============
        rvMerchantGrid.setLayoutManager(new GridLayoutManager(getContext(), 3));
        adapter = new MerchantGridAdapter(requireContext(), new ArrayList<>(), false);
        rvMerchantGrid.setAdapter(adapter);

        // ============ 5. Setup TabLayout ============
        setupTabLayout();

        // ============ 6. Load tab mặc định (MUA) ============
        isSellTab = false;
        loadGridData();
        updateGoldDisplay();

        // ============ 7. Setup nút bấm ============
        setupButtonListeners();
    }

    // =====================================================================
    //  KHỞI TẠO UI
    // =====================================================================

    private void initializeUI(View view) {
        // Vùng Phải — Chi tiết
        detailsPanel = view.findViewById(R.id.detailsPanel);
        tvDetailPlaceholder = view.findViewById(R.id.tvDetailPlaceholder);
        detailsIcon = view.findViewById(R.id.detailsIcon);
        detailsName = view.findViewById(R.id.detailsName);
        detailsType = view.findViewById(R.id.detailsType);
        detailsDesc = view.findViewById(R.id.detailsDesc);

        // Click phóng to ảnh trong detail panel
        detailsIcon.setOnClickListener(v -> {
            Object tag = v.getTag();
            if (tag instanceof Integer && (int) tag != 0 && getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showImagePreviewDialog((int) tag);
            }
        });

        // Nút bấm
        btnBuy = view.findViewById(R.id.btnBuy);
        btnSell = view.findViewById(R.id.btnSell);
        btnLeaveMerchant = view.findViewById(R.id.btnLeaveMerchant);
        tvBuy = view.findViewById(R.id.tvBuy);
        tvSell = view.findViewById(R.id.tvSell);
        tvMerchantGold = view.findViewById(R.id.tvMerchantGold);

        // Vùng Giữa — Tab & Grid
        tabMerchant = view.findViewById(R.id.tabMerchant);
        rvMerchantGrid = view.findViewById(R.id.rvMerchantGrid);
        // imgGridBackground removed
    }

    // =====================================================================
    //  KHỞI TẠO HÀNG HÓA CỬA HÀNG
    // =====================================================================

    /**
     * Rút thẻ từ lootDrawDeck và potionDrawDeck vào shopItems.
     * Nếu player có Emerald (loot_51): 7 Loot + 5 Potion.
     * Mặc định: 6 Loot + 3 Potion.
     * Khi drawdeck hết, sẽ lấy từ discarddeck bỏ vào drawdeck tương ứng.
     */
    private void initializeShop() {
        shopItems.clear();

        boolean hasEmerald = (player != null && player.hasItem("loot_51"));
        int lootCount = hasEmerald ? 7 : 6;
        int potionCount = hasEmerald ? 5 : 3;

        if (hasEmerald) {
            Log.d(TAG, "💎 Emerald bonus: Shop displays " + lootCount + " Loot + " + potionCount + " Potion!");
        }

        // ══════════ Rút thẻ Loot ══════════
        for (int i = 0; i < lootCount; i++) {
            // Reshuffle: nếu lootDrawDeck hết và lootDiscardDeck có → chuyển discard vào draw
            if (mainActivity.lootDrawDeck.isEmpty() && !mainActivity.lootDiscardDeck.isEmpty()) {
                mainActivity.lootDrawDeck.addAll(mainActivity.lootDiscardDeck);
                mainActivity.lootDiscardDeck.clear();
                java.util.Collections.shuffle(mainActivity.lootDrawDeck);
                Log.d(TAG, "♻ Loot reshuffle: Discard → Draw deck");
            }

            if (!mainActivity.lootDrawDeck.isEmpty()) {
                GameDataModels.LootData loot = mainActivity.lootDrawDeck.remove(0);
                shopItems.add(loot);
                Log.d(TAG, "Shop rút Loot: " + loot.name + " (giá: " + loot.price + ")");
            }
        }

        // ══════════ Rút thẻ Potion ══════════
        for (int i = 0; i < potionCount; i++) {
            // Reshuffle: nếu potionDrawDeck hết và potionDiscardDeck có → chuyển discard vào draw
            if (mainActivity.potionDrawDeck.isEmpty() && !mainActivity.potionDiscardDeck.isEmpty()) {
                mainActivity.potionDrawDeck.addAll(mainActivity.potionDiscardDeck);
                mainActivity.potionDiscardDeck.clear();
                java.util.Collections.shuffle(mainActivity.potionDrawDeck);
                Log.d(TAG, "♻ Potion reshuffle: Discard → Draw deck");
            }

            if (!mainActivity.potionDrawDeck.isEmpty()) {
                GameDataModels.PotionData potion = mainActivity.potionDrawDeck.remove(0);
                shopItems.add(potion);
                Log.d(TAG, "Shop rút Potion: " + potion.name + " (giá: " + potion.price + ")");
            }
        }

        Log.d(TAG, "Cửa hàng khởi tạo xong: " + shopItems.size() + " món");
    }

    // =====================================================================
    //  TAB LAYOUT
    // =====================================================================

    private void setupTabLayout() {
        tabMerchant.addTab(tabMerchant.newTab().setText("Buy"));
        tabMerchant.addTab(tabMerchant.newTab().setText("Sell"));

        tabMerchant.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                isSellTab = (tab.getPosition() == 1);
                // Đổi  kệ hàng theo tab
                loadGridData();
                hideItemDetails();
                Log.d(TAG, "Switched tab: " + (isSellTab ? "Sell" : "Buy"));
            }

            @Override public void onTabUnselected(TabLayout.Tab tab) { }
            @Override public void onTabReselected(TabLayout.Tab tab) { }
        });
    }

    // =====================================================================
    //  NÚT BẤM
    // =====================================================================

    private void setupButtonListeners() {
        // Thêm hiệu ứng Game Feel cho các nút (an toàn nếu null)
        if (btnBuy != null) UIUtils.addGameButtonEffect(btnBuy);
        if (btnSell != null) UIUtils.addGameButtonEffect(btnSell);
        if (btnLeaveMerchant != null) UIUtils.addGameButtonEffect(btnLeaveMerchant);

        // ─── Nút MUA ───
        if (btnBuy != null) {
            btnBuy.setOnClickListener(v -> {
                // play SFX an toàn
                playSFX("sfx_btn_click");

                if (selectedItem == null || player == null) return;

                int price = getItemPrice(selectedItem);
                if (player.getGold() >= price) {
                    // Đủ vàng → Mua thành công
                    player.modifyGold(-price);
                    player.addItemToInventory(selectedItem);
                    triggerItemPickupAnimation(selectedItem);
                    shopItems.remove(selectedItem);

                    Toast.makeText(getContext(), "Purchase successful!", Toast.LENGTH_SHORT).show();
                    Log.d(TAG, "✓ Mua: " + selectedItem.name + " (giá: " + price + ")");

                    selectedItem = null;
                    hideItemDetails();
                    loadGridData();
                    updateGoldDisplay();
                    updateHUD();
                } else {
                    // Not enough gold
                    Toast.makeText(getContext(), "Not enough gold!", Toast.LENGTH_SHORT).show();
                    Log.d(TAG, "✗ Not enough gold to buy: " + selectedItem.name);
                }
            });
        }

        // ─── Nút BÁN ───
        if (btnSell != null) {
            btnSell.setOnClickListener(v -> {
                // play SFX an toàn
                playSFX("sfx_btn_click");

                if (selectedItem == null || player == null) return;

                // Xóa khỏi inventory
                player.removeItemFromInventory(selectedItem);

                // ══════════ SKILL: Appraise (skill_09) — sell for 2 Gold ══════════
                int sellPrice = (player.hasSkill("skill_09")) ? 2 : 1;
                player.modifyGold(sellPrice);

                // Chuyển vào discard deck
                if (mainActivity != null) mainActivity.moveItemToDiscard(selectedItem);

                Toast.makeText(getContext(), "Sold! +" + sellPrice + " gold", Toast.LENGTH_SHORT).show();
                Log.d(TAG, "✓ Bán: " + selectedItem.name + " → +" + sellPrice + " vàng");

                selectedItem = null;
                hideItemDetails();
                loadGridData();
                updateGoldDisplay();
                updateHUD();
            });
        }

        // ─── Nút RỜI ĐI ───
        if (btnLeaveMerchant != null) {
            btnLeaveMerchant.setOnClickListener(v -> {
                // play SFX an toàn
                playSFX("sfx_btn_click");

                // Bảo toàn thẻ bài: vứt tất cả hàng còn lại vào discard
                if (mainActivity != null) {
                    for (GameDataModels.Card item : shopItems) {
                        mainActivity.moveItemToDiscard(item);
                        Log.d(TAG, "Rời đi → Discard: " + item.name);
                    }
                }
                shopItems.clear();

                // Gửi FragmentResult để GameMainFragment biết cửa đã được giải quyết
                getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());

                // Quay lại bàn chơi chính
                GameMainFragment.popWithDoorTransition(this);
            });
        }
    }

    // =====================================================================
    //  LOAD DỮ LIỆU LÊN GRID
    // =====================================================================

    /**
     * Load danh sách vật phẩm lên RecyclerView tùy theo tab hiện tại.
     * Tab MUA → shopItems (hiện giá).
     * Tab BÁN → player.inventory (ẩn giá hoặc hiện "1 Vàng").
     */
    private void loadGridData() {
        if (adapter == null) return;

        List<GameDataModels.Card> displayItems;
        boolean showPrice;

        if (isSellTab) {
            // Tab BÁN: lấy inventory của player (chỉ Loot/Potion, không bán Skill)
            displayItems = new ArrayList<>();
            for (GameDataModels.Card card : player.getInventory()) {
                if (card instanceof GameDataModels.LootData
                        || card instanceof GameDataModels.PotionData) {
                    displayItems.add(card);
                }
            }
            showPrice = false;
        } else {
            // Tab MUA: lấy shopItems
            displayItems = new ArrayList<>(shopItems);
            showPrice = true;
        }

        adapter.updateData(displayItems, showPrice);
    }

    // =====================================================================
    //  CHI TIẾT VẬT PHẨM (Panel bên trái)
    // =====================================================================

    /**
     * Hiển thị chi tiết vật phẩm lên panel bên trái.
     */
    private void showItemDetails(GameDataModels.Card item) {
        if (item == null) return;

        selectedItem = item;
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
        } else {
            detailsIcon.setImageResource(android.R.drawable.ic_menu_gallery);
            detailsIcon.setTag(0);
        }

        // Set tên
        detailsName.setText(item.name);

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
        } else {
            detailsType.setText("Unknown");
            detailsDesc.setText("");
        }

        // Hiện/ẩn nút Mua/Bán tùy tab
        if (isSellTab) {
            // Tab BÁN → hiện nút Bán, ẩn nút Mua
            btnBuy.setVisibility(View.GONE);
            btnSell.setVisibility(View.VISIBLE);
            // ══════════ SKILL: Appraise (skill_09) — sell label shows 2 gold ══════════
            int sellLabel = (player != null && player.hasSkill("skill_09")) ? 2 : 1;
            if (tvSell != null) tvSell.setText("SELL (" + sellLabel + " gold)");

            // Cursed Horn (loot_49): cannot be sold
            if ("loot_49".equals(item.id)) {
                btnSell.setVisibility(View.GONE);
            }
        } else {
            // Tab MUA → hiện nút Mua, ẩn nút Bán
            int price = getItemPrice(item);
            btnSell.setVisibility(View.GONE);
            btnBuy.setVisibility(View.VISIBLE);
            // Translated: BUY / Price: X gold
            if (tvBuy != null) tvBuy.setText("BUY (" + price + " gold)");
        }
    }

    /**
     * Ẩn panel chi tiết và reset trạng thái chọn.
     */
    private void hideItemDetails() {
        detailsPanel.setVisibility(View.INVISIBLE);
        tvDetailPlaceholder.setVisibility(View.VISIBLE);
        btnBuy.setVisibility(View.GONE);
        btnSell.setVisibility(View.GONE);
        selectedItem = null;
        if (adapter != null) adapter.clearSelection();
    }

    // =====================================================================
    //  HELPER METHODS
    // =====================================================================

    /**
     * Lấy giá tiền (price) của một item.
     * Hỗ trợ LootData, PotionData.
     */
    private int getItemPrice(GameDataModels.Card item) {
        int basePrice = 0;
        if (item instanceof GameDataModels.LootData) {
            basePrice = ((GameDataModels.LootData) item).price;
        } else if (item instanceof GameDataModels.PotionData) {
            basePrice = ((GameDataModels.PotionData) item).price;
        }
        // ══════════ SKILL: Appraise (skill_09) — buy at half price ══════════
        if (player != null && player.hasSkill("skill_09") && basePrice > 0) {
            basePrice = (int) Math.ceil(basePrice / 2.0);
        }
        return basePrice;
    }

    /**
     * Cập nhật hiển thị vàng trên giao diện.
     */
    private void updateGoldDisplay() {
        if (player != null && tvMerchantGold != null) {
            tvMerchantGold.setText("Gold: " + player.getGold());
        }
    }

    /**
     * Cập nhật HUD trên GameMainFragment (nếu có).
     */
    private void updateHUD() {
        Fragment parent = getParentFragment();
        if (parent instanceof GameMainFragment) {
            ((GameMainFragment) parent).updateHUD();
        }
    }

    /** Phát animation item bay vào btnInventory (null-safe). */
    private void triggerItemPickupAnimation(GameDataModels.Card item) {
        Fragment parent = getParentFragment();
        if (parent instanceof GameMainFragment) {
            ((GameMainFragment) parent).animateItemPickup(item);
        }
    }

    /**
     * Phát SFX an toàn từ fragment (nếu SoundManager tồn tại trên MainActivity)
     */
    private void playSFX(String name) {
        if (mainActivity != null && mainActivity.soundManager != null) {
            mainActivity.soundManager.playSFX(name);
        }
    }

    // =====================================================================
    //  ADAPTER NỘI BỘ — MerchantGridAdapter
    // =====================================================================

    /**
     * MerchantGridAdapter - Adapter cho RecyclerView lưới trong Merchant.
     * Dùng layout item_merchant_grid.xml (có thêm tvItemPrice).
     * Hỗ trợ hiển thị giá khi tab MUA, ẩn giá khi tab BÁN.
     */
    private class MerchantGridAdapter extends RecyclerView.Adapter<MerchantGridAdapter.MerchantViewHolder> {

        private final Context context;
        private List<GameDataModels.Card> items;
        private boolean showPrice;
        private int selectedPosition = -1;

        MerchantGridAdapter(Context context, List<GameDataModels.Card> items, boolean showPrice) {
            this.context = context;
            this.items = items;
            this.showPrice = showPrice;
        }

        @NonNull
        @Override
        public MerchantViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(context).inflate(R.layout.item_merchant_grid, parent, false);
            return new MerchantViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull MerchantViewHolder holder, int position) {
            GameDataModels.Card item = items.get(position);

            // SquareFrameLayout đảm bảo ô luôn vuông — không cần hack post()

            // Set ảnh vật phẩm (ưu tiên br_ tách nền, fallback sang gốc)
            if (item.imageName != null && !item.imageName.isEmpty()) {
                String brImageName = "br_" + item.imageName.toLowerCase();
                int brResId = context.getResources().getIdentifier(
                        brImageName, "drawable", context.getPackageName());
                int originalResId = context.getResources().getIdentifier(
                        item.imageName, "drawable", context.getPackageName());
                int displayResId = brResId != 0 ? brResId : originalResId;
                if (displayResId != 0) {
                    holder.imgItemGridIcon.setImageResource(displayResId);
                } else {
                    holder.imgItemGridIcon.setImageResource(android.R.drawable.ic_menu_gallery);
                }
            } else {
                holder.imgItemGridIcon.setImageResource(android.R.drawable.ic_menu_gallery);
            }

            // Ẩn tvItemQuantity (merchant không gom nhóm)
            holder.tvItemQuantity.setVisibility(View.GONE);

            // Hiển thị giá tiền
            if (showPrice) {
                int price = getItemPrice(item);
                holder.tvItemPrice.setVisibility(View.VISIBLE);
                holder.tvItemPrice.setText(price + "💰");
            } else {
                // Tab BÁN: hiện "1 Vàng"
                holder.tvItemPrice.setVisibility(View.VISIBLE);
                holder.tvItemPrice.setText("1💰");
            }

            // Highlight item đang chọn
            if (position == selectedPosition) {
                holder.itemView.setBackgroundResource(R.drawable.bg_item_selected);
            } else {
                holder.itemView.setBackgroundResource(R.drawable.bg_inventory_cell);
            }

            // Click → xem chi tiết
            holder.itemView.setOnClickListener(v -> {
                int adapterPos = holder.getAdapterPosition();
                if (adapterPos != RecyclerView.NO_POSITION) {
                    selectedPosition = adapterPos;
                    notifyDataSetChanged();
                    showItemDetails(items.get(adapterPos));
                }
            });
        }

        @Override
        public int getItemCount() {
            return items != null ? items.size() : 0;
        }

        /**
         * Cập nhật danh sách và refresh giao diện.
         */
        void updateData(List<GameDataModels.Card> newItems, boolean showPrice) {
            this.items = newItems;
            this.showPrice = showPrice;
            this.selectedPosition = -1;
            notifyDataSetChanged();
        }

        /**
         * Reset trạng thái highlight.
         */
        void clearSelection() {
            this.selectedPosition = -1;
            notifyDataSetChanged();
        }

        // ViewHolder
        class MerchantViewHolder extends RecyclerView.ViewHolder {
            ImageView imgItemGridIcon;
            TextView tvItemQuantity;
            TextView tvItemPrice;

            MerchantViewHolder(@NonNull View itemView) {
                super(itemView);
                imgItemGridIcon = itemView.findViewById(R.id.imgItemGridIcon);
                tvItemQuantity = itemView.findViewById(R.id.tvItemQuantity);
                tvItemPrice = itemView.findViewById(R.id.tvItemPrice);
            }
        }
    }
}
