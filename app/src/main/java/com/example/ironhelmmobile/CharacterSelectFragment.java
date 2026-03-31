package com.example.ironhelmmobile;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

/**
 * CharacterSelectFragment - Màn hình chọn nhân vật trước khi bắt đầu chơi
 * Hiển thị danh sách nhân vật dưới dạng lưới (Grid 2 cột)
 */
public class CharacterSelectFragment extends Fragment {

    private static final String TAG = "CHARACTER_SELECT";

    // ============ Khai báo UI Element ============
    private RecyclerView rvCharacters;
    private CharacterAdapter characterAdapter;

    public CharacterSelectFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate layout của fragment này
        return inflater.inflate(R.layout.fragment_character_select, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Ánh xạ RecyclerView
        rvCharacters = view.findViewById(R.id.rvCharacters);

        // Setup RecyclerView với GridLayoutManager
        setupRecyclerView();
    }

    /**
     * Setup RecyclerView với GridLayoutManager (2 cột)
     * Gán Adapter và xử lý sự kiện chọn nhân vật
     */
    private void setupRecyclerView() {
        // Lấy MainActivity để truy cập masterData
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.masterData == null) {
            Log.e(TAG, "Lỗi: MainActivity hoặc masterData null");
            return;
        }

        // Lấy danh sách nhân vật từ masterData
        List<GameDataModels.CharacterData> characters = mainActivity.masterData.characters;

        if (characters == null || characters.isEmpty()) {
            Log.e(TAG, "Lỗi: Danh sách nhân vật rỗng");
            return;
        }

        Log.d(TAG, "Đã load " + characters.size() + " nhân vật");

        // Thiết lập GridLayoutManager (2 cột - grid nằm ngang)
        GridLayoutManager gridLayoutManager = new GridLayoutManager(requireContext(), 2);
        rvCharacters.setLayoutManager(gridLayoutManager);

        // Khởi tạo Adapter
        characterAdapter = new CharacterAdapter(requireContext(), characters);

        // Cài đặt sự kiện khi chọn nhân vật
        characterAdapter.setOnCharacterSelectedListener(selectedCharacter -> {
            Log.d(TAG, "Đã chọn nhân vật: " + selectedCharacter.name);
            handleCharacterSelected(selectedCharacter, mainActivity);
        });

        // Gán Adapter cho RecyclerView
        rvCharacters.setAdapter(characterAdapter);
    }

    /**
     * Xử lý logic khi chọn một nhân vật
     * 1. Tạo đối tượng Player từ CharacterData
     * 2. Thêm các vật phẩm khởi điểm (trappings, skills) vào inventory
     * 3. Gán currentPlayer trong MainActivity
     * 4. Chuyển sang GameMainFragment
     *
     * @param selectedCharacter Nhân vật được chọn
     * @param mainActivity      MainActivity để truy cập masterData và currentPlayer
     */
    private void handleCharacterSelected(GameDataModels.CharacterData selectedCharacter,
                                          MainActivity mainActivity) {
        // Bước 1: Khởi tạo lại tất cả bộ bài cho ván mới (TRƯỚC KHI tạo Player)
        mainActivity.initDecks();
        Log.d(TAG, "Đã khởi tạo lại tất cả bộ bài cho ván mới");

        // Bước 2: Tạo đối tượng Player mới
        Player newPlayer = new Player(selectedCharacter);
        Log.d(TAG, "Tạo Player: " + newPlayer);

        // Bước 3: Thêm các vật phẩm khởi điểm từ trappings
        if (selectedCharacter.trappings != null && !selectedCharacter.trappings.isEmpty()) {
            for (String trappingId : selectedCharacter.trappings) {
                // Tìm vật phẩm trong danh sách trappings
                GameDataModels.TrappingData foundTrapping = findTrappingById(trappingId, mainActivity.masterData);
                if (foundTrapping != null) {
                    newPlayer.addItemToInventory(foundTrapping);
                    Log.d(TAG, "Thêm Trapping vào inventory: " + foundTrapping.name);
                }
            }
        }

        // Bước 4: Thêm các vật phẩm khởi điểm từ skills
        if (selectedCharacter.skills != null && !selectedCharacter.skills.isEmpty()) {
            for (String skillId : selectedCharacter.skills) {
                // Tìm kỹ năng trong danh sách skills
                GameDataModels.SkillData foundSkill = findSkillById(skillId, mainActivity.masterData);
                if (foundSkill != null) {
                    newPlayer.addItemToInventory(foundSkill);
                    Log.d(TAG, "Thêm Skill vào inventory: " + foundSkill.name);
                }
            }
        }

        Log.d(TAG, "Inventory cuối cùng có " + newPlayer.getInventorySize() + " vật phẩm");

        // Bước 5: Gán currentPlayer trong MainActivity
        mainActivity.currentPlayer = newPlayer;
        Log.d(TAG, "Đã gán currentPlayer trong MainActivity");


        // Bước 6: Chuyển sang GameMainFragment
        getParentFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, new GameMainFragment())
                .addToBackStack(null)
                .commit();

        Log.d(TAG, "Chuyển sang GameMainFragment");
    }

    /**
     * Tìm một trapping theo ID trong danh sách masterData
     *
     * @param trappingId ID của trapping cần tìm
     * @param masterData Master game data
     * @return TrappingData nếu tìm thấy, null nếu không
     */
    private GameDataModels.TrappingData findTrappingById(String trappingId,
                                                          GameDataModels.GameData masterData) {
        if (masterData.trappings == null) {
            return null;
        }
        for (GameDataModels.TrappingData trapping : masterData.trappings) {
            if (trapping.id.equals(trappingId)) {
                return trapping;
            }
        }
        return null;
    }

    /**
     * Tìm một skill theo ID trong danh sách masterData
     *
     * @param skillId ID của skill cần tìm
     * @param masterData Master game data
     * @return SkillData nếu tìm thấy, null nếu không
     */
    private GameDataModels.SkillData findSkillById(String skillId,
                                                    GameDataModels.GameData masterData) {
        if (masterData.skills == null) {
            return null;
        }
        for (GameDataModels.SkillData skill : masterData.skills) {
            if (skill.id.equals(skillId)) {
                return skill;
            }
        }
        return null;
    }
}

