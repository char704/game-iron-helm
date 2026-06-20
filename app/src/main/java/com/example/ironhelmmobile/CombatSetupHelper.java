package com.example.ironhelmmobile;

import android.animation.ObjectAnimator;
import android.util.Log;
import android.view.View;
import android.widget.Toast;
import android.view.animation.AccelerateDecelerateInterpolator;

import java.util.Collections;

/**
 * CombatSetupHelper — Handles monster/boss drawing from decks,
 * displaying combat info, and initializing combat stats.
 */
class CombatSetupHelper {

    final CombatFragment f;

    CombatSetupHelper(CombatFragment fragment) {
        this.f = fragment;
    }

    // ====================================================================
    // PHẦN 1: BỐC QUÁI VẬT / BOSS TỪ DECK
    // ====================================================================

    void drawMonsterFromDeck(MainActivity mainActivity) {
        if (mainActivity == null) {
            Log.e(CombatFragment.TAG, "❌ drawMonsterFromDeck: mainActivity is null");
            f.currentMonster = null;
            return;
        }

        int currentFloor = (f.player != null) ? f.player.dungeonLevel : 1;
        int maxAttempts = mainActivity.monsterDrawDeck.size() + mainActivity.monsterDiscardDeck.size();
        if (maxAttempts <= 0) {
            Log.e(CombatFragment.TAG, "❌ No monsters left in either deck!");
            f.currentMonster = null;
            return;
        }

        int attempts = 0;
        GameDataModels.MonsterData drawnMonster = null;
        GameDataModels.MonsterData lastDrawn = null;

        while (attempts < maxAttempts) {
            if (mainActivity.monsterDrawDeck.isEmpty()) {
                Log.d(CombatFragment.TAG, "⚠️ Monster deck empty! Reshuffling...");
                mainActivity.monsterDrawDeck.addAll(mainActivity.monsterDiscardDeck);
                mainActivity.monsterDiscardDeck.clear();
                Collections.shuffle(mainActivity.monsterDrawDeck);
                Log.d(CombatFragment.TAG, "✓ Monster deck reshuffled. Count: " + mainActivity.monsterDrawDeck.size());
            }

            if (mainActivity.monsterDrawDeck.isEmpty()) break;

            drawnMonster = mainActivity.monsterDrawDeck.remove(0);
            attempts++;
            lastDrawn = drawnMonster;

            boolean isValid = false;
            try {
                if (currentFloor == 1 && drawnMonster.baseDamage <= 1) {
                    isValid = true;
                } else if (currentFloor == 2 && drawnMonster.baseDamage > 0 && drawnMonster.baseDamage <= 2) {
                    isValid = true;
                } else if (currentFloor == 3 && drawnMonster.baseDamage >= 2 && drawnMonster.baseDamage <= 3) {
                    isValid = true;
                } else if (currentFloor == 4 && drawnMonster.baseDamage >= 2) {
                    isValid = true;
                } else if (currentFloor == 5 && drawnMonster.baseDamage >= 3) {
                    isValid = true;
                }
            } catch (Exception e) {
                isValid = false;
            }

            if (isValid) {
                f.currentMonster = drawnMonster;
                String info = "✓ Drew monster: " + f.currentMonster.name
                        + " | HP: " + f.currentMonster.hp
                        + " | DMG: " + f.currentMonster.baseDamage
                        + " | Weakness: " + f.currentMonster.weakness;
                Log.d(CombatFragment.TAG, info);
                f.appendLog(info);
                return;
            } else {
                mainActivity.monsterDiscardDeck.add(drawnMonster);
            }
        }

        if (lastDrawn != null) {
            mainActivity.monsterDiscardDeck.remove(lastDrawn);
            f.currentMonster = lastDrawn;
            String warn = "⚠️ Failsafe triggered: Forced to use " + f.currentMonster.name
                    + " | HP: " + f.currentMonster.hp
                    + " | DMG: " + f.currentMonster.baseDamage;
            Log.d(CombatFragment.TAG, warn);
            f.appendLog(warn);
            return;
        }

        Log.e(CombatFragment.TAG, "❌ No monsters could be drawn after attempts: " + attempts);
        f.currentMonster = null;
    }

