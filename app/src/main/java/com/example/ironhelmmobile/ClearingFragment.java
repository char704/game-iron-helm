package com.example.ironhelmmobile;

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
import androidx.fragment.app.FragmentManager;

import java.util.Collections;

/**
 * ClearingFragment - Sự kiện Plot (Cốt truyện) Data-Driven
 *
 * Fragment đọc dữ liệu từ một lá bài PlotData (rút từ plotDrawDeck),
 * tự động hiển thị tên, mô tả, ảnh, và 2 nút lựa chọn lên giao diện.
 * Logic xử lý riêng biệt cho từng Plot ID bằng switch-case.
 *
 * Khi có phần thưởng Loot/Potion/Gold → BẮT BUỘC gọi RewardDialogFragment.
 *
 * Bố cục Slay the Spire: Trái = ảnh minh họa, Phải = cốt truyện + 2 nút.
 * Hiển thị bên trong eventFragmentContainer (Nested Fragment dưới Top HUD).
 */
public class ClearingFragment extends Fragment {

    private static final String TAG = "CLEARING_PLOT";

    // ============ UI ============
    private ImageView imgPlotArt;
    private TextView tvPlotName;
    private TextView tvPlotDesc;
    private LinearLayout btnPlotOption1;
    private LinearLayout btnPlotOption2;
    private TextView tvOption1Title;
    private TextView tvOption1Subtitle;
    private TextView tvOption2Title;
    private TextView tvOption2Subtitle;

    // ============ Data ============
    private GameDataModels.PlotData currentPlot;   // Lá bài Plot đang xử lý
    private Player player;                          // Tham chiếu Player hiện tại
    private MainActivity mainActivity;              // Tham chiếu MainActivity

    public ClearingFragment() {
        // Constructor rỗng bắt buộc cho Fragment
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_clearing, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Log.d(TAG, "ClearingFragment đã được khởi tạo");

        // ============ 1. Ánh xạ UI ============
        imgPlotArt = view.findViewById(R.id.imgPlotArt);
        tvPlotName = view.findViewById(R.id.tvPlotName);
        tvPlotDesc = view.findViewById(R.id.tvPlotDesc);
        btnPlotOption1 = view.findViewById(R.id.btnPlotOption1);
        btnPlotOption2 = view.findViewById(R.id.btnPlotOption2);
        tvOption1Title = view.findViewById(R.id.tvOption1Title);
        tvOption1Subtitle = view.findViewById(R.id.tvOption1Subtitle);
        tvOption2Title = view.findViewById(R.id.tvOption2Title);
        tvOption2Subtitle = view.findViewById(R.id.tvOption2Subtitle);

        UIUtils.addGameButtonEffect(btnPlotOption1);
        UIUtils.addGameButtonEffect(btnPlotOption2);
        UIUtils.popInView(btnPlotOption1, 200);
        UIUtils.popInView(btnPlotOption2, 400);

        // ============ 2. Lấy tham chiếu MainActivity & Player ============
        mainActivity = (MainActivity) getActivity();
        if (mainActivity == null || mainActivity.currentPlayer == null) {
            Log.e(TAG, "Lỗi: Không tìm thấy Player!");
            return;
        }
        player = mainActivity.currentPlayer;

        // ============ 3. Rút 1 lá Plot từ plotDrawDeck (CHỈ KHI CHƯA CÓ) ============
        if (currentPlot == null) {
            drawPlotCard();
        } else {
            Log.d(TAG, "♻ Giữ nguyên Plot đã rút: " + currentPlot.name);
        }

        // ============ 4. Đắp dữ liệu lên UI (Data-Driven) ============
        if (currentPlot != null) {
            populateUI();
            setupChoiceListeners();
        }
    }

    // =====================================================================
    //  RÚT BÀI PLOT TỪ DECK
    // =====================================================================

    /**
     * Rút 1 lá bài từ plotDrawDeck.
     * Nếu xấp rút hết bài → gom bài từ plotDiscardDeck, xáo trộn lại.
     * Nếu cả 2 xấp đều rỗng → hiển thị thông báo và thoát.
     */
    private void drawPlotCard() {
        if (mainActivity.plotDrawDeck.isEmpty()) {
            if (!mainActivity.plotDiscardDeck.isEmpty()) {
                mainActivity.plotDrawDeck.addAll(mainActivity.plotDiscardDeck);
                mainActivity.plotDiscardDeck.clear();
                Collections.shuffle(mainActivity.plotDrawDeck);
                Log.d(TAG, "♻ Đã xáo lại xấp Plot. Số lá: " + mainActivity.plotDrawDeck.size());
            } else {
                Log.w(TAG, "⚠ Không còn lá bài Plot nào!");
                Toast.makeText(requireContext(), "No more plot events!", Toast.LENGTH_SHORT).show();
                getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());
                GameMainFragment.popWithDoorTransition(this);
                return;
            }
        }

