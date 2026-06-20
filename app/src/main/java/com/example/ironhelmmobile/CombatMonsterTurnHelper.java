package com.example.ironhelmmobile;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

/**
 * CombatMonsterTurnHelper — Handles the monster's turn (exploding dice, damage, reactions),
 * as well as Victory and Game Over resolution.
 */
class CombatMonsterTurnHelper {

    final CombatFragment f;

    CombatMonsterTurnHelper(CombatFragment fragment) {
        this.f = fragment;
    }

    // ====================================================================
    // PHẦN 5: LOGIC LƯỢT QUÁI VẬT (Monster Turn)
    // ====================================================================

    void monsterTurn(int bonusDamage) {
        if (f.isCombatEnded) return;

        f.hideActionButtons();

        f.appendLog("👹 " + f.currentMonster.name + "'s turn!"
                + (bonusDamage > 0 ? " Bonus DMG: +" + bonusDamage : ""));

        final int[] finalResult = new int[1];

        f.handler.postDelayed(() -> {
            if (f.isCombatEnded || !f.isAdded()) return;

            f.appendLog("🎲 " + f.currentMonster.name + " is attacking...");

            int initialDice = f.currentMonster.baseDamage + 3;

            performExplodingDiceRoll3D(initialDice, 0, () -> {
                if (f.isCombatEnded || !f.isAdded()) return;

                int diceDamage = finalResult[0];

                if (diceDamage == 0 && "mon_27".equals(f.currentMonster.id)) {
                    diceDamage = 3;
                    f.appendLog("❄️ Freezing blast! Ice Cube missed but still deals 3 frost Damage!");
                }

                if (diceDamage == 0) {
                    f.appendLog("✅ " + f.currentMonster.name + " MISSED!");
                    f.hideDiceResultDisplay();
                    f.handler.postDelayed(() -> {
                        if (!f.isCombatEnded && f.isAdded()) {
                            f.showTurnAnnouncement("YOUR TURN");
                            f.handler.postDelayed(() -> {
                                if (!f.isCombatEnded && f.isAdded()) f.startPlayerTurn();
                            }, CombatFragment.TURN_ANNOUNCE_DELAY);
                        }
                    }, 800);
                } else {
                    int dmgBase = diceDamage + bonusDamage;

                    if (!f.hasEnemyAttacked && !f.hasPlayerAttacked
                            && "mon_13".equals(f.currentMonster.id)
                            && "ambush".equalsIgnoreCase(f.doorType)
                            && !f.isRevealed) {
                        int doubled = dmgBase * 2;
                        f.appendLog("🗡️ Assassin's Initial Strike DOUBLED! Damage: " + dmgBase + " → " + doubled);
                        dmgBase = doubled;
                    }
                    if (!f.hasEnemyAttacked && !f.hasPlayerAttacked) {
                        f.appendLog("💥 Initial Damage!");
                    } else {
                        f.appendLog("💥 Counter Strike!");
                    }

                    int envEnemyDmgBonus = 0;
                    MainActivity envActivity = (MainActivity) f.getActivity();
                    if (envActivity != null && envActivity.currentEnvironment != null) {
                        String envId = envActivity.currentEnvironment.id;
                        String weakness = f.currentMonster.weakness != null ? f.currentMonster.weakness.toLowerCase() : "";
                        if ("environment_08".equals(envId)) {
                            envEnemyDmgBonus = 1;
                        } else if ("environment_03".equals(envId) && "undead".equals(weakness)) {
                            envEnemyDmgBonus = 2;
                        } else if ("environment_04".equals(envId) && "fire".equals(weakness)) {
                            envEnemyDmgBonus = 2;
                        } else if ("environment_06".equals(envId) && "ice".equals(weakness)) {
                            envEnemyDmgBonus = 2;
                        }
                        if (envEnemyDmgBonus > 0) {
                            f.appendLog("🌍 Environment bonus DMG: +" + envEnemyDmgBonus);
                        }
                    }

                    int dmg = dmgBase + envEnemyDmgBonus;
                    f.hasEnemyAttacked = true;
                    boolean isCounterStrike = f.hasPlayerAttacked;

                    if (!isCounterStrike) {
                        if ("ambush".equalsIgnoreCase(f.doorType) && f.player.hasSkill("skill_19")) {
                            int reduction = Math.min(5, dmg);
                            dmg -= reduction;
                            f.appendLog("🔮 Sixth Sense: Reduced " + reduction + " Initial Damage (Ambush)!");
                        }
                        if (f.player.hasSkill("skill_12") && f.player.equipment != null
                                && f.player.equipment.offHand != null
                                && f.player.equipment.offHand.name != null) {
                            String offHandName = f.player.equipment.offHand.name;
                            if ("Shield".equals(offHandName) || "Buckler".equals(offHandName)) {
                                dmg = Math.max(0, dmg - 2);
                                f.appendLog("🛡️ Shield Block: Reduced 1 Initial Damage!");
                            }
                        }
                    }

                    if (!f.ignorePlayerDefense) {
                        int itemDefense = 0;
                        boolean isLurker = "boss_02".equals(f.currentMonster.id);
                        String monWeakness = f.currentMonster.weakness != null ? f.currentMonster.weakness.toLowerCase() : "";

                        if (f.player.hasEquipped("loot_07")) { itemDefense += 2; f.appendLog("🛡️ Scale Armor absorbs 2 damage!"); }
                        if (!isCounterStrike && f.player.hasEquipped("loot_18")) { itemDefense += 2; f.appendLog("🛡️ Leather Armor absorbs 2 initial damage!"); }
                        if (!isLurker && f.player.hasEquipped("loot_08")) { itemDefense += 1; f.appendLog("🛡️ Shield blocks 1 damage!"); }
                        if (f.player.hasEquipped("loot_09")) { itemDefense += 1; f.appendLog("🪖 Iron Helm reduces 1 damage!"); }
                        if (!isCounterStrike && f.player.hasEquipped("loot_31")) { itemDefense += 1; f.appendLog("🪖 Madman's Helm reduces 1 damage!"); }

                        if (f.player.hasEquipped("loot_37")) {
                            int olumReduction = 1;
                            if ("ice".equals(monWeakness)) { olumReduction = 2; f.appendLog("🛡️ Olum's Shelter glows against the icy foe: -2 damage!"); }
                            else { f.appendLog("🛡️ Olum's Shelter reduces 1 damage!"); }
                            itemDefense += olumReduction;
                        }

                        if (!isLurker && f.player.hasEquipped("loot_22")) {
                            itemDefense += 1;
                            f.appendLog("🛡️ Buckler deflects 1 damage!");
                            if (dmg >= 4) {
                                if (f.player.hasSkill("skill_12")) {
                                    f.appendLog("🛡️ Shield Block (skill_12) prevented your Buckler from shattering!");
                                } else {
                                    f.player.equipment.offHand = null;
                                    f.appendLog("🛡️ Your Buckler shattered!");
                                }
                            }
                        }

                        if (isCounterStrike && f.player.hasEquipped("loot_85")) {
                            itemDefense += 1;
                            f.appendLog("🪖 Studded Coif absorbs 1 initial damage!");
                            if (dmg >= 4) {
                                if (f.player.hasSkill("skill_12")) {
                                    f.appendLog("🛡️ Shield Block (skill_12) prevented your Studded Coif from breaking!");
                                } else {
                                    f.player.equipment.head = null;
                                    f.appendLog("🛡️ Your Studded Coif breaks!");
                                }
                            }
                        }

                        if (!isCounterStrike && !isLurker && f.player.hasEquipped("loot_42")) { itemDefense += 1; f.appendLog("🛡️ Talhoffer Buckler deflects 1 initial damage!"); }
                        if (!isCounterStrike && f.player.hasSkill("skill_06")) { itemDefense += 1; f.appendLog("🛡️ Dodge 1 initial damage!"); }

                        if (f.player.hasEquipped("loot_88")&& f.player.getMorality() > 0) {
                            int divinePlateReduction = (int) Math.ceil(f.player.getMorality() / 2.0);
                            if (divinePlateReduction > 0) {
                                itemDefense += divinePlateReduction;
                                f.appendLog("✨ Divine Plate shines with holy power! -" + divinePlateReduction + " DMG (Morality: " + f.player.getMorality() + ")");
                            }
                        }

                        if (itemDefense > 0) {
                            dmg -= itemDefense;
                            if (dmg < 0) dmg = 0;
                            f.appendLog("🛡️ Total equipment defense: -" + itemDefense + " → Final DMG: " + dmg);
                        }
                    }

                    if ("mon_19".equals(f.currentMonster.id)) {
                        dmg = 0;
                        f.player.modifyPoison(1);
                        f.player.modifyEnergy(-1);
                        f.appendLog("🐝 Emberwasp stings you with Poison and drains 1 Energy!");
                    }
                    if ("mon_31".equals(f.currentMonster.id) && dmg > 0) {
                        dmg = 0;
                        f.player.modifyMaxHp(-1);
                        f.appendLog("👻 The Possessed drains your life force! -1 Max HP.");
                        f.updatePlayerUI();
                    }

                    final int totalDmg = dmg;

                    if (totalDmg > 0) {
                        switch (f.currentMonster.id) {
                            case "mon_01": f.player.modifyGold(-1); f.appendLog("🍄 Goblin steal 1 gold from you!"); break;
                            case "mon_09": f.player.modifyPoison(1); f.appendLog("🍄 You were afflicted with 1 Poison from the attack!"); break;
                            case "mon_15": if (totalDmg >= 3) { f.player.modifyPoison(1); f.appendLog("❄️ Critical hit inflicts 1 Poison!"); } break;
                            case "mon_20": if (isCounterStrike) { f.player.modifyPoison(2); f.appendLog("🦇 Fire Bat's vicious Counter Strike! You take 2 Poison!"); } break;
                            case "mon_28": f.player.modifyEnergy(-1); f.appendLog("⚡ The blow knocks 1 Energy out of you!"); break;
                            case "mon_32":
                                f.player.modifyMaxHp(-1);
                                f.appendLog("🗡️ Sentinel's strike drains your vitality! -1 Max HP.");
                                if (f.isAdded() && f.getContext() != null)
                                    Toast.makeText(f.getContext(), "🗡️ Sentinel: -1 Max HP!", Toast.LENGTH_SHORT).show();
                                break;
                            case "mon_41":
                                if (f.player != null) {
                                    if (f.player.getRation() > 0) {
                                        f.player.modifyRation(-1);
                                        f.appendLog("🥖 The Mummy infect insect to your Ration!");
                                        if (f.isAdded() && f.getContext() != null)
                                            Toast.makeText(f.getContext(), "🥖 Mummy: -1 Ration!", Toast.LENGTH_SHORT).show();
                                    } else {
                                        f.player.modifyHp(-1);
                                        f.appendLog("💥 You have no Rations — lose 1 HP instead!");
                                        if (f.isAdded() && f.getContext() != null)
                                            Toast.makeText(f.getContext(), "🥖 Mummy: No Rations — -1 HP!", Toast.LENGTH_SHORT).show();
                                    }
                                }
                                break;
                            case "mon_25":
                                f.spiderWebDebuff = true;
                                f.appendLog("🕸️ You are entangled in spider silk! Next attack costs 1 extra Energy.");
                                if (f.isAdded() && f.getContext() != null)
                                    Toast.makeText(f.getContext(), "🕸️ Spider: +1 Energy cost next attack!", Toast.LENGTH_SHORT).show();
                                break;
                            case "miniboss_03":
                                if (f.player != null) {
                                    if (f.player.getXp() > 0) {
                                        f.player.addXp(-1);
                                        f.appendLog("❄️ Tundress drains 1 XP from you! XP: " + f.player.getXp());
                                        if (f.isAdded() && f.getContext() != null) Toast.makeText(f.getContext(), "❄️ Tundress: -1 XP!", Toast.LENGTH_SHORT).show();
                                    } else {
                                        f.player.modifyHp(-1);
                                        f.appendLog("❄️ Tundress chills your soul! No XP — lose 1 HP instead!");
                                        if (f.isAdded() && f.getContext() != null) Toast.makeText(f.getContext(), "❄️ Tundress: No XP — -1 HP!", Toast.LENGTH_SHORT).show();
                                    }
                                }
                                break;
                            case "miniboss_04":
                                if (f.player != null) {
                                    f.player.modifyCurse(1);
                                    f.appendLog("💀 Death Knight curses you! +1 Curse.");
                                    if (f.isAdded() && f.getContext() != null) Toast.makeText(f.getContext(), "💀 Death Knight: +1 Curse!", Toast.LENGTH_SHORT).show();
                                }
                                break;
                            case "boss_01":
                                f.player.modifyEnergy(-2);
                                f.appendLog("💀 The Lich steals 2 Energy from you!");
                                if (f.isAdded() && f.getContext() != null) Toast.makeText(f.getContext(), "💀 Lich: -2 Energy!", Toast.LENGTH_SHORT).show();
                                break;
                            case "boss_03":
                                f.player.modifyPoison(2);
                                f.appendLog("🐍 The Naga strikes! You gain 2 Poison tokens.");
                                if (f.isAdded() && f.getContext() != null) Toast.makeText(f.getContext(), "🐍 Naga: +2 Poison!", Toast.LENGTH_SHORT).show();
                                break;
                            case "boss_05":
                                if (totalDmg >= 5) {
                                    if (f.player.equipment != null && f.player.equipment.primaryHand != null) {
                                        GameDataModels.Card destroyedWeapon = f.player.equipment.primaryHand;
                                        f.player.equipment.primaryHand = null;
                                        if (f.player.equipment.offHand == destroyedWeapon) f.player.equipment.offHand = null;
                                        MainActivity maB05 = (MainActivity) f.getActivity();
                                        if (maB05 != null) maB05.moveItemToDiscard(destroyedWeapon);
                                        f.appendLog("👁️ The Cyclops breaks your primary weapon (" + destroyedWeapon.name + ")!");
                                        if (f.isAdded() && f.getContext() != null) Toast.makeText(f.getContext(), "👁️ Cyclops breaks your " + destroyedWeapon.name + "!", Toast.LENGTH_SHORT).show();
                                    } else {
                                        f.appendLog("👁️ The Cyclops swings with immense force! (No weapon to break)");
                                    }
                                }
                                break;
                            case "boss_06":
                                if (totalDmg >= 4) {
                                    if (f.player.equipment != null && f.player.equipment.body != null) {
                                        GameDataModels.Card destroyedArmor = f.player.equipment.body;
                                        f.player.equipment.body = null;
                                        MainActivity maB06 = (MainActivity) f.getActivity();
                                        if (maB06 != null) maB06.moveItemToDiscard(destroyedArmor);
                                        f.appendLog("🔥 Fire Elemental deals 8+ damage and burns your armor to ashes (" + destroyedArmor.name + ")!");
                                        if (f.isAdded() && f.getContext() != null) Toast.makeText(f.getContext(), "🔥 Fire Elemental burns your " + destroyedArmor.name + "!", Toast.LENGTH_SHORT).show();
                                    } else {
                                        f.appendLog("🔥 Fire Elemental's flames engulf you! (No armor to burn)");
                                    }
                                }
                                break;
                            case "mon_40":
                                f.player.modifyEnergy(-1);
                                f.appendLog("🟫 Grey Ooze corrodes your energy! -1 Energy");
                                if (f.isAdded() && f.getContext() != null) Toast.makeText(f.getContext(), "🟫 Grey Ooze: -1 Energy!", Toast.LENGTH_SHORT).show();
                                break;
                            default:
                                break;
                        }
                    }

                    Runnable executeMonsterAttack = () -> proceedMonsterAttack(totalDmg);
                    checkReaction_ShieldOfDraining(totalDmg, () ->
                            checkReaction_Shuriken(() ->
                                    checkReaction_Garlic(totalDmg, executeMonsterAttack)
                            )
                    );
                }
            }, finalResult);
        }, 500);
    }