    void drawBossFromDeck(MainActivity mainActivity) {
        if (mainActivity.bossDrawDeck.isEmpty()) {
            if (!mainActivity.bossDiscardDeck.isEmpty()) {
                mainActivity.bossDrawDeck.addAll(mainActivity.bossDiscardDeck);
                mainActivity.bossDiscardDeck.clear();
                Collections.shuffle(mainActivity.bossDrawDeck);
                Log.d(CombatFragment.TAG, "♻ Boss deck reshuffled. Count: " + mainActivity.bossDrawDeck.size());
            } else {
                Log.e(CombatFragment.TAG, "❌ No bosses left in either deck!");
                f.currentMonster = null;
                return;
            }
        }

        GameDataModels.BossData foundBoss = null;
        if (f.bossId != null) {
            for (int i = 0; i < mainActivity.bossDrawDeck.size(); i++) {
                if (f.bossId.equals(mainActivity.bossDrawDeck.get(i).id)) {
                    foundBoss = mainActivity.bossDrawDeck.remove(i);
                    break;
                }
            }
        }

        if (foundBoss == null && !mainActivity.bossDrawDeck.isEmpty()) {
            foundBoss = mainActivity.bossDrawDeck.remove(0);
            Log.d(CombatFragment.TAG, "⚠ bossId='" + f.bossId
                    + "' not found, drawing random Boss: " + foundBoss.name);
        }

        if (foundBoss == null) {
            Log.e(CombatFragment.TAG, "❌ Unable to draw Boss!");
            f.currentMonster = null;
            return;
        }

        f.currentBossData = foundBoss;
        f.currentMonster = new GameDataModels.MonsterData();
        f.currentMonster.id = foundBoss.id;
        f.currentMonster.name = foundBoss.name;
        f.currentMonster.imageName = foundBoss.imageName;
        f.currentMonster.hp = foundBoss.hp;
        f.currentMonster.baseDamage = foundBoss.baseDamage;
        f.currentMonster.rewardType = foundBoss.rewardType;
        f.currentMonster.lootGold = foundBoss.lootGold;
        f.currentMonster.exp = foundBoss.exp;
        f.currentMonster.weakness = foundBoss.weakness;
        f.currentMonster.eff1 = foundBoss.eff1;

        Log.d(CombatFragment.TAG, "🔥 BOSS summoned: " + f.currentMonster.name
                + " | HP: " + f.currentMonster.hp
                + " | DMG: " + f.currentMonster.baseDamage
                + " | Weakness: " + f.currentMonster.weakness);
    }