        currentPlot = mainActivity.plotDrawDeck.remove(0);
        Log.d(TAG, "🃏 Rút Plot: " + currentPlot.name
                + " (ID: " + currentPlot.id + ", Curse: " + currentPlot.curse + ")");
    }

    // =====================================================================
    //  ĐẮP DỮ LIỆU LÊN UI (DATA-DRIVEN)
    // =====================================================================

    /**
     * Đọc dữ liệu từ currentPlot và gán lên tất cả View:
     * - Tên, mô tả, ảnh minh họa
     * - Title và Subtitle cho 2 nút lựa chọn (từ bt1text/bt1cont, bt2text/bt2cont)
     */
    private void populateUI() {
        tvPlotName.setText(currentPlot.name);
        tvPlotDesc.setText(currentPlot.description);

        tvOption1Title.setText(currentPlot.bt1text != null ? currentPlot.bt1text : "Option 1");
        tvOption1Subtitle.setText(currentPlot.bt1cont != null ? currentPlot.bt1cont : "");

        tvOption2Title.setText(currentPlot.bt2text != null ? currentPlot.bt2text : "Option 2");
        tvOption2Subtitle.setText(currentPlot.bt2cont != null ? currentPlot.bt2cont : "");

        if (currentPlot.imageName != null && !currentPlot.imageName.isEmpty()) {
            int resId = getResources().getIdentifier(
                    currentPlot.imageName, "drawable", requireContext().getPackageName());
            if (resId != 0) {
                imgPlotArt.setImageResource(resId);
            }
        }

        Log.d(TAG, "✓ UI đã được đắp dữ liệu cho Plot: " + currentPlot.name);
    }

    // =====================================================================
    //  SỰ KIỆN CLICK 2 NÚT — SWITCH-CASE THEO PLOT ID
    // =====================================================================

    /**
     * Gắn sự kiện click cho 2 nút lựa chọn.
     * Dùng switch-case trên currentPlot.id để xử lý logic riêng biệt cho mỗi Plot.
     * Nếu có phần thưởng Loot/Potion/Gold → truyền số lượng vào finishPlotEvent
     * để mở RewardDialogFragment.
     */
    private void setupChoiceListeners() {

        // ═══════════════════════════════════════
        //  NÚT 1
        // ═══════════════════════════════════════
        btnPlotOption1.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            lockAllButtons();


            switch (currentPlot.id) {

                // ─── plot_01: Abandoned Kitchen — "Fight the bugs for the food" ───
                // Chi phí: 2 HP → Nhận: 3 Ration
                case "plot_01":
                    player.modifyHp(-2);
                    Log.d(TAG, "✓ Fight bugs: HP -2. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        player.modifyRation(3);
                        playSFX("sfx_stat_up_ration");
                        finishPlotEvent(
                                "You battle through the swarm and claim the preserved food.\n\n"
                                        + "💔 HP -2\n🍞 Ration +3",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_02: Abomination Creature — "Grant it a swift death" ───
                // Chi phí: 3 HP → Nhận: 1 XP
                case "plot_02":
                    player.modifyHp(-3);
                    Log.d(TAG, "✓ Grant swift death: HP -3. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        player.addXp(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You end the creature's suffering with a merciful blow.\n\n"
                                        + "💔 HP -3\n🔮 XP +1",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_03: Acid Trap — "Dive forward blindly" ───
                // Nhận: 2 Poison
                case "plot_03":
                    player.modifyPoison(2);
                    Log.d(TAG, "✓ Dive forward: Poison +2. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        finishPlotEvent(
                                "You dive through but the acid splashes poison your body.\n\n"
                                        + "☠ Poison +2",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_04: Aggressive Bear — "Fight the monstrous bear" ───
                // Chi phí: 3 HP → Nhận: 2 Ration
                case "plot_04":
                    player.modifyHp(-3);
                    Log.d(TAG, "✓ Fight bear: HP -3. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        player.modifyRation(2);
                        playSFX("sfx_stat_up_ration");
                        finishPlotEvent(
                                "You fight off the bear and claim its meat.\n\n"
                                        + "💔 HP -3\n🍞 Ration +2",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_05: The Bandit — "Give him a coin" ───
                // Mất toàn bộ Gold
                case "plot_05": {
                    int allGold = player.getGold();
                    player.modifyGold(-allGold);
                    finishPlotEvent(
                            "You hand over every coin. The bandit sneers and backs away.\n\n"
                                    + "💰 Lost all gold (" + allGold + ")",
                            0, 0, 0);
                    break;
                }

                // ─── plot_06: Swarm of Bats — "Walk through quietly" ───
                // Chi phí: 2 Energy
                case "plot_06":
                    if (player.getEnergy() >= 2) {
                        player.modifyEnergy(-2);
                        finishPlotEvent(
                                "You tiptoe beneath the roost and slip through safely.\n\n"
                                        + "⚡ Energy -2",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 2)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_07: Blade Swing Trap — "Time your dash" ───
                // Chi phí: 3 HP
                case "plot_07":
                    player.modifyHp(-3);
                    Log.d(TAG, "✓ Time dash: HP -3. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        finishPlotEvent(
                                "You time your run but the blade still catches you.\n\n"
                                        + "💔 HP -3",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_08: The Blood Pool — "Wade through the blood" ───
                // Nhận: +1 Morality
                case "plot_08":
                    player.modifyMorality(1);
                    playSFX("sfx_stat_up_all");
                    finishPlotEvent(
                            "You wade through the vile pool and retrieve the chest.\n\n"
                                    + "⚖ Morality +1",
                            0, 0, 0);
                    break;

                // ─── plot_09: Collapsed Cave — "Clear the rubble" ───
                // Chi phí: 3 Energy → Nhận: +1 Morality, 1 Loot (RewardDialog)
                case "plot_09":
                    if (player.getEnergy() >= 3) {
                        player.modifyEnergy(-3);
                        player.modifyMorality(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You heave stones aside and free whoever was trapped.\n\n"
                                        + "⚡ Energy -3\n⚖ Morality +1\n📦 Receive 1 Loot",
                                1, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 3)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_10: Column of Fire — "Feed the fire" ───
                // Chi phí: 1 XP, 1 Energy → Nhận: 1 Loot + 1 Gold (RewardDialog)
                case "plot_10":
                    if (player.getXp() >= 1) {
                        player.addXp(-1);
                        player.modifyEnergy(-1);
                        finishPlotEvent(
                                "You offer yourself to the flames and are rewarded.\n\n"
                                        + "🔮 XP -1\n⚡ Energy -1\n📦 Receive 1 Loot + 💰 1 Gold",
                                1, 0, 1);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough XP!", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_11: Strange Crow Mask — "Drink a random vial" ───
                // Nhận: 2 Potion (RewardDialog) + 1 extra Curse
                case "plot_11":
                    player.modifyCurse(1);
                    finishPlotEvent(
                            "You gulp down a random vial. Fate decides your reward.\n\n"
                                    + "🔮 Curse +1\n🧪 Receive 2 Potion",
                            0, 2, 0);
                    break;

                // ─── plot_12: The Demon — "Sign the demonic contract" ───
                // Mất 3 Morality → Nhận: 1 random Skill + 3 Gold
                case "plot_12":
                    player.modifyMorality(-3);
                    drawAndLearnRandomSkill();
                    finishPlotEvent(
                            "You sign your name in dark ink. Power flows into your veins.\n\n"
                                    + "⚖ Morality -3\n📖 Learned 1 Skill + 💰 3 Gold",
                            0, 0, 3);
                    break;

                // ─── plot_13: Door with Plants — "Hack through the vines" ───
                // Chi phí: 2 HP, 1 Energy → Nhận: 1 XP
                case "plot_13":
                    if (player.getEnergy() >= 1) {
                        player.modifyHp(-2);
                        player.modifyEnergy(-1);
                        Log.d(TAG, "✓ Hack vines: HP -2, Energy -1. HP=" + player.getCurrentHp());
                        if (player.isGameOver()) {
                            player.modifyCurse(currentPlot.curse);
                            mainActivity.plotDiscardDeck.add(currentPlot);
                            updateHUD();
                            handleGameOver();
                        } else {
                            player.addXp(1);
                            playSFX("sfx_stat_up_all");
                            finishPlotEvent(
                                    "You slash through the living vines and force the door open.\n\n"
                                            + "💔 HP -2\n⚡ Energy -1\n🔮 XP +1",
                                    0, 0, 0);
                        }
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 1)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_14: Drunk Warrior — "Share a drink with him" ───
                // Chi phí: 1 Ration → Nhận: +1 Morality
                case "plot_14":
                    if (player.getRation() >= 1) {
                        player.modifyRation(-1);
                        player.modifyMorality(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You sit and drink with the warrior. Your spirits lift.\n\n"
                                        + "🍞 Ration -1\n⚖ Morality +1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough rations!", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_15: Flooded Cave — "Wade in and retrieve it" ───
                // Chi phí: 2 HP, 2 Energy → Nhận: 2 Loot (RewardDialog)
                case "plot_15":
                    if (player.getEnergy() >= 2) {
                        player.modifyHp(-2);
                        player.modifyEnergy(-2);
                        Log.d(TAG, "✓ Wade in: HP -2, Energy -2. HP=" + player.getCurrentHp());
                        if (player.isGameOver()) {
                            player.modifyCurse(currentPlot.curse);
                            mainActivity.plotDiscardDeck.add(currentPlot);
                            updateHUD();
                            handleGameOver();
                        } else {
                            finishPlotEvent(
                                    "You wade through the freezing water and haul out the chest.\n\n"
                                            + "💔 HP -2\n⚡ Energy -2\n📦 Receive 2 Loot",
                                    2, 0, 0);
                        }
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 2)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_16: Forbidden Knowledge — "Leave an offering" ───
                // Random discard 1 item → Gain 1 Blessing + 1 Morality
                case "plot_16": {
                    java.util.List<GameDataModels.Card> inv16 = player.getInventory();
                    if (inv16.isEmpty()) {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "No items to offer!", Toast.LENGTH_SHORT).show();
                    } else {
                        int idx16 = new java.util.Random().nextInt(inv16.size());
                        GameDataModels.Card discarded16 = inv16.remove(idx16);
                        mainActivity.moveItemToDiscard(discarded16);
                        player.modifyBlessing(1);
                        player.modifyMorality(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You leave " + discarded16.name + " as an offering.\n\n"
                                        + "📦 Discarded: " + discarded16.name
                                        + "\n✨ Blessing +1\n⚖ Morality +1",
                                0, 0, 0);
                    }
                    break;
                }

                // ─── plot_17: Forgotten Cage — "Run away fast" ───
                // Chi phí: 3 Energy → Nhận: 1 XP
                case "plot_17":
                    if (player.getEnergy() >= 3) {
                        player.modifyEnergy(-3);
                        player.addXp(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You sprint away before the chain snaps.\n\n"
                                        + "⚡ Energy -3\n🔮 XP +1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 3)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_18: Forgotten Cave — "Rest in the grotto" ───
                // Nhận: +2 Energy, +2 HP
                case "plot_18":
                    player.modifyEnergy(2);
                    player.modifyHp(2);
                    playSFX("sfx_stat_up_all");
                    finishPlotEvent(
                            "You rest in the serene grotto. Your wounds close and strength returns.\n\n"
                                    + "⚡ Energy +2\n❤ HP +2",
                            0, 0, 0);
                    break;

                // ─── plot_19: The Ghoul — "Ambush the distracted ghoul" ───
                // Chi phí: 1 HP, 2 Poison → Nhận: 1 XP
                case "plot_19":
                    player.modifyHp(-1);
                    player.modifyPoison(2);
                    Log.d(TAG, "✓ Ambush ghoul: HP -1, Poison +2. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        player.addXp(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You strike the ghoul while it feasts. Its blood poisons you.\n\n"
                                        + "💔 HP -1\n☠ Poison +2\n🔮 XP +1",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_20: Giant Spider — "Cut the victim free" ───
                // Chi phí: 3 HP → Nhận: +2 Morality
                case "plot_20":
                    player.modifyHp(-3);
                    Log.d(TAG, "✓ Cut victim free: HP -3. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        player.modifyMorality(2);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You battle the spider and slash the victim free.\n\n"
                                        + "💔 HP -3\n⚖ Morality +2",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_21: Hidden Storage — "Resupply from the cache" ───
                // Nhận: 2 Ration + 1 Potion (RewardDialog)
                case "plot_21":
                    player.modifyRation(2);
                    playSFX("sfx_stat_up_ration");
                    finishPlotEvent(
                            "You load up on preserved food and medicine.\n\n"
                                    + "🍞 Ration +2\n🧪 Receive 1 Potion",
                            0, 1, 0);
                    break;

                // ─── plot_22: Hooded Boatman — "Pay the toll" ───
                // Chi phí: 2 Gold → Nhận: +1 Morality
                case "plot_22":
                    if (player.getGold() >= 2) {
                        player.modifyGold(-2);
                        player.modifyMorality(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You pay the silent boatman. He ferries you across without incident.\n\n"
                                        + "💰 Gold -2\n⚖ Morality +1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough gold! (Need 2)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_23: The Labyrinth — "Methodically map the path" ───
                // Chi phí: 1 Ration, 2 Energy → Nhận: 1 XP
                case "plot_23":
                    if (player.getRation() >= 1 && player.getEnergy() >= 2) {
                        player.modifyRation(-1);
                        player.modifyEnergy(-2);
                        player.addXp(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You methodically map the maze and find your way out.\n\n"
                                        + "🍞 Ration -1\n⚡ Energy -2\n🔮 XP +1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough rations or energy! (Need 1 Ration + 2 Energy)",
                                Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_24: The Last Survivor — "Comfort him in his final moments" ───
                // Chi phí: 1 Energy → Nhận: +1 Morality
                case "plot_24":
                    if (player.getEnergy() >= 1) {
                        player.modifyEnergy(-1);
                        player.modifyMorality(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You hold the warrior's hand as he fades. He smiles and is gone.\n\n"
                                        + "⚡ Energy -1\n⚖ Morality +1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 1)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_25: Lost Noble — "Guide him" ───
                // Chi phí: 2 Ration, 1 Energy → Nhận: +1 Morality, 2 Gold
                case "plot_25":
                    if (player.getRation() >= 2 && player.getEnergy() >= 1) {
                        player.modifyRation(-2);
                        player.modifyEnergy(-1);
                        player.modifyMorality(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You guide the noble toward safety. He presses gold into your hand.\n\n"
                                        + "🍞 Ration -2\n⚡ Energy -1\n⚖ Morality +1\n💰 Gold +2",
                                0, 0, 2);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough rations or energy! (Need 2 Ration + 1 Energy)",
                                Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_26: Mystery Aura — "Step into the strange aura" ───
                // Nhận: 1 Loot + 1 extra Curse (không có chi phí)
                case "plot_26":
                    player.modifyCurse(1);
                    finishPlotEvent(
                            "You step into the aura. Something shifts inside you.\n\n"
                                    + "🔮 Curse +1\n📦 Receive 1 Loot",
                            1, 0, 0);
                    break;

                // ─── plot_27: The Old Mirror — "Stare into the void" ───
                // Mất 2 Morality → Nhận: 1 Loot + 1 Gold (RewardDialog)
                case "plot_27":
                    player.modifyMorality(-2);
                    finishPlotEvent(
                            "You stare into the hollow reflection. Darkness rewards you.\n\n"
                                    + "⚖ Morality -2\n📦 Receive 1 Loot + 💰 1 Gold",
                            1, 0, 1);
                    break;

                // ─── plot_28: Plague Beast — "Purge the beast" ───
                // Nhận: 3 Poison → Nhận: 1 XP + 1 Potion (RewardDialog)
                case "plot_28":
                    player.modifyPoison(3);
                    Log.d(TAG, "✓ Purge beast: Poison +3. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        player.addXp(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You destroy the plague beast at great personal cost.\n\n"
                                        + "☠ Poison +3\n🔮 XP +1\n🧪 Receive 1 Potion",
                                0, 1, 0);
                    }
                    break;

                // ─── plot_29: The Pristine Vault — "Scoop up the gold and artifacts" ───
                // Nhận: 3 Gold + 1 Loot (RewardDialog)
                case "plot_29":
                    finishPlotEvent(
                            "You scoop up the gold and ancient artifacts before the door seals.\n\n"
                                    + "💰 Gold +3\n📦 Receive 1 Loot",
                            1, 0, 3);
                    break;

                // ─── plot_30: Swarm of Rats — "Sacrifice food to distract them" ───
                // Chi phí: 1 Ration
                case "plot_30":
                    if (player.getRation() >= 1) {
                        player.modifyRation(-1);
                        finishPlotEvent(
                                "You toss your rations aside. The rats scatter after the food.\n\n"
                                        + "🍞 Ration -1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough rations!", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_31: Ritual Table — "Perform a blood sacrifice" ───
                // Chi phí: 1 HP, 2 Morality → Nhận: 2 XP
                case "plot_31":
                    player.modifyHp(-1);
                    player.modifyMorality(-2);
                    Log.d(TAG, "✓ Blood sacrifice: HP -1, Morality -2. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        player.addXp(2);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You spill your blood upon the altar. Dark knowledge surges through you.\n\n"
                                        + "💔 HP -1\n⚖ Morality -2\n🔮 XP +2",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_32: The Scar Merchant — "Trade for his wares" ───
                // Chi phí: 4 Gold → Nhận: 1 Loot + 1 Potion (RewardDialog)
                case "plot_32":
                    if (player.getGold() >= 4) {
                        player.modifyGold(-4);
                        finishPlotEvent(
                                "You trade with the hooded merchant for his wares.\n\n"
                                        + "💰 Gold -4\n📦 Receive 1 Loot + 🧪 1 Potion",
                                1, 1, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough gold! (Need 4)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_33: Secret Door — "Squeeze through" ───
                // Chi phí: 3 Energy → Nhận: 1 Loot + 1 Gold (RewardDialog)
                case "plot_33":
                    if (player.getEnergy() >= 3) {
                        player.modifyEnergy(-3);
                        finishPlotEvent(
                                "You squeeze through the brambles and find hidden treasure.\n\n"
                                        + "⚡ Energy -3\n📦 Receive 1 Loot + 💰 1 Gold",
                                1, 0, 1);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 3)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_34: Small Sewer — "Take the shortcut" ───
                // Chi phí: 3 Energy → Nhận: 1 XP
                case "plot_34":
                    if (player.getEnergy() >= 3) {
                        player.modifyEnergy(-3);
                        player.addXp(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You crawl through the disgusting sewer but emerge ahead of the danger.\n\n"
                                        + "⚡ Energy -3\n🔮 XP +1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 3)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_35: The Specter — "Perform a cleansing rite" ───
                // Chi phí: 2 Energy → Nhận: +1 Morality + 1 extra Curse
                case "plot_35":
                    if (player.getEnergy() >= 2) {
                        player.modifyEnergy(-2);
                        player.modifyMorality(1);
                        player.modifyCurse(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You perform the rite. The specter fades peacefully.\n\n"
                                        + "⚡ Energy -2\n⚖ Morality +1\n🔮 Curse +1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 2)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_36: Spirit Well — "Drop gold into the well" ───
                // Chi phí: 2 Gold → Nhận: 1 Blessing
                case "plot_36":
                    if (player.getGold() >= 2) {
                        player.modifyGold(-2);
                        player.modifyBlessing(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You drop coins into the well. The spirit nods and rises peacefully.\n\n"
                                        + "💰 Gold -2\n✨ Blessing +1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough gold! (Need 2)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_37: Stone Tomb Door — "Push the heavy stone door" ───
                // Chi phí: 2 Energy, 2 Morality → Nhận: 3 Gold + 1 Loot (RewardDialog)
                case "plot_37":
                    if (player.getEnergy() >= 2) {
                        player.modifyEnergy(-2);
                        player.modifyMorality(-2);
                        finishPlotEvent(
                                "You force open the tomb and plunder the king's burial chamber.\n\n"
                                        + "⚡ Energy -2\n⚖ Morality -2\n💰 Gold +3\n📦 Receive 1 Loot",
                                1, 0, 3);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 2)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_38: The Assailant — "Finish the job" ───
                // Tự động: -1 HP khi vào. Nhận: 2 Gold
                case "plot_38":
                    player.modifyHp(-1);
                    Log.d(TAG, "✓ Assailant strike: HP -1. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        player.modifyGold(2);
                        finishPlotEvent(
                                "You finish the assailant and take his coin.\n\n"
                                        + "💔 HP -1\n💰 Gold +2",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_39: The Bell — "Ring the bell" ───
                // Nhận: 2 Blessing + 1 extra Curse (không có chi phí)
                case "plot_39":
                    player.modifyBlessing(2);
                    player.modifyCurse(1);
                    playSFX("sfx_stat_up_all");
                    finishPlotEvent(
                            "You strike the bell. The runes blaze and fate shifts around you.\n\n"
                                    + "✨ Blessing +2\n🔮 Curse +1",
                            0, 0, 0);
                    break;

                // ─── plot_40: The Bone Pile — "Search through the pile" ───
                // Chi phí: 1 Energy, 1 Morality → Nhận: 1 Potion + 2 Gold (RewardDialog)
                case "plot_40":
                    if (player.getEnergy() >= 1) {
                        player.modifyEnergy(-1);
                        player.modifyMorality(-1);
                        finishPlotEvent(
                                "You dig through the pile and find some valuables.\n\n"
                                        + "⚡ Energy -1\n⚖ Morality -1\n🧪 Receive 1 Potion + 💰 2 Gold",
                                0, 1, 2);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 1)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_41: The Corpse — "Bury the body" ───
                // Chi phí: 1 Energy → Nhận: +1 Morality
                case "plot_41":
                    if (player.getEnergy() >= 1) {
                        player.modifyEnergy(-1);
                        player.modifyMorality(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You bow your head and bury your fallen friend.\n\n"
                                        + "⚡ Energy -1\n⚖ Morality +1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 1)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_42: The Old Bridge — "Lighten your load" ───
                // Nếu weight >= 8 → random discard 1 item. Nếu < 8 → không mất gì
                case "plot_42": {
                    int currentWeight = player.getCurrentWeight();
                    if (currentWeight >= 8) {
                        java.util.List<GameDataModels.Card> invBridge = player.getInventory();
                        if (!invBridge.isEmpty()) {
                            int idx = new java.util.Random().nextInt(invBridge.size());
                            GameDataModels.Card discarded = invBridge.remove(idx);
                            mainActivity.moveItemToDiscard(discarded);
                            finishPlotEvent(
                                    "You lighten your load to cross the bridge.\n\n"
                                            + "📦 Lost: " + discarded.name,
                                    0, 0, 0);
                        } else {
                            finishPlotEvent(
                                    "Your pack is already empty. You cross safely.",
                                    0, 0, 0);
                        }
                    } else {
                        finishPlotEvent(
                                "Your load is light enough. You cross safely.\n\n"
                                        + "⚖ Weight: " + currentWeight + "/8 — No items lost.",
                                0, 0, 0);
                    }
                    break;
                }

                // ─── plot_43: The Old Elm — "Rest under the Elm" ───
                // Nhận: +3 Energy
                case "plot_43":
                    player.modifyEnergy(3);
                    playSFX("sfx_stat_up_all");
                    finishPlotEvent(
                            "You rest under the old elm tree and feel refreshed.\n\n"
                                    + "⚡ Energy +3",
                            0, 0, 0);
                    break;

                // ─── plot_44: The Old Goblin — "Assist the old goblin" ───
                // Chi phí: 2 Energy → Nhận: +2 Morality
                case "plot_44":
                    if (player.getEnergy() >= 2) {
                        player.modifyEnergy(-2);
                        player.modifyMorality(2);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You help the old goblin woman fetch water.\n\n"
                                        + "⚡ Energy -2\n⚖ Morality +2",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 2)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_45: The Old Woman — "Help her escape the dungeon" ───
                // Chi phí: 1 Ration, 1 Energy → Nhận: +1 Morality, +1 Blessing
                case "plot_45":
                    if (player.getRation() >= 1 && player.getEnergy() >= 1) {
                        player.modifyRation(-1);
                        player.modifyEnergy(-1);
                        player.modifyMorality(1);
                        player.modifyBlessing(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You share food and guide the old woman to safety.\n\n"
                                        + "🍞 Ration -1\n⚡ Energy -1\n⚖ Morality +1\n✨ Blessing +1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough rations or energy! (Need 1 Ration + 1 Energy)",
                                Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_46: The Prisoner — "Free the prisoner" ───
                // Chi phí: 1 Energy, 3 HP → Nhận: +1 Morality, 1 Loot + 2 Gold (RewardDialog)
                case "plot_46":
                    if (player.getEnergy() >= 1) {
                        player.modifyEnergy(-1);
                        player.modifyHp(-3);
                        Log.d(TAG, "✓ Free prisoner: Energy -1, HP -3. HP=" + player.getCurrentHp());
                        if (player.isGameOver()) {
                            player.modifyCurse(currentPlot.curse);
                            mainActivity.plotDiscardDeck.add(currentPlot);
                            updateHUD();
                            handleGameOver();
                        } else {
                            player.modifyMorality(1);
                            playSFX("sfx_stat_up_all");
                            finishPlotEvent(
                                    "You quietly take the key and open the cell.\n\n"
                                            + "⚡ Energy -1\n💔 HP -3\n⚖ Morality +1\n📦 Receive 1 Loot + 💰 2 Gold",
                                    1, 0, 2);
                        }
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 1)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_47: The Trapped Stag — "Release the animal" ───
                // Nhận: +2 Morality, +1 Blessing
                case "plot_47":
                    player.modifyMorality(2);
                    player.modifyBlessing(1);
                    playSFX("sfx_stat_up_all");
                    finishPlotEvent(
                            "You carefully free the stag's leg. It leaps away into the shadows.\n\n"
                                    + "⚖ Morality +2\n✨ Blessing +1",
                            0, 0, 0);
                    break;

                // ─── plot_48: The Wolf — "Feed the wolf" ───
                // Chi phí: 1 Ration, 2 HP → Nhận: +1 Morality
                case "plot_48":
                    if (player.getRation() >= 1) {
                        player.modifyRation(-1);
                        player.modifyHp(-2);
                        player.modifyMorality(1);
                        Log.d(TAG, "✓ Feed wolf: Ration -1, HP -2, Morality +1. HP=" + player.getCurrentHp());
                        if (player.isGameOver()) {
                            player.modifyCurse(currentPlot.curse);
                            mainActivity.plotDiscardDeck.add(currentPlot);
                            updateHUD();
                            handleGameOver();
                        } else {
                            finishPlotEvent(
                                    "You share food with the wolf. It bites you in its hunger.\n\n"
                                            + "🍞 Ration -1\n💔 HP -2\n⚖ Morality +1",
                                    0, 0, 0);
                        }
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough rations!", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_49: The Wicked One — "Sell your blessings" ───
                // Chi phí: 2 Blessing → Nhận: 2 Potion (RewardDialog)
                case "plot_49":
                    if (player.getBlessing() >= 2) {
                        player.modifyBlessing(-2);
                        finishPlotEvent(
                                "You hand over your blessings to the shadowy figure.\n\n"
                                        + "✨ Blessing -2\n🧪 Receive 2 Potion",
                                0, 2, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough blessings! (Need 2)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_50: Three Cultists — "Interrupt the dark ritual" ───
                // Chi phí: 1 HP, 2 Morality → Nhận: 1 Skill
                case "plot_50":
                    player.modifyHp(-1);
                    player.modifyMorality(-2);
                    Log.d(TAG, "✓ Interrupt ritual: HP -1, Morality -2. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        drawAndLearnRandomSkill();
                        finishPlotEvent(
                                "You crash into the circle and interrupt the summoning.\n\n"
                                        + "💔 HP -1\n⚖ Morality -2\n📖 Learned 1 Skill",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_51: The Thugs' Feast — "Intervene and fight" ───
                // Chi phí: 3 HP, 1 Poison → Nhận: +2 Morality
                case "plot_51":
                    player.modifyHp(-3);
                    player.modifyPoison(1);
                    Log.d(TAG, "✓ Intervene thugs: HP -3, Poison +1. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        player.modifyMorality(2);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You fight off the thugs and free the captive traveler.\n\n"
                                        + "💔 HP -3\n☠ Poison +1\n⚖ Morality +2",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_52: The Torturer — "Slay the torturer to free the prisoner" ───
                // Chi phí: 3 HP → Nhận: +2 Morality, 2 Gold
                case "plot_52":
                    player.modifyHp(-3);
                    Log.d(TAG, "✓ Slay torturer: HP -3. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        player.modifyMorality(2);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You slay the torturer and free the prisoner.\n\n"
                                        + "💔 HP -3\n⚖ Morality +2\n💰 Gold +2",
                                0, 0, 2);
                    }
                    break;

                // ─── plot_53: Wall Worm — "Fight for the gem" ───
                // Nhận: 2 Poison → Nhận: 2 Gold
                case "plot_53":
                    player.modifyPoison(2);
                    Log.d(TAG, "✓ Fight worm: Poison +2. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        finishPlotEvent(
                                "You wrestle the gem from the creature's slime-soaked maw.\n\n"
                                        + "☠ Poison +2\n💰 Gold +2",
                                0, 0, 2);
                    }
                    break;

                // ─── plot_54: Wastewater Pit — "Risk the acid to get the pouch" ───
                // Chi phí: 3 HP → Nhận: 2 Potion (RewardDialog)
                case "plot_54":
                    player.modifyHp(-3);
                    Log.d(TAG, "✓ Risk acid: HP -3. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        finishPlotEvent(
                                "You leap across and snatch the pouch before falling back.\n\n"
                                        + "💔 HP -3\n🧪 Receive 2 Potion",
                                0, 2, 0);
                    }
                    break;

                // ─── plot_55: Winged Beast Ambush — "Fight off the ambush" ───
                // Chi phí: 4 HP → Nhận: 1 Loot + 1 XP
                case "plot_55":
                    player.modifyHp(-4);
                    Log.d(TAG, "✓ Fight winged beast: HP -4. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        player.addXp(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You tear the beast off and drive your blade through its neck.\n\n"
                                        + "💔 HP -4\n🔮 XP +1\n📦 Receive 1 Loot",
                                1, 0, 0);
                    }
                    break;

                default:
                    Log.w(TAG, "⚠ Plot ID không xác định: " + currentPlot.id);
                    finishPlotEvent("You made choice 1.", 0, 0, 0);
                    break;
            }
        });

        // ═══════════════════════════════════════
        //  NÚT 2
        // ═══════════════════════════════════════
        btnPlotOption2.setOnClickListener(v -> {
            playSFX("sfx_btn_click");
            lockAllButtons();

            switch (currentPlot.id) {

                // ─── plot_01: Abandoned Kitchen — "Quickly scavenge and flee" ───
                // Nhận: 1 Ration
                case "plot_01":
                    player.modifyRation(1);
                    playSFX("sfx_stat_up_ration");
                    finishPlotEvent(
                            "You dart in, grab what you can, and run before the insects react.\n\n"
                                    + "🍞 Ration +1",
                            0, 0, 0);
                    break;

                // ─── plot_02: Abomination Creature — "Harvest its tar" ───
                // Chi phí: 1 HP → Nhận: 1 Potion (RewardDialog)
                case "plot_02":
                    player.modifyHp(-1);
                    Log.d(TAG, "✓ Harvest tar: HP -1. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        finishPlotEvent(
                                "You scrape the acidic tar into a vial, burning your hands.\n\n"
                                        + "💔 HP -1\n🧪 Receive 1 Potion",
                                0, 1, 0);
                    }
                    break;

                // ─── plot_03: Acid Trap — "Use your pack to shield yourself" ───
                // Random discard 1 item → Nhận: 1 XP
                case "plot_03": {
                    java.util.List<GameDataModels.Card> inv03 = player.getInventory();
                    if (inv03.isEmpty()) {
                        player.addXp(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "Your pack is empty — you brace with your arms and survive.\n\n"
                                        + "🔮 XP +1",
                                0, 0, 0);
                    } else {
                        int idx03 = new java.util.Random().nextInt(inv03.size());
                        GameDataModels.Card discarded03 = inv03.remove(idx03);
                        mainActivity.moveItemToDiscard(discarded03);
                        player.addXp(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You hold your pack overhead. The acid destroys it but spares you.\n\n"
                                        + "📦 Lost: " + discarded03.name + "\n🔮 XP +1",
                                0, 0, 0);
                    }
                    break;
                }

                // ─── plot_04: Aggressive Bear — "Throw it your remaining food" ───
                // Chi phí: 1 Ration
                case "plot_04":
                    if (player.getRation() >= 1) {
                        player.modifyRation(-1);
                        finishPlotEvent(
                                "You hurl your rations at the bear. It stops and begins eating.\n\n"
                                        + "🍞 Ration -1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough rations!", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_05: The Bandit — "Fight back" ───
                // Chi phí: 3 HP → Nhận: 1 Loot (RewardDialog)
                case "plot_05":
                    player.modifyHp(-3);
                    Log.d(TAG, "✓ Fight bandit: HP -3. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        finishPlotEvent(
                                "You disarm the bandit and take what he was after.\n\n"
                                        + "💔 HP -3\n📦 Receive 1 Loot",
                                1, 0, 0);
                    }
                    break;

                // ─── plot_06: Swarm of Bats — "Use a torch to scare them" ───
                // Chi phí: 2 Ration → Nhận: 1 XP
                case "plot_06":
                    if (player.getRation() >= 2) {
                        player.modifyRation(-2);
                        player.addXp(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You burn your rations as fuel to scare the bats away.\n\n"
                                        + "🍞 Ration -2\n🔮 XP +1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough rations! (Need 2)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_07: Blade Swing Trap — "Jam the mechanism" ───
                // Random discard 1 item → Nhận: 1 XP
                case "plot_07": {
                    java.util.List<GameDataModels.Card> inv07 = player.getInventory();
                    if (inv07.isEmpty()) {
                        player.addXp(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You have nothing to jam the gears with, but improvise with debris.\n\n"
                                        + "🔮 XP +1",
                                0, 0, 0);
                    } else {
                        int idx07 = new java.util.Random().nextInt(inv07.size());
                        GameDataModels.Card discarded07 = inv07.remove(idx07);
                        mainActivity.moveItemToDiscard(discarded07);
                        player.addXp(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You jam the gears with your item. The blade screeches to a halt.\n\n"
                                        + "📦 Lost: " + discarded07.name + "\n🔮 XP +1",
                                0, 0, 0);
                    }
                    break;
                }

                // ─── plot_08: The Blood Pool — "Try to drink it" ───
                // Nhận: 6 HP + 1 extra Curse + 1 Poison
                case "plot_08":
                    player.modifyHp(6);
                    player.modifyCurse(1);
                    player.modifyPoison(1);
                    Log.d(TAG, "✓ Drink blood: HP +6, Curse +1, Poison +1.");
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        finishPlotEvent(
                                "The foul liquid burns going down but terrible vitality floods through you.\n\n"
                                        + "❤ HP +6\n🔮 Curse +1\n☠ Poison +1",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_09: Collapsed Cave — "Turn back" ───
                // Không có hiệu ứng
                case "plot_09":
                    finishPlotEvent(
                            "You turn around and find another path. Nothing happens.",
                            0, 0, 0);
                    break;

                // ─── plot_10: Column of Fire — "Ignore the voices in your head" ───
                // Không có hiệu ứng
                case "plot_10":
                    finishPlotEvent(
                            "You pretend you heard nothing and continue on your way.",
                            0, 0, 0);
                    break;

                // ─── plot_11: Strange Crow Mask — "Refuse the strange offering" ───
                // Nhận: 1 Blessing
                case "plot_11":
                    player.modifyBlessing(1);
                    playSFX("sfx_stat_up_all");
                    finishPlotEvent(
                            "You decline the vials. The crow figure tilts his head and vanishes.\n\n"
                                    + "✨ Blessing +1",
                            0, 0, 0);
                    break;

                // ─── plot_12: The Demon — "Deny the demon and fight" ───
                // Chi phí: 3 HP → Nhận: 1 XP
                case "plot_12":
                    player.modifyHp(-3);
                    Log.d(TAG, "✓ Fight demon: HP -3. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        player.addXp(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You drive your blade into the demon. It shrieks and is banished.\n\n"
                                        + "💔 HP -3\n🔮 XP +1",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_13: Door with Plants — "Burn them away" ───
                // Chi phí: 1 Ration → Nhận: 1 Potion (RewardDialog)
                case "plot_13":
                    if (player.getRation() >= 1) {
                        player.modifyRation(-1);
                        finishPlotEvent(
                                "You set fire to the vines. They shrivel and release a healing mist.\n\n"
                                        + "🍞 Ration -1\n🧪 Receive 1 Potion",
                                0, 1, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough rations!", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_14: Drunk Warrior — "Steal his expensive weapon" ───
                // Mất 2 Morality → Nhận: 2 Loot (RewardDialog)
                case "plot_14":
                    player.modifyMorality(-2);
                    finishPlotEvent(
                            "You creep over and take the broadsword while he snores.\n\n"
                                    + "⚖ Morality -2\n📦 Receive 2 Loot",
                            2, 0, 0);
                    break;

                // ─── plot_15: Flooded Cave — "Stay dry" ───
                // Không có hiệu ứng
                case "plot_15":
                    finishPlotEvent(
                            "You watch the chest from the dry bank and walk on. Nothing happens.",
                            0, 0, 0);
                    break;

                // ─── plot_16: Forbidden Knowledge — "Who will miss this?" ───
                // Mất 1 Morality → Nhận: 1 Loot (RewardDialog)
                case "plot_16":
                    player.modifyMorality(-1);
                    finishPlotEvent(
                            "You pocket some of the offerings. Nobody will know.\n\n"
                                    + "⚖ Morality -1\n📦 Receive 1 Loot",
                            1, 0, 0);
                    break;

                // ─── plot_17: Forgotten Cage — "Ignore the precarious trap" ───
                // Không có hiệu ứng
                case "plot_17":
                    finishPlotEvent(
                            "You give the swaying cage a wide berth and move on. Nothing happens.",
                            0, 0, 0);
                    break;

                // ─── plot_18: Forgotten Cave — "Forage for supplies" ───
                // Nhận: 1 Ration + 1 Potion (RewardDialog)
                case "plot_18":
                    player.modifyRation(1);
                    playSFX("sfx_stat_up_ration");
                    finishPlotEvent(
                            "You gather the medicinal fungi and fill your pack.\n\n"
                                    + "🍞 Ration +1\n🧪 Receive 1 Potion",
                            0, 1, 0);
                    break;

                // ─── plot_19: The Ghoul — "Slowly back away" ───
                // Chi phí: 1 Energy
                case "plot_19":
                    if (player.getEnergy() >= 1) {
                        player.modifyEnergy(-1);
                        finishPlotEvent(
                                "You back away silently. The ghoul returns to its meal.\n\n"
                                        + "⚡ Energy -1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 1)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_20: Giant Spider — "Loot the dead cocoons" ───
                // Mất 1 Morality → Nhận: 2 Gold
                case "plot_20":
                    player.modifyMorality(-1);
                    finishPlotEvent(
                            "You cut open the long-dead cocoons and pocket their belongings.\n\n"
                                    + "⚖ Morality -1\n💰 Gold +2",
                            0, 0, 2);
                    break;

                // ─── plot_21: Hidden Storage — "Search for hidden gold" ───
                // Nhận: 2 Gold + 1 Loot (RewardDialog)
                case "plot_21":
                    finishPlotEvent(
                            "You pry up floorboards and find a stash of coin and a locked box.\n\n"
                                    + "💰 Gold +2\n📦 Receive 1 Loot",
                            1, 0, 2);
                    break;

                // ─── plot_22: Hooded Boatman — "Swim across" ───
                // Chi phí: 2 Energy → Chi phí thêm: 1 HP
                case "plot_22":
                    if (player.getEnergy() >= 2) {
                        player.modifyEnergy(-2);
                        player.modifyHp(-1);
                        Log.d(TAG, "✓ Swim across: Energy -2, HP -1. HP=" + player.getCurrentHp());
                        if (player.isGameOver()) {
                            player.modifyCurse(currentPlot.curse);
                            mainActivity.plotDiscardDeck.add(currentPlot);
                            updateHUD();
                            handleGameOver();
                        } else {
                            finishPlotEvent(
                                    "You dive into the freezing lake and struggle to the other side.\n\n"
                                            + "⚡ Energy -2\n💔 HP -1",
                                    0, 0, 0);
                        }
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 2)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_23: The Labyrinth — "Sprint blindly through the maze" ───
                // Chi phí: 3 HP
                case "plot_23":
                    player.modifyHp(-3);
                    Log.d(TAG, "✓ Sprint maze: HP -3. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        finishPlotEvent(
                                "You sprint blindly, crashing into walls before breaking free.\n\n"
                                        + "💔 HP -3",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_24: The Last Survivor — "Just take the loot" ───
                // Mất 2 Morality → Nhận: 1 Loot (RewardDialog)
                case "plot_24":
                    player.modifyMorality(-2);
                    finishPlotEvent(
                            "You take the blade without a word and leave the warrior to the dark.\n\n"
                                    + "⚖ Morality -2\n📦 Receive 1 Loot",
                            1, 0, 0);
                    break;

                // ─── plot_25: Lost Noble — "Take the ring and run" ───
                // Mất 2 Morality → Nhận: 4 Gold
                case "plot_25":
                    player.modifyMorality(-2);
                    finishPlotEvent(
                            "You snatch the ring and sprint into the dark. The noble wails behind you.\n\n"
                                    + "⚖ Morality -2\n💰 Gold +4",
                            0, 0, 4);
                    break;

                // ─── plot_26: Mystery Aura — "Avoid the magical anomaly" ───
                // Chi phí: 1 Energy
                case "plot_26":
                    if (player.getEnergy() >= 1) {
                        player.modifyEnergy(-1);
                        finishPlotEvent(
                                "You give the pulsing light a wide berth and press on.\n\n"
                                        + "⚡ Energy -1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 1)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_27: The Old Mirror — "Smash the glass" ───
                // Nhận: 1 extra Curse + 1 Morality (không có chi phí)
                case "plot_27":
                    player.modifyCurse(1);
                    player.modifyMorality(1);
                    playSFX("sfx_stat_up_all");
                    finishPlotEvent(
                            "You shatter the glass. Your reflection grins one last time before vanishing.\n\n"
                                    + "🔮 Curse +1\n⚖ Morality +1",
                            0, 0, 0);
                    break;

                // ─── plot_28: Plague Beast — "Run past it" ───
                // Chi phí: 1 Energy
                case "plot_28":
                    if (player.getEnergy() >= 1) {
                        player.modifyEnergy(-1);
                        finishPlotEvent(
                                "You hold your breath and sprint past the wheezing beast.\n\n"
                                        + "⚡ Energy -1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 1)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_29: The Pristine Vault — "Embrace the holy aura and take the vial" ───
                // Nhận: 2 Blessing + 1 Potion (RewardDialog)
                case "plot_29":
                    player.modifyBlessing(2);
                    playSFX("sfx_stat_up_all");
                    finishPlotEvent(
                            "You cradle the holy vial. A warm light fills your chest.\n\n"
                                    + "✨ Blessing +2\n🧪 Receive 1 Potion",
                            0, 1, 0);
                    break;

                // ─── plot_30: Swarm of Rats — "Stomp your way through" ───
                // Chi phí: 1 Energy → Chi phí thêm: 1 HP
                case "plot_30":
                    if (player.getEnergy() >= 1) {
                        player.modifyEnergy(-1);
                        player.modifyHp(-1);
                        Log.d(TAG, "✓ Stomp rats: Energy -1, HP -1. HP=" + player.getCurrentHp());
                        if (player.isGameOver()) {
                            player.modifyCurse(currentPlot.curse);
                            mainActivity.plotDiscardDeck.add(currentPlot);
                            updateHUD();
                            handleGameOver();
                        } else {
                            finishPlotEvent(
                                    "You wade through the sea of rodents, stamping and crashing.\n\n"
                                            + "⚡ Energy -1\n💔 HP -1",
                                    0, 0, 0);
                        }
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 1)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_31: Ritual Table — "Take the dagger" ───
                // Nhận: 1 extra Curse + 1 Loot (RewardDialog)
                case "plot_31":
                    player.modifyCurse(1);
                    finishPlotEvent(
                            "You take the obsidian dagger. It hums with dark energy in your grip.\n\n"
                                    + "🔮 Curse +1\n📦 Receive 1 Loot",
                            1, 0, 0);
                    break;

                // ─── plot_32: The Scar Merchant — "Refuse the merchant" ───
                // Không có hiệu ứng
                case "plot_32":
                    finishPlotEvent(
                            "You shake your head and walk away. The merchant dissolves into shadow.",
                            0, 0, 0);
                    break;

                // ─── plot_33: Secret Door — "Ignore it" ───
                // Không có hiệu ứng
                case "plot_33":
                    finishPlotEvent(
                            "You seal the draft with your hand and move on. Nothing happens.",
                            0, 0, 0);
                    break;

                // ─── plot_34: Small Sewer — "Find another way" ───
                // Chi phí: 1 Ration. Nếu không có Ration → mất 3 HP thay thế
                case "plot_34":
                    if (player.getRation() >= 1) {
                        player.modifyRation(-1);
                        finishPlotEvent(
                                "You find a longer route around, consuming your rations on the way.\n\n"
                                        + "🍞 Ration -1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough rations!", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_35: The Specter — "Steel your mind and push past" ───
                // Chi phí: 1 HP (không thuộc 5 chỉ số cần check)
                case "plot_35":
                    player.modifyHp(-1);
                    Log.d(TAG, "✓ Push past specter: HP -1. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        finishPlotEvent(
                                "You grit your teeth and walk through the specter's icy form.\n\n"
                                        + "💔 HP -1",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_36: Spirit Well — "Drink the glowing water" ───
                // Nhận: 4 Energy. Chi phí: 1 HP
                case "plot_36":
                    player.modifyEnergy(4);
                    player.modifyHp(-1);
                    Log.d(TAG, "✓ Drink well: Energy +4, HP -1. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "The glowing water surges through your body. You feel a rush of power.\n\n"
                                        + "⚡ Energy +4\n💔 HP -1",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_37: Stone Tomb Door — "Respect the dead and leave" ───
                // Nhận: +1 Morality
                case "plot_37":
                    player.modifyMorality(1);
                    playSFX("sfx_stat_up_all");
                    finishPlotEvent(
                            "You bow your head and leave the tomb undisturbed.\n\n"
                                    + "⚖ Morality +1",
                            0, 0, 0);
                    break;

                // ─── plot_38: The Assailant — "Show Mercy" ───
                // Tự động: -1 HP khi vào. Nhận: 1 Blessing + 1 Morality
                case "plot_38":
                    player.modifyHp(-1);
                    Log.d(TAG, "✓ Assailant mercy: HP -1. HP=" + player.getCurrentHp());
                    if (player.isGameOver()) {
                        player.modifyCurse(currentPlot.curse);
                        mainActivity.plotDiscardDeck.add(currentPlot);
                        updateHUD();
                        handleGameOver();
                    } else {
                        player.modifyBlessing(1);
                        player.modifyMorality(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You drop the rock and help the young man to his feet.\n\n"
                                        + "💔 HP -1\n✨ Blessing +1\n⚖ Morality +1",
                                0, 0, 0);
                    }
                    break;

                // ─── plot_39: The Bell — "Ignore the urge" ───
                // Không có hiệu ứng
                case "plot_39":
                    finishPlotEvent(
                            "You resist the compulsion and walk away. The ringing fades.",
                            0, 0, 0);
                    break;

                // ─── plot_40: The Bone Pile — "Ignore the pile of bones" ───
                // Nhận: +2 Morality
                case "plot_40":
                    player.modifyMorality(2);
                    playSFX("sfx_stat_up_all");
                    finishPlotEvent(
                            "You choose to respect the dead and move on.\n\n"
                                    + "⚖ Morality +2",
                            0, 0, 0);
                    break;

                // ─── plot_41: The Corpse — "Take the money and run" ───
                // Mất 1 Morality → Nhận: 1 Loot (RewardDialog)
                case "plot_41":
                    player.modifyMorality(-1);
                    finishPlotEvent(
                            "You rifle through the pockets of your fallen friend.\n\n"
                                    + "⚖ Morality -1\n📦 Receive 1 Loot",
                            1, 0, 0);
                    break;

                // ─── plot_42: The Old Bridge — "Test the ropes" ───
                // Chi phí: 2 HP, 1 Energy
                case "plot_42":
                    if (player.getEnergy() >= 1) {
                        player.modifyHp(-2);
                        player.modifyEnergy(-1);
                        Log.d(TAG, "✓ Test ropes: HP -2, Energy -1. HP=" + player.getCurrentHp());
                        if (player.isGameOver()) {
                            player.modifyCurse(currentPlot.curse);
                            mainActivity.plotDiscardDeck.add(currentPlot);
                            updateHUD();
                            handleGameOver();
                        } else {
                            finishPlotEvent(
                                    "The ropes snap and you barely manage to climb to safety.\n\n"
                                            + "💔 HP -2\n⚡ Energy -1",
                                    0, 0, 0);
                        }
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 1)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_43: The Old Elm — "Search around the Elm" ───
                // Nhận: +2 Ration
                case "plot_43":
                    player.modifyRation(2);
                    playSFX("sfx_stat_up_ration");
                    finishPlotEvent(
                            "You forage around the elm and find edible mushrooms.\n\n"
                                    + "🍞 Ration +2",
                            0, 0, 0);
                    break;

                // ─── plot_44: The Old Goblin — "Rob the old hag" ───
                // Mất 2 Morality → Nhận: 1 Potion + 2 Gold (RewardDialog)
                case "plot_44":
                    player.modifyMorality(-2);
                    finishPlotEvent(
                            "You rob the old goblin woman of her potions and coins.\n\n"
                                    + "⚖ Morality -2\n🧪 Receive 1 Potion + 💰 2 Gold",
                            0, 1, 2);
                    break;

                // ─── plot_45: The Old Woman — "Leave her and search instead" ───
                // Mất 1 Morality → Nhận: 1 Loot (RewardDialog)
                case "plot_45":
                    player.modifyMorality(-1);
                    finishPlotEvent(
                            "You leave the old woman in the dark and take what she dropped.\n\n"
                                    + "⚖ Morality -1\n📦 Receive 1 Loot",
                            1, 0, 0);
                    break;

                // ─── plot_46: The Prisoner — "Take money and run" ───
                // Mất 1 Morality → Nhận: 2 Gold
                case "plot_46":
                    player.modifyMorality(-1);
                    finishPlotEvent(
                            "You grab the gold from the table and slip away.\n\n"
                                    + "⚖ Morality -1\n💰 Gold +2",
                            0, 0, 2);
                    break;

                // ─── plot_47: The Trapped Stag — "Time for a feast" ───
                // Mất 2 Morality → Nhận: 3 HP, 2 Energy
                case "plot_47":
                    player.modifyMorality(-2);
                    player.modifyHp(3);
                    player.modifyEnergy(2);
                    playSFX("sfx_stat_up_all");
                    finishPlotEvent(
                            "You slaughter the stag and feast on its flesh.\n\n"
                                    + "❤ HP +3\n⚡ Energy +2\n⚖ Morality -2",
                            0, 0, 0);
                    break;

                // ─── plot_48: The Wolf — "Ignore the wolf" ───
                // Mất 1 Morality
                case "plot_48":
                    player.modifyMorality(-1);
                    finishPlotEvent(
                            "You look at the wolf one last time and walk away.\n\n"
                                    + "⚖ Morality -1",
                            0, 0, 0);
                    break;

                // ─── plot_49: The Wicked One — "Walk away" ───
                // Không có hiệu ứng
                case "plot_49":
                    finishPlotEvent(
                            "You keep your distance and walk away. Nothing happens.",
                            0, 0, 0);
                    break;

                // ─── plot_50: Three Cultists — "Ignore them and run away" ───
                // Chi phí: 2 Energy → Nhận: 1 Blessing
                case "plot_50":
                    if (player.getEnergy() >= 2) {
                        player.modifyEnergy(-2);
                        player.modifyBlessing(1);
                        playSFX("sfx_stat_up_all");
                        finishPlotEvent(
                                "You sprint away from the ritual chamber. Your soul feels lighter.\n\n"
                                        + "⚡ Energy -2\n✨ Blessing +1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 2)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_51: The Thugs' Feast — "Keep moving on" ───
                // Mất 1 Morality
                case "plot_51":
                    player.modifyMorality(-1);
                    finishPlotEvent(
                            "You look away and keep walking. The screaming fades behind you.\n\n"
                                    + "⚖ Morality -1",
                            0, 0, 0);
                    break;

                // ─── plot_52: The Torturer — "Sneak away quietly" ───
                // Mất 1 Morality
                case "plot_52":
                    player.modifyMorality(-1);
                    finishPlotEvent(
                            "You back away from the doorway without making a sound.\n\n"
                                    + "⚖ Morality -1",
                            0, 0, 0);
                    break;

                // ─── plot_53: Wall Worm — "Sneak past carefully" ───
                // Chi phí: 1 Energy
                case "plot_53":
                    if (player.getEnergy() >= 1) {
                        player.modifyEnergy(-1);
                        finishPlotEvent(
                                "You edge past the blind worm as it thrashes at empty air.\n\n"
                                        + "⚡ Energy -1",
                                0, 0, 0);
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 1)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                // ─── plot_54: Wastewater Pit — "Walk away safely" ───
                // Không có hiệu ứng
                case "plot_54":
                    finishPlotEvent(
                            "You back away from the churning acid pit. Nothing happens.",
                            0, 0, 0);
                    break;

                // ─── plot_55: Winged Beast Ambush — "Flee into the dark" ───
                // Chi phí: 1 Energy → Chi phí thêm: 1 HP
                case "plot_55":
                    if (player.getEnergy() >= 1) {
                        player.modifyEnergy(-1);
                        player.modifyHp(-1);
                        Log.d(TAG, "✓ Flee ambush: Energy -1, HP -1. HP=" + player.getCurrentHp());
                        if (player.isGameOver()) {
                            player.modifyCurse(currentPlot.curse);
                            mainActivity.plotDiscardDeck.add(currentPlot);
                            updateHUD();
                            handleGameOver();
                        } else {
                            finishPlotEvent(
                                    "You shake the beast loose and sprint into the darkness.\n\n"
                                            + "⚡ Energy -1\n💔 HP -1",
                                    0, 0, 0);
                        }
                    } else {
                        unlockAllButtons();
                        Toast.makeText(requireContext(),
                                "Not enough energy! (Need 1)", Toast.LENGTH_SHORT).show();
                    }
                    break;

                default:
                    Log.w(TAG, "⚠ Plot ID không xác định: " + currentPlot.id);
                    finishPlotEvent("You made choice 2.", 0, 0, 0);
                    break;
            }
        });
    }

    // =====================================================================
    //  KẾT THÚC SỰ KIỆN PLOT — CỘNG CURSE + REWARD DIALOG
    // =====================================================================

    // =====================================================================
    //  HELPER: HỌC 1 SKILL NGẪU NHIÊN
    // =====================================================================

    /**
     * Rút 1 lá Skill ngẫu nhiên từ skillDrawDeck và thêm vào Player.
     * Nếu hết deck → xáo lại từ discard. Nếu cả 2 rỗng → không làm gì.
     */
    private void drawAndLearnRandomSkill() {
        if (mainActivity.skillDrawDeck.isEmpty()) {
            if (!mainActivity.skillDiscardDeck.isEmpty()) {
                mainActivity.skillDrawDeck.addAll(mainActivity.skillDiscardDeck);
                mainActivity.skillDiscardDeck.clear();
                Collections.shuffle(mainActivity.skillDrawDeck);
            } else {
                Log.w(TAG, "⚠ Không còn Skill nào trong deck!");
                Toast.makeText(requireContext(), "No more skills available!", Toast.LENGTH_SHORT).show();
                return;
            }
        }
        GameDataModels.SkillData skill = mainActivity.skillDrawDeck.remove(0);
        player.addItemToInventory(skill);
        triggerItemPickupAnimation(skill);
        Log.d(TAG, "📖 Learned skill: " + skill.name);
        Toast.makeText(requireContext(), "📖 Learned: " + skill.name, Toast.LENGTH_SHORT).show();
    }

    /**
     * Kết thúc sự kiện Plot (không hiện AlertDialog):
     *   1. Cộng Curse từ lá bài vào player.
     *   2. Vứt lá bài Plot vào plotDiscardDeck.
     *   3. Cập nhật HUD.
     *   4. Kiểm tra GameOver.
     *   5. Nếu có phần thưởng (loot/potion/gold > 0) → mở RewardDialogFragment.
     *   6. Nếu không có phần thưởng → gửi signal và pop.
     *
     * @param message      Log message (không hiện dialog nữa)
     * @param rewardLoot   Số lá Loot bốc qua RewardDialog (0 = không có)
     * @param rewardPotion Số lá Potion bốc qua RewardDialog (0 = không có)
     * @param rewardGold   Số Gold nhận qua RewardDialog (0 = không có)
     */
    private void finishPlotEvent(String message, int rewardLoot, int rewardPotion, int rewardGold) {
        if (!isAdded()) return;

        Log.d(TAG, "📝 " + currentPlot.name + ": " + message);

        // 1. Cộng Curse vào Player
        player.modifyCurse(currentPlot.curse);
        Log.d(TAG, "🔮 Curse +" + currentPlot.curse
                + " → Tổng Curse: " + player.getCurse());

        // ═══ Environment: Deathgrotto (env_03) → Giảm 1 Curse sau khi hoàn thành Plot ═══
        String envId = null;
        if (mainActivity.currentEnvironment != null) {
            envId = mainActivity.currentEnvironment.id;
        }
        if ("environment_03".equals(envId)) {
            player.modifyCurse(-1);
            Log.d(TAG, "🌍 Deathgrotto: Curse -1 sau Plot → Tổng Curse: " + player.getCurse());
        }

        // 2. Vứt lá bài Plot vào xấp bỏ
        mainActivity.plotDiscardDeck.add(currentPlot);
        Log.d(TAG, "♻ Vứt Plot '" + currentPlot.name + "' vào Discard");

        // 3. Cập nhật HUD
        updateHUD();

        // 4. Kiểm tra GameOver (HP <= 0 hoặc Poison >= HP)
        if (player.isGameOver()) {
            handleGameOver();
            return;
        }

        // Lưu FM reference TRƯỚC khi pop (fragment sắp bị detach)
        FragmentManager fm = getParentFragmentManager();

        boolean hasReward = (rewardLoot > 0 || rewardPotion > 0 || rewardGold > 0);

        // 5. Xử lý phần thưởng hoặc quay lại bàn chơi
        if (hasReward) {
            // CÓ phần thưởng → Pop ClearingFragment trước, sau đó mở RewardDialog
            GameMainFragment.popWithDoorTransition(this);

            RewardDialogFragment rewardDialog = new RewardDialogFragment(
                    rewardLoot, rewardPotion, rewardGold, 0);
            rewardDialog.setShouldPopEventOnDismiss(false);
            rewardDialog.show(fm, "RewardDialog");

            Log.d(TAG, "🎁 Mở RewardDialog: Loot=" + rewardLoot
                    + ", Potion=" + rewardPotion + ", Gold=" + rewardGold);
        } else {
            // KHÔNG có phần thưởng → Gửi signal và pop trực tiếp
            fm.setFragmentResult("door_resolved_key", new Bundle());
            GameMainFragment.popWithDoorTransition(this);

            Log.d(TAG, "✓ Plot hoàn tất. Quay lại bàn chơi.");
        }
    }

    // =====================================================================
    //  GAME OVER
    // =====================================================================

    /**
     * Xử lý khi Player chết (HP <= 0 hoặc Poison >= HP).
     * Dùng Activity-level FragmentManager vì ClearingFragment là nested fragment.
     */
    private void handleGameOver() {
        if (!isAdded()) return;

        Toast.makeText(requireContext(), "💀 Game Over!", Toast.LENGTH_SHORT).show();
        Log.d(TAG, "💀 Player chết trong Plot event! HP = " + player.getCurrentHp());

        GameOverFragment gameOverFragment = GameOverFragment.newInstance(false);
        requireActivity().getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, gameOverFragment)
                .commit();
    }

    // =====================================================================
    //  CẬP NHẬT HUD
    // =====================================================================

    private void playSFX(String name) {
        MainActivity ma = (MainActivity) getActivity();
        if (ma != null && ma.soundManager != null) ma.soundManager.playSFX(name);
    }

    /**
     * Gọi hàm updateHUD() của GameMainFragment cha (parent fragment).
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

    // =====================================================================
    //  KHÓA / MỞ KHÓA NÚT (CHỐNG BẤM DOUBLE)
    // =====================================================================

    /**
     * Disable cả 2 nút lựa chọn và làm mờ.
     */
    private void lockAllButtons() {
        btnPlotOption1.setEnabled(false);
        btnPlotOption2.setEnabled(false);
        btnPlotOption1.setAlpha(0.4f);
        btnPlotOption2.setAlpha(0.4f);
    }

    /**
     * Enable lại cả 2 nút (dùng khi check điều kiện thất bại, VD: không đủ Gold/Ration).
     */
    private void unlockAllButtons() {
        btnPlotOption1.setEnabled(true);
        btnPlotOption2.setEnabled(true);
        btnPlotOption1.setAlpha(1.0f);
        btnPlotOption2.setAlpha(1.0f);
    }
}