    void performExplodingDiceRoll3D(int diceToRoll, int accumulatedDamage, Runnable onComplete, int[] finalResult) {
        final Runnable onCompleteRef = onComplete;
        final int[] finalResultRef = finalResult;

        if (diceToRoll <= 0) {
            if (finalResultRef != null && finalResultRef.length > 0) finalResultRef[0] = accumulatedDamage;
            f.setInteractionBlocked(false);
            f.showMonsterDiceResultDisplay(accumulatedDamage);
            if (onCompleteRef != null) onCompleteRef.run();
            return;
        }

        f.setInteractionBlocked(true);

        MainActivity ma = (MainActivity) f.getActivity();
        f.playSound("sfx_dice_roll");

        if (ma != null) {
            ma.triggerGlobalDiceRoll(diceToRoll, results -> {
                if (f.isCombatEnded || !f.isAdded()) return;
                try { ma.hideGlobalDice(); } catch (Exception ignored) {}

                int waveDamage = 0;
                int nextWaveDice = 0;
                StringBuilder facesLog = new StringBuilder();
                facesLog.append("🎲 Exploding Dice Wave: ");
                boolean isGalnok = f.currentMonster != null && "boss_07".equals(f.currentMonster.id);
                for (int i = 0; i < results.length; i++) {
                    int face = results[i];
                    facesLog.append("[").append(face).append("]");
                    if (face == 5) waveDamage += 1;
                    if (face == 6) {
                        waveDamage += 1;
                        if (isGalnok) { nextWaveDice += 2; } else { nextWaveDice += 1; }
                    }
                }
                if (isGalnok && nextWaveDice > 0) {
                    f.appendLog("⚒️ Galnok lands a critical hit! He rolls 2 extra dice for each 6!");
                }
                facesLog.append(" -> +").append(waveDamage).append(" dmg, nextWave:").append(nextWaveDice);
                f.appendLog(facesLog.toString());

                int newAccum = accumulatedDamage + waveDamage;
                f.showMonsterDiceResultDisplay(newAccum);
                if (nextWaveDice > 0) {
                    final int next = nextWaveDice;
                    final int accum = newAccum;
                    f.handler.postDelayed(() -> performExplodingDiceRoll3D(next, accum, onCompleteRef, finalResultRef), 500);
                } else {
                    performExplodingDiceRoll3D(0, newAccum, onCompleteRef, finalResultRef);
                }
            }, true);
        } else {
            int waveDamage = 0;
            int nextWaveDice = 0;
            StringBuilder facesLog = new StringBuilder();
            facesLog.append("🎲 Exploding Dice Wave (local): ");
            for (int i = 0; i < diceToRoll; i++) {
                int face = f.random.nextInt(6) + 1;
                facesLog.append("[").append(face).append("]");
                if (face == 5) waveDamage += 1;
                if (face == 6) { waveDamage += 1; nextWaveDice += 1; }
            }
            facesLog.append(" -> +").append(waveDamage).append(" dmg, nextWave:").append(nextWaveDice);
            f.appendLog(facesLog.toString());

            int newAccum = accumulatedDamage + waveDamage;
            f.showMonsterDiceResultDisplay(newAccum);
            if (nextWaveDice > 0) {
                final int next = nextWaveDice;
                final int accum = newAccum;
                f.handler.postDelayed(() -> performExplodingDiceRoll3D(next, accum, onCompleteRef, finalResultRef), 500);
            } else {
                performExplodingDiceRoll3D(0, newAccum, onCompleteRef, finalResultRef);
            }
        }
    }