    void drawMiniBossFromDeck(MainActivity mainActivity) {
        if (mainActivity.minibossDrawDeck.isEmpty()) {
            if (!mainActivity.minibossDiscardDeck.isEmpty()) {
                mainActivity.minibossDrawDeck.addAll(mainActivity.minibossDiscardDeck);
                mainActivity.minibossDiscardDeck.clear();
                Collections.shuffle(mainActivity.minibossDrawDeck);
                Log.d(CombatFragment.TAG, "♻ Mini-Boss deck reshuffled. Count: " + mainActivity.minibossDrawDeck.size());
            } else {
                Log.e(CombatFragment.TAG, "❌ No mini-bosses left in either deck!");
                f.currentMonster = null;
                return;
            }
        }

        GameDataModels.MonsterData foundMiniBoss = null;

        if (f.bossId != null && f.bossId.startsWith("miniboss_")) {
            for (int i = 0; i < mainActivity.minibossDrawDeck.size(); i++) {
                if (f.bossId.equals(mainActivity.minibossDrawDeck.get(i).id)) {
                    foundMiniBoss = mainActivity.minibossDrawDeck.remove(i);
                    break;
                }
            }
        }

        if (foundMiniBoss == null && !mainActivity.minibossDrawDeck.isEmpty()) {
            foundMiniBoss = mainActivity.minibossDrawDeck.remove(0);
            Log.d(CombatFragment.TAG, "⚔️ Drawing Mini-Boss: " + foundMiniBoss.name);
        }

        if (foundMiniBoss == null) {
            Log.e(CombatFragment.TAG, "❌ Unable to draw Mini-Boss!");
            f.currentMonster = null;
            return;
        }

        mainActivity.currentMiniBoss = foundMiniBoss;

        f.currentMonster = new GameDataModels.MonsterData();
        f.currentMonster.id = foundMiniBoss.id;
        f.currentMonster.name = foundMiniBoss.name;
        f.currentMonster.imageName = foundMiniBoss.imageName;
        f.currentMonster.hp = foundMiniBoss.hp;
        f.currentMonster.baseDamage = foundMiniBoss.baseDamage;
        f.currentMonster.rewardType = foundMiniBoss.rewardType;
        f.currentMonster.lootGold = foundMiniBoss.lootGold;
        f.currentMonster.exp = foundMiniBoss.exp;
        f.currentMonster.weakness = foundMiniBoss.weakness;
        f.currentMonster.eff1 = foundMiniBoss.eff1;

        f.isMiniBossFight = true;
        f.isBossFight = true;

        Log.d(CombatFragment.TAG, "⚔️ MINI-BOSS summoned: " + foundMiniBoss.name
                + " (isBossFight=true, isMiniBossFight=true)"
                + " | HP: " + f.currentMonster.hp
                + " | DMG: " + f.currentMonster.baseDamage
                + " | Weakness: " + f.currentMonster.weakness);
    }

    // ====================================================================
    // PHẦN 2: HIỂN THỊ THÔNG TIN
    // ====================================================================

    void displayPlayerInfo(MainActivity mainActivity) {
        f.tvPlayerName.setText(f.player.getName());

        String playerImageName = null;
        if (mainActivity.masterData != null && mainActivity.masterData.characters != null) {
            for (GameDataModels.CharacterData c : mainActivity.masterData.characters) {
                if (c.id.equals(f.player.getCharacterId())) {
                    playerImageName = c.imageName;
                    break;
                }
            }
        }
        if (playerImageName != null) f.setCombatImage(f.imgPlayer, playerImageName);

        f.updatePlayerUI();
    }

    void displayMonsterInfo() {
        if (f.isBossFight) {
            f.tvMonsterName.setText("👑 " + f.currentMonster.name);
        } else {
            f.tvMonsterName.setText(f.currentMonster.name);
        }

        if (f.currentMonster.imageName != null) f.setCombatImage(f.imgMonster, f.currentMonster.imageName);

        setWeaknessIcon(f.currentMonster);

        ObjectAnimator breatheMonster = ObjectAnimator.ofFloat(f.imgMonster, "scaleY", 1.0f, 1.03f, 1.0f);
        breatheMonster.setDuration(1500);
        breatheMonster.setRepeatCount(ObjectAnimator.INFINITE);
        breatheMonster.setInterpolator(new AccelerateDecelerateInterpolator());
        breatheMonster.start();
    }

    void setWeaknessIcon(GameDataModels.MonsterData monster) {
        if (monster == null || f.ivWeakness == null) return;

        String weakness = monster.weakness;
        if (weakness == null || weakness.isEmpty()) {
            f.ivWeakness.setVisibility(View.GONE);
            return;
        }

        int iconRes;
        switch (weakness.toLowerCase()) {
            case "ice":
                iconRes = R.drawable.icon_weakness_ice;
                break;
            case "fire":
                iconRes = R.drawable.icon_weakness_fire;
                break;
            case "undead":
                iconRes = R.drawable.icon_weakness_undead;
                break;
            default:
                f.ivWeakness.setVisibility(View.GONE);
                return;
        }
        f.ivWeakness.setImageResource(iconRes);
        f.ivWeakness.setVisibility(View.VISIBLE);
    }

