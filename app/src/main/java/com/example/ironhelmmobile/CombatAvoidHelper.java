package com.example.ironhelmmobile;

import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

/**
 * CombatAvoidHelper — Handles the "Avoid Conflict" mechanic chain
 * (Skill-based, Loot-based, and resource-based avoidance).
 */
class CombatAvoidHelper {

    final CombatFragment f;

    CombatAvoidHelper(CombatFragment fragment) {
        this.f = fragment;
    }

    // ====================================================================
    // AVOID CONFLICT CHAIN
    // ====================================================================

    void checkAvoidConflict(Runnable onProceedToCombat) {
        if (f.currentMonster == null || !f.isAdded()) {
            onProceedToCombat.run();
            return;
        }

        // SKILL: Conceal (skill_03) — Skirmish avoid attempt
        if ("skirmish".equalsIgnoreCase(f.doorType) && f.player != null && f.player.hasSkill("skill_03")) {
            if (f.player.hasEquipped("loot_07")) {
                f.appendLog("⚔️ Scale Armor restricts stealth abilities! Cannot use Conceal.");
            } else {
                GameDialogHelper.showConfirmDialog(f.requireContext(), "Conceal",
                        "Use Conceal to avoid this skirmish?\n\nRoll 1d6:\n• 1-2: Fail! Take 2 DMG, then fight.\n• 3-4: Fail, fight normally.\n• 5-6: Success! Skirmish avoided.",
                        "Yes (Conceal)", "No",
                        () -> {
                            int roll = f.random.nextInt(6) + 1;
                            f.appendLog("🌫️ Conceal attempt... Rolled: " + roll);
                            if (roll >= 5) {
                                f.appendLog("🌫️ Conceal successful! Skirmish avoided.");
                                Toast.makeText(f.requireContext(), "🌫️ Conceal successful! (Rolled " + roll + ")", Toast.LENGTH_SHORT).show();
                                {
                                    MainActivity maAch = (MainActivity) f.getActivity();
                                    if (maAch != null) AchievementManager.getInstance().addCombatAvoid(maAch);
                                }
                                if (f.player.hasSkill("skill_14")) {
                                    f.player.modifyEnergy(2);
                                    f.player.modifyHp(1);
                                    f.appendLog("💨 Dash: +2 Energy, +1 HP for avoiding combat!");
                                }
                                MainActivity ma = (MainActivity) f.getActivity();
                                if (ma != null) {
                                    ma.monsterDiscardDeck.add(f.currentMonster);
                                }
                                f.getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());
                                GameMainFragment.popWithDoorTransition(f);
                            } else if (roll <= 2) {
                                // Conceal failed with penalty — continue avoid chain for remaining options
                                f.appendLog("🌫️ Conceal failed! You stumble and take 2 damage!");
                                Toast.makeText(f.requireContext(), "🌫️ Conceal failed! -2 HP (Rolled " + roll + ")", Toast.LENGTH_SHORT).show();
                                f.player.modifyHp(-2);
                                f.updatePlayerUI();
                                if (f.player.isGameOver()) {
                                    f.handleGameOver();
                                } else {
                                    checkLootAvoidConflict(onProceedToCombat);
                                }
                            } else {
                                // Conceal failed normally — continue avoid chain for remaining options
                                f.appendLog("🌫️ Conceal failed! But you may still use other options.");
                                Toast.makeText(f.requireContext(), "🌫️ Conceal failed! (Rolled " + roll + ")", Toast.LENGTH_SHORT).show();
                                checkLootAvoidConflict(onProceedToCombat);
                            }
                        },
                        // Player chose NOT to use Conceal → continue checking other avoid options
                        () -> checkLootAvoidConflict(onProceedToCombat)
                );
                return;
            }
        }