    void proceedMonsterAttack(int totalDmg) {
        if (f.isCombatEnded || !f.isAdded()) return;
        f.hideDiceResultDisplay();

        f.attackAnimation(f.imgMonster, f.imgPlayer, false, () -> {
            if (f.isCombatEnded || !f.isAdded()) return;

            f.playSound("sfx_monster_attack");

            int finalDmgToApply = totalDmg;
            if ("boss_02".equals(f.currentMonster.id) && f.monsterCurrentHp <= 7) {
                finalDmgToApply = totalDmg * 2;
                f.appendLog("⚔️ LURKER ENRAGED! Damage DOUBLED! (" + totalDmg + " → " + finalDmgToApply + " DMG)");
            }

            f.player.modifyHp(-finalDmgToApply);

            {
                MainActivity maAch = (MainActivity) f.getActivity();
                if (maAch != null) AchievementManager.getInstance().checkMonsterDamage(maAch, finalDmgToApply);
            }

            f.playTakeDamageAnim(f.imgPlayer);
            f.showFloatingDamage(f.imgPlayer, finalDmgToApply);

            f.appendLog("💥 " + f.currentMonster.name + " deals " + finalDmgToApply + " DMG!"
                    + " HP remaining: " + f.player.getCurrentHp() + "/" + f.player.getMaxHp());

            if (finalDmgToApply == 0 && f.player.hasItem("loot_86")) {
                f.player.modifyHp(2);
                f.appendLog("💪 Belt of Ogre Might! Enemy couldn't hurt you — heal 2 HP!");
                f.updatePlayerUI();
            }

            if (finalDmgToApply > 0 && f.player.hasEquipped("loot_94") && f.monsterCurrentHp > 0) {
                f.monsterCurrentHp -= 3;
                if (f.monsterCurrentHp < 0) f.monsterCurrentHp = 0;
                f.appendLog("⭐ Star of Brahma retaliates! 3 DMG to " + f.currentMonster.name
                        + "! Monster HP: " + f.monsterCurrentHp + "/" + f.monsterMaxHp);
                if (f.imgMonster != null) {
                    f.playTakeDamageAnim(f.imgMonster);
                    f.showFloatingDamage(f.imgMonster, 3);
                }
                f.updateMonsterUI();
            }

            if ("boss_08".equals(f.currentMonster.id) && finalDmgToApply > 0) {
                f.monsterCurrentHp += 2;
                if (f.monsterCurrentHp > f.monsterMaxHp) f.monsterCurrentHp = f.monsterMaxHp;
                f.appendLog("🐝 Hive Mother feeds on your pain and heals 2 HP! Monster HP: "
                        + f.monsterCurrentHp + "/" + f.monsterMaxHp);
                f.updateMonsterUI();
            }

            if (!f.hasPlayerAttacked && finalDmgToApply > 0) {
                switch (f.currentMonster.id) {
                    case "mon_03": f.player.modifyBlessing(-1); f.appendLog("💀 Undead Warrior strips 1 Blessing with its Initial Strike!"); break;
                    case "mon_06": f.player.modifyPoison(1); f.appendLog("🐍 Flying Snake injects 1 Poison with its Initial Strike!"); break;
                    case "mon_10": f.ignorePlayerDefense = false; f.appendLog("🏹 Undead Archer's armor-piercing strike ends."); break;
                    default: break;
                }
            }

            if (finalDmgToApply >= 2 && f.player.hasEquipped("loot_05") && f.monsterCurrentHp > 0) {
                f.monsterCurrentHp -= 1;
                if (f.monsterCurrentHp < 0) f.monsterCurrentHp = 0;
                f.appendLog("🗡️ Dagger retaliation! You deal 1 damage back.");
                if (f.imgMonster != null) {
                    f.playTakeDamageAnim(f.imgMonster);
                    f.showFloatingDamage(f.imgMonster, 1);
                }
                f.updateMonsterUI();
            }

            f.updatePlayerUI();

            if (f.player.isGameOver()) {
                handleGameOver();
            } else if (f.monsterCurrentHp <= 0) {
                handleVictory();
            } else {
                f.handler.postDelayed(() -> {
                    if (!f.isCombatEnded && f.isAdded()) {
                        f.showTurnAnnouncement("YOUR TURN");
                        f.handler.postDelayed(() -> {
                            if (!f.isCombatEnded && f.isAdded()) f.startPlayerTurn();
                        }, CombatFragment.TURN_ANNOUNCE_DELAY);
                    }
                }, 800);
            }
        });
    }