    // ====================================================================
    // PHẦN 3: KHỞI TẠO TRẬN ĐÁNH
    // ====================================================================

    void initBossCombatStats() {
        int dungeonLevel = f.player.dungeonLevel;

        f.playCombatBGM(MainActivity.BGM_COMBAT_BOSS);

        if (f.isMiniBossFight) {
            Log.d(CombatFragment.TAG, "⚔️ Initializing MINI-BOSS combat (isBossFight=true, isMiniBossFight=true)");
        } else {
            Log.d(CombatFragment.TAG, "🔥 Initializing FINAL BOSS combat (isBossFight=true, isMiniBossFight=false)");
        }

        f.monsterMaxHp = f.currentMonster.hp + (dungeonLevel * 4);
        f.monsterCurrentHp = f.monsterMaxHp;

        if (f.player.hasItem("loot_33")) {
            f.monsterMaxHp -= 5;
            f.monsterCurrentHp = f.monsterMaxHp;
            f.currentMonster.baseDamage = Math.max(0, f.currentMonster.baseDamage - 1);
            f.appendLog("📖 Mizlak's Journal weakens the Boss! -5 HP, -1 DMG.");
        }

        if (f.player.hasItem("loot_47")) {
            f.currentMonster.baseDamage = Math.max(0, f.currentMonster.baseDamage - 1);
            f.appendLog("💍 Zogar's Signer weakens the enemy! -1 base DMG.");
        }

        f.appendLog("🔥 BOSS FIGHT! " + f.currentMonster.name
                + " | HP: " + f.monsterCurrentHp + " | DMG: " + f.currentMonster.baseDamage);

        if (f.player.getBlessing() > 0 && !f.isMiniBossFight) {
            int blessingCount = f.player.getBlessing();
            int totalHp = 0;
            int totalMaxHp = 0;
            int totalEnergy = 0;

            java.util.Random random = new java.util.Random();
            for (int i = 0; i < blessingCount; i++) {
                int roll = random.nextInt(2);
                switch (roll) {
                    case 0:
                        totalEnergy += 2;
                        break;
                    case 1:
                        totalMaxHp += 2;
                        totalHp += 2;
                        break;
                }
            }

            if (totalMaxHp > 0) f.player.modifyMaxHp(totalMaxHp);
            if (totalHp > 0) f.player.modifyHp(totalHp);
            if (totalEnergy > 0) f.player.modifyEnergy(totalEnergy);

            f.player.modifyBlessing(-blessingCount);

            StringBuilder blessingMsg = new StringBuilder("✨ Blessing (x" + blessingCount + "):");
            if (totalMaxHp > 0) blessingMsg.append(" +").append(totalMaxHp).append(" Max HP,");
            if (totalHp > 0) blessingMsg.append(" +").append(totalHp).append(" HP,");
            if (totalEnergy > 0) blessingMsg.append(" +").append(totalEnergy).append(" Energy,");
            String finalMsg = blessingMsg.toString();
            if (finalMsg.endsWith(",")) finalMsg = finalMsg.substring(0, finalMsg.length() - 1);

            f.appendLog(finalMsg);
            f.updatePlayerUI();
        }

        f.updateMonsterUI();

        if (f.player != null && f.player.hasSkill("skill_10") && hasTwoDifferentWeaponsEquipped()) {
            f.player.modifyEnergy(2);
            f.appendLog("⚔️ Dual Wield (skill_10): +2 Energy at combat start for dual-wielding different weapons!");
            f.updatePlayerUI();
        }

        if (f.isMiniBossFight && "miniboss_02".equals(f.currentMonster.id) && f.player != null) {
            int skillCount = 0;
            if (f.player.getInventory() != null) {
                for (GameDataModels.Card c : f.player.getInventory()) {
                    if (c instanceof GameDataModels.SkillData) skillCount++;
                }
            }
            int poisonGain = Math.min(skillCount, 5);
            if (poisonGain > 0) {
                f.player.modifyPoison(poisonGain);
                f.appendLog("🦂 Fire Scorpion's venom! You gain " + poisonGain + " Poison (from " + skillCount + " skills).");
                if (f.isAdded() && f.getContext() != null)
                    Toast.makeText(f.getContext(), "🦂 Fire Scorpion: +" + poisonGain + " Poison!", Toast.LENGTH_SHORT).show();
                f.updatePlayerUI();
            }
        }

        if (f.isMiniBossFight && "miniboss_05".equals(f.currentMonster.id) && f.player != null) {
            int moralityBonus = Math.max(0, f.player.getMorality());
            if (moralityBonus > 0) {
                f.currentMonster.baseDamage += moralityBonus;
                f.appendLog("🦖 Dreadtrodon feeds on your virtue! +" + moralityBonus + " DMG (Morality: " + f.player.getMorality() + ").");
                if (f.isAdded() && f.getContext() != null)
                    Toast.makeText(f.getContext(), "🦖 Dreadtrodon: +" + moralityBonus + " DMG from your Morality!", Toast.LENGTH_SHORT).show();
            }
        }

        f.showTurnAnnouncement("⚔ BOSS FIGHT ⚔");
        f.scheduleNextTurn(CombatFragment.TURN_ANNOUNCE_DELAY, "YOUR TURN", f::startPlayerTurn);
    }

