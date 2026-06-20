package com.example.ironhelmmobile;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * CharacterSelectFragment - Màn hình chọn Nhân vật và cài đặt Môi trường.
 * Luồng: menu -> character_select -> bosses_select -> game_main
 */
public class CharacterSelectFragment extends Fragment {

    private static final String TAG = "CHARACTER_SELECT";

    // ============ Khai báo UI Element ============
    private RecyclerView rvCharacterSelect;
    private Button btnBack;
    private Button btnRandom;
    private Button btnStart;
    private CheckBox cbEnvironment;

    // ============ Adapter ============
    private SelectionAdapter characterAdapter;

    public CharacterSelectFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_character_select, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Ánh xạ View
        rvCharacterSelect = view.findViewById(R.id.rvCharacterSelect);
        btnBack = view.findViewById(R.id.btnBack);
        btnRandom = view.findViewById(R.id.btnRandom);
        btnStart = view.findViewById(R.id.btnStart);
        cbEnvironment = view.findViewById(R.id.cbEnvironment);

        // Lấy MainActivity
        MainActivity mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.masterData == null) {
            Log.e(TAG, "Lỗi: MainActivity hoặc masterData null");
            return;
        }

        // Setup RecyclerView
        setupCharacterRecyclerView(mainActivity);

        // Setup sự kiện nút bấm
        setupButtons(mainActivity);

        // ── Áp dụng hiệu ứng Game Feel cho các nút trên Control Bar ──
        UIUtils.addGameButtonEffect(btnBack);
        UIUtils.addGameButtonEffect(btnRandom);
        UIUtils.addGameButtonEffect(btnStart);

        // ── Pop-in animation: mỗi nút cách nhau 200ms ──
        UIUtils.popInView(btnBack,   200);
        UIUtils.popInView(btnRandom, 400);
        UIUtils.popInView(btnStart,  600);
    }

    /**
     * Setup RecyclerView chọn Nhân vật
     */
    private void setupCharacterRecyclerView(MainActivity mainActivity) {
        List<GameDataModels.CharacterData> characterList = mainActivity.masterData.characters;
        if (characterList == null || characterList.isEmpty()) {
            Log.e(TAG, "Lỗi: Danh sách nhân vật rỗng");
            return;
        }
        Log.d(TAG, "Đã load " + characterList.size() + " nhân vật");

        rvCharacterSelect.setLayoutManager(
                new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        characterAdapter = new SelectionAdapter(requireContext(),
                new ArrayList<GameDataModels.Card>(characterList));
        rvCharacterSelect.setAdapter(characterAdapter);
    }

    /**
     * Setup sự kiện cho các nút trên Control Bar
     */
    private void setupButtons(MainActivity mainActivity) {
        // ---- Nút BACK: Quay lại màn hình trước ----
        btnBack.setOnClickListener(v -> {
            if (mainActivity != null && mainActivity.soundManager != null) {
                mainActivity.soundManager.playSFX("sfx_btn_click");
            }
            if (getParentFragmentManager().getBackStackEntryCount() > 0) {
                getParentFragmentManager().popBackStack();
            } else {
                requireActivity().finish();
            }
        });

        // ---- Nút RANDOM: Chọn ngẫu nhiên nhân vật ----
        btnRandom.setOnClickListener(v -> {
            if (mainActivity != null && mainActivity.soundManager != null) {
                mainActivity.soundManager.playSFX("sfx_btn_click");
            }
            if (characterAdapter != null) {
                characterAdapter.setRandomSelection();
                rvCharacterSelect.smoothScrollToPosition(characterAdapter.getSelectedPosition());
            }
        });

        // ---- Nút CONTINUE: Lưu nhân vật đã chọn rồi chuyển sang BossesSelectFragment ----
        btnStart.setOnClickListener(v -> {
            if (mainActivity != null && mainActivity.soundManager != null) {
                mainActivity.soundManager.playSFX("sfx_btn_click");
            }

            GameDataModels.Card rawChar = (characterAdapter != null) ? characterAdapter.getSelectedItem() : null;
            if (rawChar == null) {
                Toast.makeText(requireContext(), "Please select a Character!", Toast.LENGTH_SHORT).show();
                return;
            }

            // Lưu nhân vật đang chờ và cài đặt môi trường vào MainActivity
            mainActivity.pendingSelectedChar = (GameDataModels.CharacterData) rawChar;
            mainActivity.useEnvironmentSystem = cbEnvironment.isChecked();

            Log.d(TAG, "Đã chọn nhân vật: " + mainActivity.pendingSelectedChar.name
                    + " | Environment: " + mainActivity.useEnvironmentSystem);

            // Chuyển sang BossesSelectFragment
            getParentFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, new BossesSelectFragment())
                    .addToBackStack(null)
                    .commit();
        });
    }
}