    // ====================================================================
    // LOOT REACTION DIALOGS
    // ====================================================================

    void checkReaction_ShieldOfDraining(int totalDmg, Runnable next) {
        if (f.isCombatEnded || !f.isAdded() || f.player == null) { next.run(); return; }

        if (totalDmg > 0 && f.player.hasEquipped("loot_40") && !f.player.usedItemsThisLevel.contains("loot_40")) {
            GameDialogHelper.showConfirmDialog(f.requireContext(), "Shield of Draining",
                    "Use Shield of Draining to block all damage and heal 5 HP?\n(Once per dungeon level)",
                    "Yes", "No",
                    () -> {
                        f.player.usedItemsThisLevel.add("loot_40");
                        f.player.modifyHp(5);
                        f.appendLog("🛡️ Shield of Draining absorbs all damage and heals 5 HP!");
                        f.updatePlayerUI();
                        f.handler.postDelayed(() -> {
                            if (!f.isCombatEnded && f.isAdded()) {
                                f.showTurnAnnouncement("YOUR TURN");
                                f.handler.postDelayed(() -> {
                                    if (!f.isCombatEnded && f.isAdded()) f.startPlayerTurn();
                                }, CombatFragment.TURN_ANNOUNCE_DELAY);
                            }
                        }, 800);
                    },
                    () -> next.run()
            );
        } else {
            next.run();
        }
    }