    void initCombatStats() {
        f.playCombatBGM(MainActivity.BGM_COMBAT_NORMAL);

        f.monsterMaxHp = f.currentMonster.hp;

        boolean isPlayerTurnFirst = false;
        int initialBonusDamage = 0;
        int dungeonLevel = f.player.dungeonLevel;

        switch (f.currentMonster.id) {
            case "mon_12":
                isPlayerTurnFirst = true;
                f.appendLog("🧟 Zombie is sluggish! You always strike first.");
                break;
            case "mon_33":
                int bonusFromBlessing = f.player.getBlessing();
                if (bonusFromBlessing > 0) {
                    initialBonusDamage += bonusFromBlessing;
                    f.appendLog("⛪ Tainted Priest corrupts your Blessings into fury! Bonus DMG: +" + bonusFromBlessing);
                }
                break;
            default:
                break;
        }

        if ("ambush".equalsIgnoreCase(f.doorType)) {
            if (f.isRevealed) {
                f.monsterMaxHp += dungeonLevel;
                isPlayerTurnFirst = true;
                f.appendLog("🛡️ AMBUSH! You spotted them first. Monster HP bonus: +" + dungeonLevel);
            } else {
                f.monsterMaxHp += dungeonLevel + 5;
                if (!"mon_12".equals(f.currentMonster.id)) {
                    isPlayerTurnFirst = false;
                }
                initialBonusDamage += dungeonLevel;
                f.appendLog("💀 SUDDEN AMBUSH! Monster HP bonus: +" + (dungeonLevel + 4)
                        + ", Bonus DMG: +" + dungeonLevel);
            }
        } else {
            if (f.isRevealed) {
                f.monsterMaxHp += dungeonLevel;
                if (!"mon_12".equals(f.currentMonster.id)) {
                    isPlayerTurnFirst = false;
                }
                f.appendLog("⚔️ SKIRMISH! Monster HP bonus: +" + (dungeonLevel));
            } else {
                f.monsterMaxHp += dungeonLevel + 4;
                if (!"mon_12".equals(f.currentMonster.id)) {
                    isPlayerTurnFirst = false;
                }
                f.appendLog("⚔️ SUDDEN SKIRMISH! Monster HP bonus: +" + (dungeonLevel + 4));
            }
        }

        if (!isPlayerTurnFirst && "mon_10".equals(f.currentMonster.id)) {
            f.ignorePlayerDefense = true;
            f.appendLog("🏹 Undead Archer: Initial Strike pierces all defenses!");
        }

        f.monsterCurrentHp = f.monsterMaxHp;

        if ("mon_30".equals(f.currentMonster.id)) {
            boolean hasLight = false;
            for (GameDataModels.Card item : f.player.getInventory()) {
                if (item.name != null && ("Torch".equals(item.name) || "Lamp".equals(item.name))) {
                    hasLight = true;
                    break;
                }
            }
            if (hasLight) {
                f.monsterMaxHp = 1;
                f.monsterCurrentHp = 1;
                f.appendLog("🔦 The light from your Torch/Lamp blinds the Morlock! Its HP drops to 1.");
            }
        }

        if (f.player.hasItem("loot_47")) {
            f.currentMonster.baseDamage = Math.max(0, f.currentMonster.baseDamage - 1);
            f.appendLog("💍 Zogar's Signer weakens the enemy! -1 base DMG.");
        }

        f.appendLog("🐉 " + f.currentMonster.name + " | HP: " + f.monsterCurrentHp
                + " | DMG: " + f.currentMonster.baseDamage);

        f.updateMonsterUI();

        int preCombatDmg = 0;
        String preCombatMsg = null;
        if (f.player.hasEquipped("loot_03")) {
            preCombatDmg = 4;
            preCombatMsg = "🏹 Elven Bow deals 4 damage before combat!";
        } else if (f.player.hasEquipped("loot_19")) {
            preCombatDmg = 4;
            preCombatMsg = "🏹 Short Bow deals 4 damage before combat!";
        } else if (f.player.hasEquipped("loot_53")) {
            preCombatDmg = f.random.nextInt(6) + 1;
            preCombatMsg = "🗡️ Grasgol's Sting strikes for " + preCombatDmg + " damage before combat!";
        }

        final int finalBonusDamage = initialBonusDamage;
        final int finalPreCombatDmg = preCombatDmg;
        final String finalPreCombatMsg = preCombatMsg;

        if ("skirmish".equalsIgnoreCase(f.doorType)
                && !isPlayerTurnFirst
                && f.player.hasItem("loot_57")
                && !f.player.usedItemsThisLevel.contains("loot_57")) {

            final boolean origPlayerFirst = isPlayerTurnFirst;
            GameDialogHelper.showConfirmDialog(f.requireContext(), "Boots of Haste",
                    "Use Boots of Haste to attack first in this Skirmish?\n(Once per dungeon level)",
                    "Yes", "No",
                    () -> {
                        f.player.usedItemsThisLevel.add("loot_57");
                        f.appendLog("👢 Boots of Haste! You dash ahead to strike first!");
                        buildAndRunCombatFlow(true, finalBonusDamage, finalPreCombatDmg, finalPreCombatMsg);
                    },
                    () -> buildAndRunCombatFlow(origPlayerFirst, finalBonusDamage, finalPreCombatDmg, finalPreCombatMsg)
            );
        } else {
            final boolean finalIsPlayerTurnFirst = isPlayerTurnFirst;
            buildAndRunCombatFlow(finalIsPlayerTurnFirst, finalBonusDamage, finalPreCombatDmg, finalPreCombatMsg);
        }
    }

