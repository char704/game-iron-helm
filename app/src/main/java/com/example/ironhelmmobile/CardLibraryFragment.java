package com.example.ironhelmmobile;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * CardLibraryFragment - Thư viện Thẻ bài cho game Iron Helm
 * Hiển thị tất cả thẻ bài theo phân loại:
 * Tab 0: Nhân vật (Characters)
 * Tab 1: Quái vật (Monsters)
 * Tab 2: Boss
 * Tab 3: Môi trường (Environments)
 * Tab 4: Vật phẩm (Loots)
 * Tab 5: Kỹ năng (Skills)
 * Tab 6: Thuốc (Potions)
 * Tab 7: Sự kiện (Plots)
 */
public class CardLibraryFragment extends Fragment {

    private static final String TAG = "CARD_LIBRARY";

    private TabLayout tabLayoutCategory;
    private RecyclerView recyclerCards;
    private Button btnBack;

    private CardLibraryAdapter adapter;
    private MainActivity mainActivity;

    public CardLibraryFragment() {
        // Constructor rỗng bắt buộc
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_card_library, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.masterData == null) {
            Log.e(TAG, "Lỗi: MainActivity hoặc masterData null!");
            return;
        }

        // ── Ánh xạ UI ──
        tabLayoutCategory = view.findViewById(R.id.tabLayoutCategory);
        recyclerCards = view.findViewById(R.id.recyclerCards);
        btnBack = view.findViewById(R.id.btnBack);

        // ── Setup RecyclerView với Grid 4 cột (landscape) ──
        recyclerCards.setLayoutManager(new GridLayoutManager(getContext(), 8));
        adapter = new CardLibraryAdapter(new ArrayList<>(), mainActivity);
        recyclerCards.setAdapter(adapter);

        // ── Setup Tabs ──
        String[] tabTitles = {"Characters", "Monsters", "Miniboss", "Boss", "Doors", "Environments",
                "Items", "Skills", "Potions", "Events"};
        for (String title : tabTitles) {
            tabLayoutCategory.addTab(tabLayoutCategory.newTab().setText(title));
        }

        tabLayoutCategory.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (mainActivity.soundManager != null)
                    mainActivity.soundManager.playSFX("sfx_btn_click");
                loadCardsByCategory(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) { }

            @Override
            public void onTabReselected(TabLayout.Tab tab) { }
        });

        // ── Load tab mặc định (Tab 0: Nhân vật) ──
        loadCardsByCategory(0);

        // ── Nút Trở về ──
        btnBack.setOnClickListener(v -> {
            if (mainActivity.soundManager != null)
                mainActivity.soundManager.playSFX("sfx_btn_click");
            // Pop backstack để quay lại MenuFragment
            getParentFragmentManager().popBackStack();
        });

        // ── Hiệu ứng Game Feel ──
        UIUtils.addGameButtonEffect(btnBack);
    }

    /**
     * Load danh sách hình ảnh thẻ bài theo tab được chọn
     *
     * @param tabPosition Vị trí tab (0-7)
     */
    private void loadCardsByCategory(int tabPosition) {
        List<String> imageNames = new ArrayList<>();
        GameDataModels.GameData data = mainActivity.masterData;

        switch (tabPosition) {
            case 0: // Nhân vật
                if (data.characters != null) {
                    for (GameDataModels.CharacterData c : data.characters) {
                        if (c.imageName != null) imageNames.add(c.imageName);
                    }
                }
                break;

            case 1: // Quái vật
                if (data.monsters != null) {
                    for (GameDataModels.MonsterData m : data.monsters) {
                        if (m.imageName != null) imageNames.add(m.imageName);
                    }
                }
                break;

            case 2: // Miniboss
                if (data.mini_bosses != null) {
                    for (GameDataModels.MonsterData mb : data.mini_bosses) {
                        if (mb.imageName != null) imageNames.add(mb.imageName);
                    }
                }
                break;

            case 3: // Boss
                if (data.bosses != null) {
                    for (GameDataModels.BossData b : data.bosses) {
                        if (b.imageName != null) imageNames.add(b.imageName);
                    }
                }
                break;

            case 4: // Doors
                if (data.doors != null) {
                    for (GameDataModels.DoorData d : data.doors) {
                        if (d.imageName != null) imageNames.add(d.imageName);
                    }
                }
                break;

            case 5: // Môi trường
                if (data.environments != null) {
                    for (GameDataModels.EnvironmentData e : data.environments) {
                        if (e.imageName != null) imageNames.add(e.imageName);
                    }
                }
                break;

            case 6: // Vật phẩm (Loots)
                if (data.loots != null) {
                    for (GameDataModels.LootData l : data.loots) {
                        if (l.imageName != null) imageNames.add(l.imageName);
                    }
                }
                break;

            case 7: // Kỹ năng (Skills)
                if (data.skills != null) {
                    for (GameDataModels.SkillData s : data.skills) {
                        if (s.imageName != null) imageNames.add(s.imageName);
                    }
                }
                break;

            case 8: // Thuốc (Potions)
                if (data.potions != null) {
                    for (GameDataModels.PotionData p : data.potions) {
                        if (p.imageName != null) imageNames.add(p.imageName);
                    }
                }
                break;

            case 9: // Sự kiện (Plots)
                if (data.plots != null) {
                    for (GameDataModels.PlotData pl : data.plots) {
                        if (pl.imageName != null) imageNames.add(pl.imageName);
                    }
                }
                break;
        }

        Log.d(TAG, "Tab " + tabPosition + " → Số thẻ: " + imageNames.size());
        adapter.updateData(imageNames);

        // Scroll về đầu khi chuyển tab
        recyclerCards.scrollToPosition(0);
    }
}