    void checkReaction_Shuriken(Runnable next) {
        if (f.isCombatEnded || !f.isAdded() || f.player == null) { next.run(); return; }

        if (f.player.hasItem("loot_41")) {
            GameDialogHelper.showConfirmDialog(f.requireContext(), "Shuriken",
                    "Throw Shuriken at the enemy for 1d6 damage before they strike?\n(Item will be consumed)",
                    "Yes", "No",
                    () -> {
                        int shurikenDmg = f.random.nextInt(6) + 1;
                        GameDataModels.Card shurikenCard = null;
                        for (GameDataModels.Card c : f.player.getInventory()) {
                            if (c instanceof GameDataModels.LootData && "loot_41".equals(c.id)) { shurikenCard = c; break; }
                        }
                        if (shurikenCard != null) {
                            f.player.getInventory().remove(shurikenCard);
                            MainActivity maShuriken = (MainActivity) f.getActivity();
                            if (maShuriken != null) maShuriken.moveItemToDiscard(shurikenCard);
                        }
                        f.monsterCurrentHp -= shurikenDmg;
                        if (f.monsterCurrentHp < 0) f.monsterCurrentHp = 0;
                        f.appendLog("⭐ Shuriken thrown! Dealt " + shurikenDmg + " damage. Monster HP: "
                                + f.monsterCurrentHp + "/" + f.monsterMaxHp);
                        f.updateMonsterUI();
                        if (f.monsterCurrentHp <= 0) {
                            handleVictory();
                        } else {
                            next.run();
                        }
                    },
                    () -> next.run()
            );
        } else {
            next.run();
        }
    }