    void buildAndRunCombatFlow(boolean isPlayerFirst, int bonusDamage, int preCombatDmg, String preCombatMsg) {
        Runnable startCombatFlow = () -> {
            if (isPlayerFirst) {
                f.scheduleNextTurn(0, "YOUR TURN", f::startPlayerTurn);
            } else {
                f.hideActionButtons();
                if (!f.hasPlayerAttacked && !f.hasEnemyAttacked) {
                    f.showTurnAnnouncement("INITIAL STRIKE!");
                    int actualBonus = bonusDamage;
                    final int assassinBonus = actualBonus;
                    Runnable proceedWithInitialStrike = () ->
                            f.scheduleNextTurn(CombatFragment.TURN_ANNOUNCE_DELAY, "ENEMY TURN", () -> f.monsterTurn(assassinBonus));
                    Runnable afterShadowCheck = () -> {
                        if (f.player.hasSkill("skill_01")
                                && f.player.equipment != null
                                && f.player.equipment.primaryHand != null) {
                            f.playerTurnHelper.showParryDialog(assassinBonus, proceedWithInitialStrike);
                        } else {
                            proceedWithInitialStrike.run();
                        }
                    };
                    if (f.player.hasSkill("skill_05") && hasOneHandEquipped() && !f.player.hasEquipped("loot_07")) {
                        f.playerTurnHelper.performShadowStrike(afterShadowCheck);
                    } else {
                        if (f.player.hasSkill("skill_05") && hasOneHandEquipped() && f.player.hasEquipped("loot_07")) {
                            f.appendLog("⚔️ Scale Armor restricts stealth abilities! Cannot use Shadow.");
                        }
                        afterShadowCheck.run();
                    }
                } else {
                    f.scheduleNextTurn(CombatFragment.TURN_ANNOUNCE_DELAY, "ENEMY TURN", () -> f.monsterTurn(bonusDamage));
                }
            }
        };

        if (f.player != null && f.player.hasSkill("skill_10") && hasTwoDifferentWeaponsEquipped()) {
            f.player.modifyEnergy(2);
            f.appendLog("⚔️ Dual Wield (skill_10): +2 Energy at combat start for dual-wielding different weapons!");
            f.updatePlayerUI();
        }

        if (preCombatDmg > 0 && preCombatMsg != null) {
            f.handler.postDelayed(() -> {
                if (f.isCombatEnded || !f.isAdded()) return;
                f.attackAnimation(f.imgPlayer, f.imgMonster, true, () -> {
                    if (f.isCombatEnded || !f.isAdded()) return;
                    f.playSound("sfx_player_attack");
                    f.monsterCurrentHp -= preCombatDmg;
                    if (f.monsterCurrentHp < 0) f.monsterCurrentHp = 0;
                    f.playTakeDamageAnim(f.imgMonster);
                    f.showFloatingDamage(f.imgMonster, preCombatDmg);
                    f.appendLog(preCombatMsg);
                    f.appendLog("🐉 " + f.currentMonster.name + " HP: " + f.monsterCurrentHp + "/" + f.monsterMaxHp);
                    f.updateMonsterUI();
                    if (f.monsterCurrentHp <= 0) {
                        f.appendLog("🏹 Pre-combat shot killed " + f.currentMonster.name + "!");
                        f.handler.postDelayed(f::handleVictory, 600);
                    } else {
                        f.handler.postDelayed(startCombatFlow::run, 600);
                    }
                });
            }, 500);
        } else {
            startCombatFlow.run();
        }
    }

    boolean hasOneHandEquipped() {
        if (f.player == null || f.player.equipment == null) return false;
        if (f.player.equipment.primaryHand == null) return false;
        if (f.player.equipment.offHand != null && f.player.equipment.offHand == f.player.equipment.primaryHand) return false;
        return true;
    }

    boolean hasTwoDifferentWeaponsEquipped() {
        if (f.player == null || f.player.equipment == null) return false;
        if (f.player.equipment.primaryHand == null || f.player.equipment.offHand == null) return false;
        if (f.player.equipment.primaryHand == f.player.equipment.offHand) return false;
        String pName = f.player.equipment.primaryHand.name != null ? f.player.equipment.primaryHand.name : "";
        String oName = f.player.equipment.offHand.name != null ? f.player.equipment.offHand.name : "";
        return !pName.equals(oName);
    }
}