        // SKILL: Sixth Sense (skill_19) — Ambush avoid with 2 energy
        if ("ambush".equalsIgnoreCase(f.doorType) && f.player != null && f.player.hasSkill("skill_19")) {
            if (f.player.getEnergy() >= 2) {
                GameDialogHelper.showConfirmDialog(f.requireContext(), "Sixth Sense",
                        "Use Sixth Sense to avoid this Ambush?\n(Costs 2 Energy)",
                        "Yes (Avoid)", "No (Fight)",
                        () -> {
                            f.player.modifyEnergy(-2);
                            f.appendLog("🔮 Sixth Sense: You sense the danger and slip away! (-2 Energy)");
                            {
                                MainActivity maAch = (MainActivity) f.getActivity();
                                if (maAch != null) AchievementManager.getInstance().addCombatAvoid(maAch);
                            }
                            if (f.player.hasSkill("skill_14")) {
                                f.player.modifyEnergy(2);
                                f.player.modifyHp(1);
                                f.appendLog("💨 Dash: +2 Energy, +1 HP for avoiding combat!");
                            }
                            MainActivity ma = (MainActivity) f.getActivity();
                            if (ma != null) {
                                ma.monsterDiscardDeck.add(f.currentMonster);
                            }
                            f.getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());
                            GameMainFragment.popWithDoorTransition(f);
                        },
                        () -> checkLootAvoidConflict(onProceedToCombat)
                );
                return;
            }
        }

        checkLootAvoidConflict(onProceedToCombat);
    }

    void checkLootAvoidConflict(Runnable onProceedToCombat) {
        if (!f.isAdded() || f.player == null || f.currentMonster == null) {
            proceedToDefaultAvoid(onProceedToCombat);
            return;
        }

        String dType = f.doorType != null ? f.doorType.toLowerCase() : "";
        String monWeakness = f.currentMonster.weakness != null ? f.currentMonster.weakness.toLowerCase() : "";

        // Magic Ring (loot_06, Accessory) — Ambush only, once per level
        if ("ambush".equals(dType)
                && f.player.hasItem("loot_06")
                && !f.player.usedItemsThisLevel.contains("loot_06")) {
            GameDialogHelper.showConfirmDialog(f.requireContext(), "Magic Ring",
                    "Use Magic Ring to avoid this Ambush?\n(Once per dungeon level)",
                    "Yes", "No",
                    () -> {
                        f.player.usedItemsThisLevel.add("loot_06");
                        f.appendLog("💍 Magic Ring glows! Ambush avoided.");
                        avoidAndClose();
                    },
                    () -> checkLootAvoid_Robes(onProceedToCombat, dType, monWeakness)
            );
            return;
        }

        checkLootAvoid_Robes(onProceedToCombat, dType, monWeakness);
    }

    private void checkLootAvoid_Robes(Runnable onProceedToCombat, String dType, String monWeakness) {
        if ("skirmish".equals(dType)
                && f.player.hasEquipped("loot_23")
                && !f.player.usedItemsThisLevel.contains("loot_23")) {
            GameDialogHelper.showConfirmDialog(f.requireContext(), "Robes",
                    "Use Robes to avoid this Skirmish?\n(Once per dungeon level)",
                    "Yes", "No",
                    () -> {
                        f.player.usedItemsThisLevel.add("loot_23");
                        f.appendLog("🧥 Robes conceal you! Skirmish avoided.");
                        avoidAndClose();
                    },
                    () -> checkLootAvoid_DoorWedge(onProceedToCombat, dType, monWeakness)
            );
            return;
        }
        checkLootAvoid_DoorWedge(onProceedToCombat, dType, monWeakness);
    }

    private void checkLootAvoid_DoorWedge(Runnable onProceedToCombat, String dType, String monWeakness) {
        if (("ambush".equals(dType) || "skirmish".equals(dType)) && f.player.hasItem("loot_27")) {
            GameDialogHelper.showConfirmDialog(f.requireContext(), "Door Wedge",
                    "Discard Door Wedge to avoid this conflict?\n(Item will be consumed)",
                    "Yes", "No",
                    () -> {
                        GameDataModels.Card wedgeCard = null;
                        for (GameDataModels.Card c : f.player.getInventory()) {
                            if (c instanceof GameDataModels.LootData && "loot_27".equals(c.id)) {
                                wedgeCard = c;
                                break;
                            }
                        }
                        if (wedgeCard != null) {
                            f.player.getInventory().remove(wedgeCard);
                            MainActivity ma = (MainActivity) f.getActivity();
                            if (ma != null) ma.moveItemToDiscard(wedgeCard);
                        }
                        f.appendLog("🚪 Door Wedge jammed the door! Conflict avoided.");
                        avoidAndClose();
                    },
                    () -> checkLootAvoid_Mask(onProceedToCombat, monWeakness)
            );
            return;
        }
        checkLootAvoid_Mask(onProceedToCombat, monWeakness);
    }

    private void checkLootAvoid_Mask(Runnable onProceedToCombat, String monWeakness) {
        if ("undead".equals(monWeakness)
                && f.currentMonster.hp >= 7
                && f.player.hasEquipped("loot_32")) {
            GameDialogHelper.showConfirmDialog(f.requireContext(), "Mask of Mizlak",
                    "Use Mask of Mizlak to avoid this Undead?\n(Reusable)",
                    "Yes", "No",
                    () -> {
                        f.appendLog("🎭 Mask of Mizlak frightens the undead! Combat avoided.");
                        avoidAndClose();
                    },
                    () -> checkLootAvoid_Cloak(onProceedToCombat)
            );
            return;
        }
        checkLootAvoid_Cloak(onProceedToCombat);
    }

    private void checkLootAvoid_Cloak(Runnable onProceedToCombat) {
        if (f.currentMonster.hp <= 8
                && f.player.hasEquipped("loot_48")
                && !f.player.usedItemsThisLevel.contains("loot_48")) {
            GameDialogHelper.showConfirmDialog(f.requireContext(), "Cultist's Cloak",
                    "Use Cultist's Cloak to avoid this enemy?\n(Once per dungeon level)",
                    "Yes", "No",
                    () -> {
                        f.player.usedItemsThisLevel.add("loot_48");
                        f.appendLog("🧛 Cultist's Cloak intimidates the enemy! Combat avoided.");
                        avoidAndClose();
                    },
                    () -> proceedToDefaultAvoid(onProceedToCombat)
            );
            return;
        }
        proceedToDefaultAvoid(onProceedToCombat);
    }

    void avoidAndClose() {
        MainActivity maAch = (MainActivity) f.getActivity();
        if (maAch != null) {
            AchievementManager.getInstance().addCombatAvoid(maAch);
        }

        if (f.player != null && f.player.hasSkill("skill_14")) {
            f.player.modifyEnergy(2);
            f.player.modifyHp(1);
            f.appendLog("💨 Dash: +2 Energy, +1 HP for avoiding combat!");
        }

        if (f.player != null && f.player.hasItem("loot_11")) {
            f.player.modifyMorality(1);
            f.appendLog("🪔 Lamp: +1 Morality for avoiding combat!");
        }

        MainActivity ma = (MainActivity) f.getActivity();
        if (ma != null && f.currentMonster != null) {
            ma.monsterDiscardDeck.add(f.currentMonster);
        }

        f.getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());
        GameMainFragment.popWithDoorTransition(f);
    }

    void proceedToDefaultAvoid(Runnable onProceedToCombat) {
        if (f.currentMonster == null || !f.isAdded()) {
            onProceedToCombat.run();
            return;
        }

        String resourceName = null;
        int resourceCost = 0;

        switch (f.currentMonster.id) {
            case "mon_01": resourceName = "Gold"; resourceCost = 1; break;
            case "mon_02": resourceName = "Gold"; resourceCost = 2; break;
            case "mon_04": resourceName = "Gold"; resourceCost = 3; break;
            case "mon_11": resourceName = "Ration"; resourceCost = 1; break;
            case "mon_21": resourceName = "Ration"; resourceCost = 2; break;
            case "mon_23": resourceName = "Ration"; resourceCost = 2; break;
            case "mon_29": resourceName = "Ration"; resourceCost = 1; break;
            case "mon_38": resourceName = "Ration"; resourceCost = 3; break;
            case "mon_34": resourceName = "Blessing"; resourceCost = 1; break;
            case "mon_37": resourceName = "Blessing"; resourceCost = 1; break;
            default:
                onProceedToCombat.run();
                return;
        }

        boolean hasEnoughResource;
        if ("Gold".equals(resourceName)) {
            hasEnoughResource = f.player.getGold() >= resourceCost;
        } else if ("Ration".equals(resourceName)) {
            hasEnoughResource = f.player.getRation() >= resourceCost;
        } else {
            hasEnoughResource = f.player.getBlessing() >= resourceCost;
        }

        final String fResourceName = resourceName;
        final int fResourceCost = resourceCost;

        GameDialogHelper.showConfirmDialog(f.requireContext(), "Avoid Conflict?",
                "Monster " + f.currentMonster.name + " has an effect: \n\""
                        + f.currentMonster.eff1 + "\"\n\n"
                        + "Do you want to pay " + resourceCost + " " + resourceName
                        + " to skip this battle?",
                "Yes", "NO (Fight!)",
                () -> {
                    boolean stillEnough;
                    if ("Gold".equals(fResourceName)) {
                        stillEnough = f.player.getGold() >= fResourceCost;
                    } else if ("Ration".equals(fResourceName)) {
                        stillEnough = f.player.getRation() >= fResourceCost;
                    } else {
                        stillEnough = f.player.getBlessing() >= fResourceCost;
                    }

                    if (!stillEnough) {
                        if (f.getContext() != null) {
                            Toast.makeText(f.getContext(), "Not enough " + fResourceName, Toast.LENGTH_SHORT).show();
                        }
                        onProceedToCombat.run();
                        return;
                    }

                    if ("Gold".equals(fResourceName)) {
                        f.player.setGold(f.player.getGold() - fResourceCost);
                    } else if ("Ration".equals(fResourceName)) {
                        f.player.setRation(f.player.getRation() - fResourceCost);
                    } else {
                        f.player.modifyBlessing(-fResourceCost);
                    }

                    Log.d(CombatFragment.TAG, "🏳️ Avoided " + f.currentMonster.name
                            + " | Cost: " + fResourceCost + " " + fResourceName);

                    if ("mon_11".equals(f.currentMonster.id)) {
                        f.player.modifyMorality(1);
                        f.appendLog("😈 You help the wolf have meal.");
                    }
                    if (f.player.hasSkill("skill_14")) {
                        f.player.modifyEnergy(2);
                        f.player.modifyHp(1);
                        f.appendLog("💨 Dash: +2 Energy, +1 HP for avoiding combat!");
                    }

                    MainActivity ma = (MainActivity) f.getActivity();
                    if (ma != null) {
                        ma.monsterDiscardDeck.add(f.currentMonster);
                        AchievementManager.getInstance().addCombatAvoid(ma);
                    }

                    try { f.updatePlayerUI(); } catch (Exception ignored) {}
                    try {
                        GameMainFragment gm = f.getGameMain();
                        if (gm != null) gm.updateHUD();
                    } catch (Exception ignored) {}

                    f.getParentFragmentManager().setFragmentResult("door_resolved_key", new Bundle());
                    GameMainFragment.popWithDoorTransition(f);
                },
                () -> onProceedToCombat.run()
        );
    }
}