    void checkReaction_Garlic(int totalDmg, Runnable next) {
        if (f.isCombatEnded || !f.isAdded() || f.player == null) { next.run(); return; }

        String monWeakness = f.currentMonster != null && f.currentMonster.weakness != null
                ? f.currentMonster.weakness.toLowerCase() : "";

        if (totalDmg > 0 && f.player.hasItem("loot_69") && "undead".equals(monWeakness)) {
            GameDialogHelper.showConfirmDialog(f.requireContext(), "Garlic",
                    "Use Garlic to block all damage from this Undead attack?\n(Item will be consumed)",
                    "Yes", "No",
                    () -> {
                        GameDataModels.Card garlicCard = null;
                        for (GameDataModels.Card c : f.player.getInventory()) {
                            if (c instanceof GameDataModels.LootData && "loot_69".equals(c.id)) { garlicCard = c; break; }
                        }
                        if (garlicCard != null) {
                            f.player.getInventory().remove(garlicCard);
                            MainActivity maGarlic = (MainActivity) f.getActivity();
                            if (maGarlic != null) maGarlic.moveItemToDiscard(garlicCard);
                        }
                        f.appendLog("🧄 Garlic repels the undead! All damage blocked.");
                        f.handler.postDelayed(() -> {
                            if (!f.isCombatEnded && f.isAdded()) {
                                f.showTurnAnnouncement("YOUR TURN");
                                f.handler.postDelayed(() -> {
                                    if (!f.isCombatEnded && f.isAdded()) f.startPlayerTurn();
                                }, CombatFragment.TURN_ANNOUNCE_DELAY);
                            }
                        }, 800);
                    },
                    () -> next.run()
            );
        } else {
            next.run();
        }
    }

    // ====================================================================
    // PHẦN 7: XỬ LÝ KẾT THÚC TRẬN ĐẤU
    // ====================================================================

    void handleVictory() {
        f.isCombatEnded = true;
        f.stopCombatBGM();

        if (f.deathCrossMonster != null) {
            f.deathCrossMonster.playDeathAnimation();
        }

        MainActivity ma = (MainActivity) f.getActivity();

        if (ma != null) {
            AchievementManager achMgr = AchievementManager.getInstance();
            achMgr.addMonsterKill(ma, 1);
            if (f.isBossFight && f.currentBossData != null) {
                achMgr.addUniqueBossKill(ma, f.currentBossData.id);
            } else if (f.isMiniBossFight && ma.currentMiniBoss != null) {
                achMgr.addUniqueBossKill(ma, ma.currentMiniBoss.id);
            }
            if (f.player != null) {
                achMgr.checkStatAchievements(ma, f.player);
            }
        }

        if (f.isBossFight && !f.isMiniBossFight) {
            f.appendLog("🔥🏆 BOSS " + f.currentMonster.name + " HAS BEEN DEFEATED!");
            if (ma != null && f.currentBossData != null) {
                ma.bossDiscardDeck.add(f.currentBossData);
                Log.d(CombatFragment.TAG, "✓ Discarded Boss '" + f.currentBossData.name + "' to Boss Discard");
            }
            f.updatePlayerUI();
            f.showTurnAnnouncement("🏆 VICTORY!");
            f.handler.postDelayed(() -> {
                if (f.isAdded()) {
                    GameOverFragment winScreen = GameOverFragment.newInstance(true);
                    f.requireActivity().getSupportFragmentManager()
                            .beginTransaction()
                            .replace(R.id.fragment_container, winScreen)
                            .commit();
                }
            }, CombatFragment.TURN_ANNOUNCE_DELAY);
            return;
        }

        if (f.isMiniBossFight) {
            f.appendLog("⚔️🏆 MINI-BOSS " + f.currentMonster.name + " HAS BEEN DEFEATED!");
            if (ma != null && ma.currentMiniBoss != null) {
                ma.minibossDiscardDeck.add(ma.currentMiniBoss);
                Log.d(CombatFragment.TAG, "✓ Discarded Mini-Boss '" + ma.currentMiniBoss.name + "' to MiniBoss Discard");
                ma.currentMiniBoss = null;
            }
        } else {
            f.appendLog("🎉 VICTORY! " + f.currentMonster.name + " has been defeated!");
            if (ma != null) {
                ma.monsterDiscardDeck.add(f.currentMonster);
                Log.d(CombatFragment.TAG, "✓ Discarded " + f.currentMonster.name + " to Monster Discard");
            }
        }

        int totalGold = f.currentMonster.lootGold;
        int totalXp = f.currentMonster.exp;
        int totalLoot = 0;
        int totalPotion = 0;

        switch (f.currentMonster.rewardType) {
            case 0: totalGold += 1; break;
            case 1: totalLoot += 1; break;
            case 2: totalPotion += 1; totalLoot += 1; break;
        }

        if (ma != null && ma.currentEnvironment != null) {
            String envId = ma.currentEnvironment.id;
            String weakness = f.currentMonster.weakness != null ? f.currentMonster.weakness.toLowerCase() : "";
            if ("environment_01".equals(envId)) { f.player.modifyBlessing(1); f.appendLog("🌍 The Sanctum: +1 Blessing (monster slain)"); }
            if ("environment_02".equals(envId)) { totalPotion += 1; f.appendLog("🌍 The Shadow: +1 Potion (monster slain)"); }
            if ("environment_07".equals(envId)) { totalGold += 1; f.appendLog("🌍 The Abandoned: +1 Gold (monster slain)"); }
            if ("environment_03".equals(envId) && "undead".equals(weakness)) { totalGold += 1; f.appendLog("🌍 Deathgrotto: +1 Gold (undead weakness)"); }
            if ("environment_04".equals(envId) && "fire".equals(weakness)) { totalGold += 1; f.appendLog("🌍 Frostglen: +1 Gold (fire weakness)"); }
            if ("environment_06".equals(envId) && "ice".equals(weakness)) { totalGold += 1; f.appendLog("🌍 Parched: +1 Gold (ice weakness)"); }
        }

        switch (f.currentMonster.id) {
            case "mon_08": f.player.modifyRation(1); f.appendLog("🐟 Scavenged 1 Ration from the Fishman's remains!"); break;
            case "mon_14": f.player.modifyCurse(1); f.appendLog("🧿 A dying Curse befalls you for slaying this creature!"); break;
            case "mon_16":
                int bonusBlessing = Math.max(0, f.player.getMorality());
                f.player.modifyBlessing(bonusBlessing);
                f.appendLog("👑 Bone Lord vanquished! Gained " + bonusBlessing + " Blessing.");
                break;
            case "mon_23": case "mon_29": case "mon_37": totalPotion += 1; f.appendLog("🦎 An extra Potion dropped from Mimic!"); break;
            case "mon_22": f.player.modifyMorality(1); f.appendLog("💀 The restless soul finds peace. Gained 1 Morality!"); break;
            case "mon_34": f.player.modifyBlessing(1); f.appendLog("⚔️ Tainted Warrior's spirit is set free. Gained 1 Blessing!"); break;
            case "mon_36": f.player.modifyBlessing(1); f.player.modifyMorality(1); f.appendLog("🙏 The curse is broken. Gained 1 Blessing and 1 Morality!"); break;
            default: break;
        }

        if ("skirmish".equalsIgnoreCase(f.doorType) && !f.isRevealed) {
            totalGold += 1;
            f.appendLog("🗡️ skirmish Victory Bonus: +1 Gold for defeating the revealed threat!");
        }

        if (f.player.hasItem("loot_34") && f.currentMonster != null && f.currentMonster.weakness != null) {
            String stashWeakness = f.currentMonster.weakness.toLowerCase();
            switch (stashWeakness) {
                case "ice": totalGold += 1; f.appendLog("💎 Mizlak's Stash: +1 Gold (ice weakness)!"); break;
                case "fire": f.player.modifyHp(1); f.appendLog("❤️ Mizlak's Stash: +1 HP (fire weakness)!"); break;
                case "undead": f.player.modifyPoison(1); f.appendLog("☠️ Mizlak's Stash: +1 Poison (undead weakness)!"); break;
            }
        }

        if (f.player.hasEquipped("loot_82") && f.monsterHpBeforeLastHit > 0) {
            if (f.monsterCurrentHp == 0) {
                totalGold += 1;
                totalXp += 1;
                f.appendLog("🏆 Trophy: Perfect kill! +1 Gold, +1 XP!");
            }
        }
        if (f.player.hasEquipped("loot_54")) {
            f.player.modifyHp(-1);
            f.player.modifyEnergy(-1);
            totalXp += 1;
            f.appendLog("⚰️ Grave Stomper: -1 HP, -1 Energy, +1 XP!");
        }
        if (f.player.hasEquipped("loot_50")) {
            f.player.modifyEnergy(2);
            f.player.modifyHp(2);
            f.appendLog("🪄 DeScepter: +2 Energy, +2 HP!");
        }
        if (totalPotion >= 1 && f.player.hasSkill("skill_02")) {
            totalPotion += 2;
            f.appendLog("⚗️ Alchemy: +1 bonus Potion from loot!");
        }
        if (totalGold > 0 && f.player.hasSkill("skill_21")) {
            f.player.modifyEnergy(1);
            f.appendLog("💎 Treasure Hunter: +1 Energy from gold loot!");
        }
        if (f.player.hasItem("loot_30") && totalLoot > 1) {
            if (f.random.nextInt(4) == 0) {
                totalGold += 1;
                f.appendLog("🍀 Lucky Charm shines! +1 bonus Gold!");
            }
        }
        if (f.isMiniBossFight) { totalLoot += 10; }

        f.appendLog("📦 Rewards: " + totalLoot + " Loot, " + totalPotion + " Potion, "
                + totalGold + " Gold, " + totalXp + " XP");

        f.playSound("sfx_stat_up_all");

        f.updatePlayerUI();
        f.showTurnAnnouncement("🎉 VICTORY!");

        final int fLoot = totalLoot;
        final int fPotion = totalPotion;
        final int fGold = totalGold;
        final int fXp = totalXp;

        f.handler.postDelayed(() -> {
            if (f.isAdded()) {
                ChestRevealDialogFragment chest = ChestRevealDialogFragment.newInstance(fLoot, fPotion, fGold, fXp);
                chest.show(f.getParentFragmentManager(), "ChestReveal");
            }
        }, CombatFragment.TURN_ANNOUNCE_DELAY);
    }

    void handleGameOver() {
        f.isCombatEnded = true;
        f.stopGlobalBGM();

        if (f.deathCrossPlayer != null) {
            f.deathCrossPlayer.playDeathAnimation();
        }

        if (f.isBossFight && !f.isMiniBossFight) {
            f.appendLog("💀 YOU HAVE BEEN SLAIN by FINAL BOSS " + f.currentMonster.name + "!");
        } else if (f.isBossFight && f.isMiniBossFight) {
            f.appendLog("💀 YOU HAVE BEEN SLAIN by MINI-BOSS " + f.currentMonster.name + "!");
        } else {
            f.appendLog("💀 YOU HAVE BEEN SLAIN by " + f.currentMonster.name + "!");
        }

        MainActivity ma = (MainActivity) f.getActivity();
        if (ma != null) {
            if (f.isBossFight && !f.isMiniBossFight && f.currentBossData != null) {
                ma.bossDiscardDeck.add(f.currentBossData);
            } else if (f.isBossFight && f.isMiniBossFight && ma.currentMiniBoss != null) {
                ma.minibossDiscardDeck.add(ma.currentMiniBoss);
                ma.currentMiniBoss = null;
            } else {
                ma.monsterDiscardDeck.add(f.currentMonster);
            }
        }

        f.showTurnAnnouncement("💀 GAME OVER!");

        f.handler.postDelayed(() -> {
            if (f.isAdded()) {
                GameOverFragment gameOverFragment = GameOverFragment.newInstance(false);
                f.requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, gameOverFragment)
                        .commit();
            }
        }, CombatFragment.TURN_ANNOUNCE_DELAY);
    }
}


