package com.example.ironhelmmobile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;

/**
 * CombatPlayerTurnHelper — Player Turn, Dice Rolling, Potions, Attack Execution
 */
class CombatPlayerTurnHelper {

    final CombatFragment f;

    /** Auto-incrementing delay for staggered skill-button pop-in animations */
    private long skillBtnDelay = 0;

    CombatPlayerTurnHelper(CombatFragment fragment) {
        this.f = fragment;
    }

    /**
     * Show a skill/loot action button with a staggered pop-in animation.
     * Each call bumps the delay by 80 ms so buttons cascade onto the screen.
     */
    private void showSkillBtn(Button btn) {
        if (btn == null) return;
        f.popInViewDelayed(btn, skillBtnDelay);
        skillBtnDelay += 80;
    }

    // ====================================================================
    // PLAYER TURN START
    // ====================================================================

    void startPlayerTurn() {
        if (f.isCombatEnded || !f.isAdded()) return;

        // Monster passive effects at start of player turn
        if (f.currentMonster != null && "mon_42".equals(f.currentMonster.id)) {
            if (f.player != null && f.monsterCurrentHp > 1) {
                f.monsterCurrentHp = Math.max(0, f.monsterCurrentHp - 1);
                f.player.modifyHp(-1);
                f.appendLog("☠️ " + f.currentMonster.name + " drains 1 HP from both you and the foe!");
                try { f.playSound("sfx_stat_up_poison"); } catch (Exception ignored) {}
                if (f.isAdded() && f.getContext() != null) {
                    Toast.makeText(f.getContext(), "Both you and " + f.currentMonster.name + " lose 1 HP!", Toast.LENGTH_SHORT).show();
                }
                if (f.imgMonster != null) {
                    f.playTakeDamageAnim(f.imgMonster);
                    f.showFloatingDamage(f.imgMonster, 1);
                }
                if (f.imgPlayer != null) {
                    f.playTakeDamageAnim(f.imgPlayer);
                    f.showFloatingDamage(f.imgPlayer, 1);
                }
                f.updateMonsterUI();
                f.updatePlayerUI();
                if (f.player.isGameOver()) {
                    f.monsterTurnHelper.handleGameOver();
                    return;
                }
                if (f.monsterCurrentHp <= 0) {
                    f.monsterTurnHelper.handleVictory();
                    return;
                }
            }
        }

        // Boss_06 passive
        if (f.currentMonster != null && "boss_06".equals(f.currentMonster.id) && f.player != null) {
            if (f.player.equipment == null || f.player.equipment.body == null) {
                f.player.modifyHp(-1);
                f.appendLog("🔥 " + f.currentMonster.name + " burns you for 1 damage! (No body armor)");
                try { f.playSound("sfx_stat_up_poison"); } catch (Exception ignored) {}
                if (f.isAdded() && f.getContext() != null)
                    Toast.makeText(f.getContext(), "🔥 " + f.currentMonster.name + ": -1 HP (no armor)!", Toast.LENGTH_SHORT).show();
                if (f.imgPlayer != null) {
                    f.playTakeDamageAnim(f.imgPlayer);
                    f.showFloatingDamage(f.imgPlayer, 1);
                }
                f.updatePlayerUI();
                if (f.player.isGameOver()) {
                    f.monsterTurnHelper.handleGameOver();
                    return;
                }
            }
        }

        // Miniboss_01 passive
        if (f.currentMonster != null && "miniboss_01".equals(f.currentMonster.id) && f.player != null) {
            if (f.player.getGold() > 0) {
                f.player.modifyGold(-1);
                f.appendLog("👑 Goblin King steals 1 Gold from you! Gold: " + f.player.getGold());
                if (f.isAdded() && f.getContext() != null)
                    Toast.makeText(f.getContext(), "👑 Goblin King: -1 Gold!", Toast.LENGTH_SHORT).show();
            } else {
                f.player.modifyHp(-1);
                f.appendLog("👑 Goblin King demands tribute! No Gold — you lose 1 HP instead!");
                if (f.isAdded() && f.getContext() != null)
                    Toast.makeText(f.getContext(), "👑 Goblin King: No Gold — -1 HP!", Toast.LENGTH_SHORT).show();
                if (f.imgPlayer != null) {
                    f.playTakeDamageAnim(f.imgPlayer);
                    f.showFloatingDamage(f.imgPlayer, 1);
                }
            }
            try { f.playSound("sfx_stat_up_poison"); } catch (Exception ignored) {}
            f.updatePlayerUI();
            if (f.player.isGameOver()) {
                f.monsterTurnHelper.handleGameOver();
                return;
            }
        }

        f.appendLog("🗡️ YOUR TURN! Choose your Energy to attack.");
        f.showActionButtons();

        int webExtra = f.spiderWebDebuff ? 1 : 0;
        int energy0Cost = 0 + webExtra;
        int energy1Cost = 1 + webExtra;

        f.btnEnergy0.setEnabled(f.player.getEnergy() >= energy0Cost);
        f.btnEnergy1.setEnabled(f.player.getEnergy() >= energy1Cost);
        f.updateButtonAppearance(f.btnEnergy0, f.player.getEnergy() >= energy0Cost);
        f.updateButtonAppearance(f.btnEnergy1, f.player.getEnergy() >= energy1Cost);

        if (f.spiderWebDebuff) {
            f.btnEnergy0.setText("🕸️ 1 Energy (2 dice)");
            f.btnEnergy1.setText("🕸️ 2 Energy (1 die)");
            f.appendLog("🕸️ Web entangled! Costs 1 extra Energy.");
        }

        boolean hasCombatPotion = false;
        if (f.player != null) {
            for (GameDataModels.Card c : f.player.getInventory()) {
                if (c instanceof GameDataModels.PotionData) {
                    String nm = c.name != null ? c.name : "";
                    if ("Holy Water".equals(nm) || "Ice Shard".equals(nm) || "Spark Bomb".equals(nm)) {
                        hasCombatPotion = true;
                        break;
                    }
                }
            }
        }
        if (f.btnPotion != null) {
            f.btnPotion.setEnabled(hasCombatPotion);
            f.updateButtonAppearance(f.btnPotion, hasCombatPotion);
        }

        f.btnEnergy0.setOnClickListener(v -> {
            f.canRerollCurrentTurn = true;
            if (f.currentMonster != null && "mon_26".equals(f.currentMonster.id)) {
                f.canRerollCurrentTurn = false;
                f.appendLog("🪨 Grunkle's presence prevents you from rerolling!");
            }
            executePlayerAttack(energy0Cost, 2);
        });
        f.btnEnergy1.setOnClickListener(v -> {
            f.canRerollCurrentTurn = f.player.hasSkill("skill_20");
            if (f.canRerollCurrentTurn) {
                f.appendLog("🧠 Tactics skill ready! You may reroll this die.");
            }
            executePlayerAttack(energy1Cost, 1);
        });
        if (f.btnPotion != null) {
            f.btnPotion.setOnClickListener(v -> showCombatPotionDialog());
        }

        // Setup skill buttons (abbreviated for space - add remaining skills as needed)
        setupSkillButtons();
    }

    private void setupSkillButtons() {
        // Stagger counter: each visible skill button pops in 80ms after the previous one
        skillBtnDelay = 240; // starts after the 3 main buttons (0 / 80 / 160 ms)

        // ══════════ SKILL: Berserk (skill_08) ══════════
        // Sacrifice 2 HP, roll 1 die, deal result + 3 DMG. No reroll.
        if (f.btnBerserk != null) {
            if (f.player.hasSkill("skill_08") && f.player.getCurrentHp() > 2) {
                f.btnBerserk.setText("💢 Berserk (2 HP)");
                showSkillBtn(f.btnBerserk);
                f.btnBerserk.setEnabled(true);
                f.updateButtonAppearance(f.btnBerserk, true);
                f.btnBerserk.setOnClickListener(v -> {
                    if (f.isCombatEnded) return;
                    f.player.modifyHp(-2);
                    f.appendLog("💢 You sacrificed 2 HP for BERSERK!");
                    f.updatePlayerUI();
                    f.hideActionButtons();

                    int[] berserkResult = new int[1];
                    f.canRerollCurrentTurn = false;
                    rollDice(1, () -> {
                        if (f.isCombatEnded || !f.isAdded()) return;
                        int berserkDmg = berserkResult[0] + 3;

                        int bonusAmmo = 0;
                        if (!f.firstPlayerDamageDealt && "ambush".equalsIgnoreCase(f.doorType) && f.isRevealed) {
                            bonusAmmo = 3;
                            f.appendLog("⚔️ Ambush bonus: +3 DMG!");
                        }
                        f.firstPlayerDamageDealt = true;

                        final int finalBerserkDmg = berserkDmg + bonusAmmo;
                        f.appendLog("💢 Berserk damage: " + berserkResult[0] + " + 3 = " + finalBerserkDmg);

                        if (!f.hasPlayerAttacked) f.hasPlayerAttacked = true;

                        f.attackAnimation(f.imgPlayer, f.imgMonster, true, () -> {
                            if (f.isCombatEnded || !f.isAdded()) return;
                            f.playSound("sfx_player_attack");
                            f.monsterCurrentHp -= finalBerserkDmg;
                            f.playTakeDamageAnim(f.imgMonster);
                            f.showFloatingDamage(f.imgMonster, finalBerserkDmg);
                            f.appendLog("💥 You dealt " + finalBerserkDmg + " DMG! " + f.currentMonster.name + " HP: "
                                    + Math.max(0, f.monsterCurrentHp) + "/" + f.monsterMaxHp);
                            f.updateMonsterUI();
                            // Boss/MiniBoss counter-effects (skill attack — isNormalAttack=false)
                            applyBossCounterEffectsAfterPlayerAttack(finalBerserkDmg, false);
                            if (f.player.isGameOver()) {
                                f.monsterTurnHelper.handleGameOver();
                            } else if (f.monsterCurrentHp <= 0) {
                                f.player.modifyHp(1);
                                f.monsterTurnHelper.handleVictory();
                            } else {
                                f.handler.postDelayed(() -> {
                                    if (!f.isCombatEnded && f.isAdded()) {
                                        f.showTurnAnnouncement("ENEMY TURN");
                                        f.handler.postDelayed(() -> {
                                            if (!f.isCombatEnded && f.isAdded()) f.monsterTurnHelper.monsterTurn(0);
                                        }, CombatFragment.TURN_ANNOUNCE_DELAY);
                                    }
                                }, 800);
                            }
                        });
                    }, berserkResult, false);
                });
            } else {
                f.btnBerserk.setVisibility(android.view.View.GONE);
            }
        }

        // ══════════ SKILL: Life Drain (skill_17) ══════════
        // Spend 2 Energy, roll 1 die, deal result DMG and heal result HP. No reroll.
        if (f.btnLifeDrain != null) {
            if (f.player.hasSkill("skill_17") && f.player.getEnergy() >= 2) {
                f.btnLifeDrain.setText("🩸 Life Drain (2 EN)");
                showSkillBtn(f.btnLifeDrain);
                f.btnLifeDrain.setEnabled(true);
                f.updateButtonAppearance(f.btnLifeDrain, true);
                f.btnLifeDrain.setOnClickListener(v -> {
                    if (f.isCombatEnded) return;
                    f.player.modifyEnergy(-2);
                    f.appendLog("🩸 You channel Life Drain! Spent 2 Energy.");
                    f.updatePlayerUI();
                    f.hideActionButtons();

                    int[] drainResult = new int[1];
                    f.canRerollCurrentTurn = false;
                    rollDice(1, () -> {
                        if (f.isCombatEnded || !f.isAdded()) return;
                        int drainDmg = drainResult[0];

                        int bonusAmmo = 0;
                        if (!f.firstPlayerDamageDealt && "ambush".equalsIgnoreCase(f.doorType) && f.isRevealed) {
                            bonusAmmo = 3;
                            f.appendLog("⚔️ Ambush bonus: +3 DMG!");
                        }
                        f.firstPlayerDamageDealt = true;

                        final int finalDrainDmg = drainDmg + bonusAmmo;
                        f.appendLog("🩸 Life Drain: " + finalDrainDmg + " DMG dealt, +" + finalDrainDmg + " HP healed!");

                        if (!f.hasPlayerAttacked) f.hasPlayerAttacked = true;

                        f.player.modifyHp(finalDrainDmg);
                        f.updatePlayerUI();

                        f.attackAnimation(f.imgPlayer, f.imgMonster, true, () -> {
                            if (f.isCombatEnded || !f.isAdded()) return;
                            f.playSound("sfx_player_attack");
                            f.monsterCurrentHp -= finalDrainDmg;
                            f.playTakeDamageAnim(f.imgMonster);
                            f.showFloatingDamage(f.imgMonster, finalDrainDmg);
                            f.appendLog("💥 You dealt " + finalDrainDmg + " DMG! "
                                    + f.currentMonster.name + " HP: "
                                    + Math.max(0, f.monsterCurrentHp) + "/" + f.monsterMaxHp);
                            f.updateMonsterUI();
                            // Boss/MiniBoss counter-effects (skill attack — isNormalAttack=false)
                            applyBossCounterEffectsAfterPlayerAttack(finalDrainDmg, false);
                            if (f.player.isGameOver()) {
                                f.monsterTurnHelper.handleGameOver();
                            } else if (f.monsterCurrentHp <= 0) {
                                f.monsterTurnHelper.handleVictory();
                            } else {
                                f.handler.postDelayed(() -> {
                                    if (!f.isCombatEnded && f.isAdded()) {
                                        f.showTurnAnnouncement("ENEMY TURN");
                                        f.handler.postDelayed(() -> {
                                            if (!f.isCombatEnded && f.isAdded()) f.monsterTurnHelper.monsterTurn(0);
                                        }, CombatFragment.TURN_ANNOUNCE_DELAY);
                                    }
                                }, 800);
                            }
                        });
                    }, drainResult, false);
                });
            } else {
                f.btnLifeDrain.setVisibility(android.view.View.GONE);
            }
        }

        // ══════════ LOOT: Greedy Strike (loot_55, Primary) ══════════
        // Roll 1 die, double damage, pay 3 Gold.
        if (f.btnGreedy != null) {
            if (f.player.hasEquipped("loot_55") && f.player.getGold() >= 3) {
                f.btnGreedy.setEnabled(true);
                f.btnGreedy.setText("💰 Greedy (Pay 3 Gold)");
                showSkillBtn(f.btnGreedy);
                f.btnGreedy.setOnClickListener(v -> {
                    if (f.isCombatEnded) return;
                    if (f.player.getGold() >= 3) {
                        f.player.modifyGold(-3);
                        f.appendLog("💰 GREEDY STRIKE chosen: Paid 3 Gold to double your damage on this attack.");
                        f.updatePlayerUI();
                    }
                    f.isGreedyActive = true;
                    f.canRerollCurrentTurn = false;
                    executePlayerAttack(0, 1);
                });
            } else {
                f.btnGreedy.setVisibility(android.view.View.GONE);
            }
        }

        // ══════════ LOOT: Poison Dart (loot_76, Accessory in inventory) ══════════
        // Roll 3d6, deal damage, consumable.
        if (f.btnPoisonDart != null) {
            if (f.player.hasItem("loot_76")) {
                f.btnPoisonDart.setEnabled(true);
                f.updateButtonAppearance(f.btnPoisonDart, true);
                showSkillBtn(f.btnPoisonDart);
                f.btnPoisonDart.setOnClickListener(v -> {
                    if (f.isCombatEnded) return;
                    f.hideActionButtons();

                    int dartD1 = f.random.nextInt(6) + 1;
                    int dartD2 = f.random.nextInt(6) + 1;
                    int dartD3 = f.random.nextInt(6) + 1;
                    int dartDmg = dartD1 + dartD2 + dartD3;

                    if (!f.hasPlayerAttacked) f.hasPlayerAttacked = true;

                    final int finalDartDmg = dartDmg;
                    f.attackAnimation(f.imgPlayer, f.imgMonster, true, () -> {
                        if (f.isCombatEnded || !f.isAdded()) return;
                        f.playSound("sfx_player_attack");

                        int dmgToDeal = finalDartDmg;
                        if (!f.firstPlayerDamageDealt && "ambush".equalsIgnoreCase(f.doorType) && f.isRevealed) {
                            dmgToDeal += 3;
                            f.appendLog("⚔️ Ambush bonus: +3 DMG!");
                        }
                        f.firstPlayerDamageDealt = true;

                        f.monsterHpBeforeLastHit = f.monsterCurrentHp;
                        f.monsterCurrentHp -= dmgToDeal;
                        f.playTakeDamageAnim(f.imgMonster);
                        f.showFloatingDamage(f.imgMonster, dmgToDeal);
                        f.appendLog("🎯 Poison Dart used! Rolled [" + dartD1 + "] + [" + dartD2 + "] + [" + dartD3 + "] = " + dmgToDeal + " damage.");
                        f.updateMonsterUI();

                        // Discard loot_76
                        GameDataModels.Card dartCard = null;
                        for (GameDataModels.Card c : f.player.getInventory()) {
                            if (c instanceof GameDataModels.LootData && "loot_76".equals(c.id)) {
                                dartCard = c;
                                break;
                            }
                        }
                        if (dartCard != null) {
                            f.player.getInventory().remove(dartCard);
                            MainActivity maDart = (MainActivity) f.getActivity();
                            if (maDart != null) maDart.moveItemToDiscard(dartCard);
                        }

                        // Boss/MiniBoss counter-effects (item attack — isNormalAttack=false)
                        applyBossCounterEffectsAfterPlayerAttack(dmgToDeal, false);

                        if (f.player.isGameOver()) {
                            f.monsterTurnHelper.handleGameOver();
                        } else if (f.monsterCurrentHp <= 0) {
                            f.monsterTurnHelper.handleVictory();
                        } else {
                            f.handler.postDelayed(() -> {
                                if (!f.isCombatEnded && f.isAdded()) {
                                    f.showTurnAnnouncement("ENEMY TURN");
                                    f.handler.postDelayed(() -> {
                                        if (!f.isCombatEnded && f.isAdded()) f.monsterTurnHelper.monsterTurn(0);
                                    }, CombatFragment.TURN_ANNOUNCE_DELAY);
                                }
                            }, 800);
                        }
                    });
                });
            } else {
                f.btnPoisonDart.setVisibility(android.view.View.GONE);
            }
        }

        // ══════════ LOOT: Holy Hand Grenade (loot_28, Accessory in inventory) ══════════
        // Fixed 8 damage vs undead, consumable.
        if (f.btnHolyGrenade != null) {
            String holyWeakness = f.currentMonster != null && f.currentMonster.weakness != null
                    ? f.currentMonster.weakness.toLowerCase() : "";
            if (f.player.hasItem("loot_28") && "undead".equals(holyWeakness)) {
                f.btnHolyGrenade.setEnabled(true);
                f.updateButtonAppearance(f.btnHolyGrenade, true);
                showSkillBtn(f.btnHolyGrenade);
                f.btnHolyGrenade.setOnClickListener(v -> {
                    if (f.isCombatEnded) return;
                    f.hideActionButtons();

                    if (!f.hasPlayerAttacked) f.hasPlayerAttacked = true;

                    f.attackAnimation(f.imgPlayer, f.imgMonster, true, () -> {
                        if (f.isCombatEnded || !f.isAdded()) return;
                        f.playSound("sfx_player_attack");

                        int dmgToDeal = 8;
                        if (!f.firstPlayerDamageDealt && "ambush".equalsIgnoreCase(f.doorType) && f.isRevealed) {
                            dmgToDeal += 3;
                            f.appendLog("⚔️ Ambush bonus: +3 DMG!");
                        }
                        f.firstPlayerDamageDealt = true;

                        f.monsterHpBeforeLastHit = f.monsterCurrentHp;
                        f.monsterCurrentHp -= dmgToDeal;
                        f.playTakeDamageAnim(f.imgMonster);
                        f.showFloatingDamage(f.imgMonster, dmgToDeal);
                        f.appendLog("⛪ Holy Hand Grenade exploded! Dealt " + dmgToDeal + " holy damage.");
                        f.updateMonsterUI();

                        // Discard loot_28
                        GameDataModels.Card grenadeCard = null;
                        for (GameDataModels.Card c : f.player.getInventory()) {
                            if (c instanceof GameDataModels.LootData && "loot_28".equals(c.id)) {
                                grenadeCard = c;
                                break;
                            }
                        }
                        if (grenadeCard != null) {
                            f.player.getInventory().remove(grenadeCard);
                            MainActivity maGrenade = (MainActivity) f.getActivity();
                            if (maGrenade != null) maGrenade.moveItemToDiscard(grenadeCard);
                        }

                        // Boss/MiniBoss counter-effects (item attack — isNormalAttack=false)
                        applyBossCounterEffectsAfterPlayerAttack(dmgToDeal, false);

                        if (f.player.isGameOver()) {
                            f.monsterTurnHelper.handleGameOver();
                        } else if (f.monsterCurrentHp <= 0) {
                            f.monsterTurnHelper.handleVictory();
                        } else {
                            f.handler.postDelayed(() -> {
                                if (!f.isCombatEnded && f.isAdded()) {
                                    f.showTurnAnnouncement("ENEMY TURN");
                                    f.handler.postDelayed(() -> {
                                        if (!f.isCombatEnded && f.isAdded()) f.monsterTurnHelper.monsterTurn(0);
                                    }, CombatFragment.TURN_ANNOUNCE_DELAY);
                                }
                            }, 800);
                        }
                    });
                });
            } else {
                f.btnHolyGrenade.setVisibility(android.view.View.GONE);
            }
        }

        // ══════════ LOOT: Axe Throw (loot_21, Primary) ══════════
        // Throw axe for 2d6 + potential berserk bonus, destroy weapon.
        if (f.btnAxeThrow != null) {
            if (f.player.hasEquipped("loot_21")) {
                f.btnAxeThrow.setEnabled(true);
                f.updateButtonAppearance(f.btnAxeThrow, true);
                showSkillBtn(f.btnAxeThrow);
                f.btnAxeThrow.setOnClickListener(v -> {
                    if (f.isCombatEnded) return;
                    f.hideActionButtons();

                    int axeD1 = f.random.nextInt(6) + 1;
                    int axeD2 = f.random.nextInt(6) + 1;
                    int axeDmg = axeD1 + axeD2;

                    if (f.player.hasSkill("skill_08")) {
                        axeDmg += 5;
                        f.appendLog("💢 Berserk fury empowers the throw! +5 DMG!");
                    }

                    f.appendLog("🪓 You threw your Axe! [" + axeD1 + "] + [" + axeD2 + "] = " + axeDmg + " damage.");

                    if (!f.hasPlayerAttacked) f.hasPlayerAttacked = true;

                    final int finalAxeDmg = axeDmg;
                    f.attackAnimation(f.imgPlayer, f.imgMonster, true, () -> {
                        if (f.isCombatEnded || !f.isAdded()) return;
                        f.playSound("sfx_player_attack");

                        int dmgToDeal = finalAxeDmg;
                        if (!f.firstPlayerDamageDealt && "ambush".equalsIgnoreCase(f.doorType) && f.isRevealed) {
                            dmgToDeal += 3;
                            f.appendLog("⚔️ Ambush bonus: +3 DMG!");
                        }
                        f.firstPlayerDamageDealt = true;

                        f.monsterHpBeforeLastHit = f.monsterCurrentHp;
                        f.monsterCurrentHp -= dmgToDeal;
                        f.playTakeDamageAnim(f.imgMonster);
                        f.showFloatingDamage(f.imgMonster, dmgToDeal);
                        f.appendLog("💥 Axe dealt " + dmgToDeal + " DMG! "
                                + f.currentMonster.name + " HP: "
                                + Math.max(0, f.monsterCurrentHp) + "/" + f.monsterMaxHp);
                        f.updateMonsterUI();

                        GameDataModels.Card axeCard = f.player.equipment.primaryHand;
                        f.player.equipment.primaryHand = null;
                        if (axeCard != null) {
                            f.player.getInventory().remove(axeCard);
                            MainActivity maAxe = (MainActivity) f.getActivity();
                            if (maAxe != null) maAxe.moveItemToDiscard(axeCard);
                            f.appendLog("🪓 Your Axe has been thrown away!");
                        }

                        // Boss/MiniBoss counter-effects (item attack — isNormalAttack=false)
                        applyBossCounterEffectsAfterPlayerAttack(dmgToDeal, false);

                        if (f.player.isGameOver()) {
                            f.monsterTurnHelper.handleGameOver();
                        } else if (f.monsterCurrentHp <= 0) {
                            f.monsterTurnHelper.handleVictory();
                        } else {
                            f.handler.postDelayed(() -> {
                                if (!f.isCombatEnded && f.isAdded()) {
                                    f.showTurnAnnouncement("ENEMY TURN");
                                    f.handler.postDelayed(() -> {
                                        if (!f.isCombatEnded && f.isAdded()) f.monsterTurnHelper.monsterTurn(0);
                                    }, CombatFragment.TURN_ANNOUNCE_DELAY);
                                }
                            }, 800);
                        }
                    });
                });
            } else {
                f.btnAxeThrow.setVisibility(android.view.View.GONE);
            }
        }

        // ══════════ LOOT: Spetum Attack (loot_81, Two hand) ══════════
        // Spend 1 Blessing, roll 2d6 damage.
        if (f.btnSpetum != null) {
            if (f.player.hasEquipped("loot_81") && f.player.getBlessing() > 0) {
                f.btnSpetum.setEnabled(true);
                f.updateButtonAppearance(f.btnSpetum, true);
                showSkillBtn(f.btnSpetum);
                f.btnSpetum.setOnClickListener(v -> {
                    if (f.isCombatEnded) return;
                    f.player.modifyBlessing(-1);
                    f.appendLog("🔱 Spetum Attack! Spent 1 Blessing.");
                    f.updatePlayerUI();
                    f.hideActionButtons();

                    int spD1 = f.random.nextInt(6) + 1;
                    int spD2 = f.random.nextInt(6) + 1;
                    int spDmg = spD1 + spD2;

                    f.appendLog("🔱 Spetum rolls: [" + spD1 + "] + [" + spD2 + "] = " + spDmg + " damage.");

                    if (!f.hasPlayerAttacked) f.hasPlayerAttacked = true;

                    final int finalSpDmg = spDmg;
                    f.attackAnimation(f.imgPlayer, f.imgMonster, true, () -> {
                        if (f.isCombatEnded || !f.isAdded()) return;
                        f.playSound("sfx_player_attack");

                        int dmgToDeal = finalSpDmg;
                        if (!f.firstPlayerDamageDealt && "ambush".equalsIgnoreCase(f.doorType) && f.isRevealed) {
                            dmgToDeal += 3;
                            f.appendLog("⚔️ Ambush bonus: +3 DMG!");
                        }
                        f.firstPlayerDamageDealt = true;

                        f.monsterHpBeforeLastHit = f.monsterCurrentHp;
                        f.monsterCurrentHp -= dmgToDeal;
                        f.playTakeDamageAnim(f.imgMonster);
                        f.showFloatingDamage(f.imgMonster, dmgToDeal);
                        f.appendLog("💥 Spetum dealt " + dmgToDeal + " DMG! "
                                + f.currentMonster.name + " HP: "
                                + Math.max(0, f.monsterCurrentHp) + "/" + f.monsterMaxHp);
                        f.updateMonsterUI();

                        // Boss/MiniBoss counter-effects (item attack — isNormalAttack=false)
                        applyBossCounterEffectsAfterPlayerAttack(dmgToDeal, false);

                        if (f.player.isGameOver()) {
                            f.monsterTurnHelper.handleGameOver();
                        } else if (f.monsterCurrentHp <= 0) {
                            f.monsterTurnHelper.handleVictory();
                        } else {
                            f.handler.postDelayed(() -> {
                                if (!f.isCombatEnded && f.isAdded()) {
                                    f.showTurnAnnouncement("ENEMY TURN");
                                    f.handler.postDelayed(() -> {
                                        if (!f.isCombatEnded && f.isAdded()) f.monsterTurnHelper.monsterTurn(0);
                                    }, CombatFragment.TURN_ANNOUNCE_DELAY);
                                }
                            }, 800);
                        }
                    });
                });
            } else {
                f.btnSpetum.setVisibility(android.view.View.GONE);
            }
        }

        // ══════════ LOOT: Undeath Potion (loot_44, Accessory in inventory) ══════════
        // Change monster weakness to undead (consumable).
        if (f.btnUndeathPotion != null) {
            String monWeakness = f.currentMonster != null && f.currentMonster.weakness != null
                    ? f.currentMonster.weakness.toLowerCase() : "";
            if (f.player.hasItem("loot_44") && !"undead".equals(monWeakness)) {
                f.btnUndeathPotion.setEnabled(true);
                f.updateButtonAppearance(f.btnUndeathPotion, true);
                showSkillBtn(f.btnUndeathPotion);
                f.btnUndeathPotion.setOnClickListener(v -> {
                    if (f.isCombatEnded) return;
                    f.currentMonster.weakness = "undead";
                    if (f.ivWeakness != null) f.ivWeakness.setImageResource(R.drawable.icon_weakness_undead);
                    f.appendLog("🧪 Undeath Potion used! " + f.currentMonster.name + " is now weak to UNDEAD.");

                    GameDataModels.Card undeathCard = null;
                    for (GameDataModels.Card c : f.player.getInventory()) {
                        if (c instanceof GameDataModels.LootData && "loot_44".equals(c.id)) {
                            undeathCard = c;
                            break;
                        }
                    }
                    if (undeathCard != null) {
                        f.player.getInventory().remove(undeathCard);
                        MainActivity maUndeath = (MainActivity) f.getActivity();
                        if (maUndeath != null) maUndeath.moveItemToDiscard(undeathCard);
                    }

                    f.updateMonsterUI();
                    f.btnUndeathPotion.setVisibility(android.view.View.GONE);
                });
            } else {
                f.btnUndeathPotion.setVisibility(android.view.View.GONE);
            }
        }

        // ══════════ LOOT: Magic Acorn (loot_73, Accessory) ══════════
        // Instantly destroy non-boss enemy, no loot rewards.
        if (f.btnMagicAcorn != null) {
            if (f.player.hasItem("loot_73") && !f.isBossFight) {
                f.btnMagicAcorn.setEnabled(true);
                f.updateButtonAppearance(f.btnMagicAcorn, true);
                showSkillBtn(f.btnMagicAcorn);
                f.btnMagicAcorn.setOnClickListener(v -> {
                    if (f.isCombatEnded) return;
                    f.isCombatEnded = true;
                    f.stopCombatBGM();
                    f.hideActionButtons();

                    f.player.addXp(2);
                    f.appendLog("🌰 Magic Acorn used! Enemy destroyed. +2 XP.");

                    GameDataModels.Card acornCard = null;
                    for (GameDataModels.Card c : f.player.getInventory()) {
                        if (c instanceof GameDataModels.LootData && "loot_73".equals(c.id)) {
                            acornCard = c;
                            break;
                        }
                    }
                    if (acornCard != null) {
                        f.player.getInventory().remove(acornCard);
                        MainActivity maAcorn = (MainActivity) f.getActivity();
                        if (maAcorn != null) maAcorn.moveItemToDiscard(acornCard);
                    }

                    MainActivity ma = (MainActivity) f.getActivity();
                    if (ma != null && f.currentMonster != null) {
                        ma.monsterDiscardDeck.add(f.currentMonster);
                    }

                    if (f.deathCrossMonster != null) {
                        f.deathCrossMonster.playDeathAnimation();
                    }

                    f.updatePlayerUI();
                    f.showTurnAnnouncement("🌰 ENEMY DESTROYED!");

                    f.handler.postDelayed(() -> {
                        if (f.isAdded()) {
                            f.getParentFragmentManager().setFragmentResult("door_resolved_key", new android.os.Bundle());
                            GameMainFragment.popWithDoorTransition(f);
                        }
                    }, CombatFragment.TURN_ANNOUNCE_DELAY);
                });
            } else {
                f.btnMagicAcorn.setVisibility(android.view.View.GONE);
            }
        }
    }

    // ====================================================================
    // POTION DIALOG & USAGE
    // ====================================================================

    void showCombatPotionDialog() {
        if (f.player == null || !f.isAdded()) return;

        int countHoly = 0, countIce = 0, countSpark = 0;
        GameDataModels.PotionData cardHoly = null, cardIce = null, cardSpark = null;

        for (GameDataModels.Card c : f.player.getInventory()) {
            if (!(c instanceof GameDataModels.PotionData)) continue;
            GameDataModels.PotionData p = (GameDataModels.PotionData) c;
            String nm = p.name != null ? p.name : "";
            if ("Holy Water".equals(nm)) { countHoly++; cardHoly = p; }
            else if ("Ice Shard".equals(nm)) { countIce++; cardIce = p; }
            else if ("Spark Bomb".equals(nm)) { countSpark++; cardSpark = p; }
        }

        if (countHoly == 0 && countIce == 0 && countSpark == 0) {
            Toast.makeText(f.getContext(), "No combat potions available", Toast.LENGTH_SHORT).show();
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(f.requireContext());
        View view = inflater.inflate(R.layout.dialog_combat_potions, null);

        LinearLayout layoutHoly = view.findViewById(R.id.layoutHoly);
        LinearLayout layoutIce = view.findViewById(R.id.layoutIce);
        LinearLayout layoutSpark = view.findViewById(R.id.layoutSpark);

        ImageView imgHoly = view.findViewById(R.id.imgHoly);
        ImageView imgIce = view.findViewById(R.id.imgIce);
        ImageView imgSpark = view.findViewById(R.id.imgSpark);

        TextView tvCountHoly = view.findViewById(R.id.tvCountHoly);
        TextView tvCountIce = view.findViewById(R.id.tvCountIce);
        TextView tvCountSpark = view.findViewById(R.id.tvCountSpark);

        if (countHoly > 0 && cardHoly != null) {
            layoutHoly.setVisibility(View.VISIBLE);
            tvCountHoly.setText("x" + countHoly);
            try { if (cardHoly.imageName != null) f.setCombatImage(imgHoly, cardHoly.imageName); } catch (Exception ignored) {}
        } else {
            layoutHoly.setVisibility(View.GONE);
        }

        if (countIce > 0 && cardIce != null) {
            layoutIce.setVisibility(View.VISIBLE);
            tvCountIce.setText("x" + countIce);
            try { if (cardIce.imageName != null) f.setCombatImage(imgIce, cardIce.imageName); } catch (Exception ignored) {}
        } else {
            layoutIce.setVisibility(View.GONE);
        }

        if (countSpark > 0 && cardSpark != null) {
            layoutSpark.setVisibility(View.VISIBLE);
            tvCountSpark.setText("x" + countSpark);
            try { if (cardSpark.imageName != null) f.setCombatImage(imgSpark, cardSpark.imageName); } catch (Exception ignored) {}
        } else {
            layoutSpark.setVisibility(View.GONE);
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(f.requireContext());
        builder.setView(view);
        AlertDialog dialog = builder.create();

        try {
            if (dialog.getWindow() != null) dialog.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
        } catch (Exception ignored) {}

        final GameDataModels.PotionData[] selected = new GameDataModels.PotionData[1];
        final GameDataModels.PotionData refHoly = cardHoly;
        final GameDataModels.PotionData refIce = cardIce;
        final GameDataModels.PotionData refSpark = cardSpark;
        Button btnUse = view.findViewById(R.id.btnUse);
        Button btnCancel = view.findViewById(R.id.btnCancel);

        if (btnUse != null) {
            btnUse.setEnabled(false);
            btnUse.setAlpha(0.5f);
        }

        try { if (btnUse != null) UIUtils.addGameButtonEffect(btnUse); } catch (Exception ignored) {}
        try { if (btnCancel != null) UIUtils.addGameButtonEffect(btnCancel); } catch (Exception ignored) {}
        try { if (imgHoly != null) UIUtils.addGameButtonEffect(imgHoly); } catch (Exception ignored) {}
        try { if (imgIce != null) UIUtils.addGameButtonEffect(imgIce); } catch (Exception ignored) {}
        try { if (imgSpark != null) UIUtils.addGameButtonEffect(imgSpark); } catch (Exception ignored) {}

        Runnable clearSelection = () -> {
            try { imgHoly.setBackgroundResource(R.drawable.bg_item_unselected); } catch (Exception ignored) {}
            try { imgIce.setBackgroundResource(R.drawable.bg_item_unselected); } catch (Exception ignored) {}
            try { imgSpark.setBackgroundResource(R.drawable.bg_item_unselected); } catch (Exception ignored) {}
            selected[0] = null;
            if (btnUse != null) { btnUse.setEnabled(false); btnUse.setAlpha(0.5f); }
        };

        if (refHoly != null) {
            imgHoly.setOnClickListener(v -> {
                try { f.playSound("sfx_btn_click"); } catch (Exception ignored) {}
                clearSelection.run();
                selected[0] = refHoly;
                try { imgHoly.setBackgroundResource(R.drawable.bg_item_selected); } catch (Exception ignored) {}
                if (btnUse != null) { btnUse.setEnabled(true); btnUse.setAlpha(1.0f); }
            });
        }
        if (refIce != null) {
            imgIce.setOnClickListener(v -> {
                try { f.playSound("sfx_btn_click"); } catch (Exception ignored) {}
                clearSelection.run();
                selected[0] = refIce;
                try { imgIce.setBackgroundResource(R.drawable.bg_item_selected); } catch (Exception ignored) {}
                if (btnUse != null) { btnUse.setEnabled(true); btnUse.setAlpha(1.0f); }
            });
        }
        if (refSpark != null) {
            imgSpark.setOnClickListener(v -> {
                try { f.playSound("sfx_btn_click"); } catch (Exception ignored) {}
                clearSelection.run();
                selected[0] = refSpark;
                try { imgSpark.setBackgroundResource(R.drawable.bg_item_selected); } catch (Exception ignored) {}
                if (btnUse != null) { btnUse.setEnabled(true); btnUse.setAlpha(1.0f); }
            });
        }

        if (btnCancel != null) btnCancel.setOnClickListener(v -> {
            try { f.playSound("sfx_btn_click"); } catch (Exception ignored) {}
            try { dialog.dismiss(); } catch (Exception ignored) {}
        });

        if (btnUse != null) {
            btnUse.setOnClickListener(v -> {
                try { f.playSound("sfx_btn_click"); } catch (Exception ignored) {}
                if (selected[0] != null) {
                    useCombatPotion(selected[0]);
                    try { dialog.dismiss(); } catch (Exception ignored) {}
                }
            });
        }

        try {
            if (f.getActivity() instanceof MainActivity) {
                ((MainActivity) f.getActivity()).showDialogPreservingSystemUi(dialog);
            } else {
                dialog.show();
            }
        } catch (Exception e) {
            try { dialog.show(); } catch (Exception ignored) {}
        }
    }

    void useCombatPotion(GameDataModels.PotionData potion) {
        if (f.isCombatEnded || !f.isAdded() || potion == null || f.player == null) return;

        f.appendLog("🍾 You used " + potion.name + "!");
        f.hideActionButtons();

        MainActivity ma = (MainActivity) f.getActivity();
        GameDataModels.Card removed = null;
        for (int i = 0; i < f.player.getInventory().size(); i++) {
            GameDataModels.Card c = f.player.getInventory().get(i);
            if (c == potion || (c.name != null && c.name.equals(potion.name) && c.getClass().equals(potion.getClass()))) {
                removed = f.player.getInventory().remove(i);
                break;
            }
        }
        if (removed != null && ma != null) {
            ma.potionDiscardDeck.add((GameDataModels.PotionData) removed);
        }

        int[] result = new int[1];
        rollDice(1, () -> {
            if (f.isCombatEnded || !f.isAdded()) return;
            int diceDamage = result[0];

            if (f.currentMonster != null && "boss_10".equals(f.currentMonster.id)) {
                diceDamage = 0;
                f.appendLog("🛡️ Zogar is IMMUNE to all potion attacks! It deals 0 DMG.");
            }
            if (f.currentMonster != null && "mon_17".equals(f.currentMonster.id)) {
                diceDamage = 0;
                f.appendLog("🛡️ Death seer is IMMUNE to all potion attacks! It deals 0 DMG.");
            }

            int totalDmg = diceDamage;

            String weakness = f.currentMonster != null && f.currentMonster.weakness != null ? f.currentMonster.weakness.toLowerCase() : "";
            boolean bonus = false;
            if ("Holy Water".equals(potion.name) && "undead".equals(weakness)) bonus = true;
            if ("Ice Shard".equals(potion.name) && "ice".equals(weakness)) bonus = true;
            if ("Spark Bomb".equals(potion.name) && "fire".equals(weakness)) bonus = true;
            if (bonus) {
                totalDmg += 3;
                f.appendLog("🔥 Weakness exploited: +3 DMG");
            }

            int potionBonus = 0;
            if (f.player.hasEquipped("loot_26")) {
                potionBonus += 3;
                f.appendLog("🪵 Wooden Staff empowers potion: +3 DMG!");
            }
            if (f.player.hasItem("loot_35")) {
                potionBonus += 2;
                f.appendLog("🧪 Mortar and Pestle enhances potion: +2 DMG!");
            }
            if ("Spark Bomb".equals(potion.name) && f.player.hasItem("loot_67")) {
                totalDmg *= 2;
                f.appendLog("📕 Fire Tome doubles Spark Bomb damage!");
            }
            if ("Ice Shard".equals(potion.name) && f.player.hasItem("loot_71")) {
                totalDmg *= 2;
                f.appendLog("📘 Ice Tome doubles Ice Shard damage!");
            }

            totalDmg += potionBonus;

            // ═══ Ambush Bonus: First player damage +3 if ambush && isRevealed ═══
            int bonusAmmo = 0;
            if (!f.firstPlayerDamageDealt && "ambush".equalsIgnoreCase(f.doorType) && f.isRevealed) {
                bonusAmmo = 3;
                f.appendLog("⚔️ Ambush bonus: +3 DMG!");
            }
            f.firstPlayerDamageDealt = true;

            final int appliedDmg = totalDmg + bonusAmmo;

            f.attackAnimation(f.imgPlayer, f.imgMonster, true, () -> {
                if (f.isCombatEnded || !f.isAdded()) return;
                f.playSound("sfx_throw_potion");
                f.monsterCurrentHp -= appliedDmg;
                f.playTakeDamageAnim(f.imgMonster);
                f.showFloatingDamage(f.imgMonster, appliedDmg);
                f.appendLog("💥 You dealt " + appliedDmg + " DMG! " + f.currentMonster.name + " HP: "
                        + Math.max(0, f.monsterCurrentHp) + "/" + f.monsterMaxHp);
                f.updateMonsterUI();
                if (f.monsterCurrentHp <= 0) {
                    f.monsterTurnHelper.handleVictory();
                } else {
                    f.handler.postDelayed(() -> {
                        if (!f.isCombatEnded && f.isAdded()) {
                            f.showTurnAnnouncement("ENEMY TURN");
                            f.handler.postDelayed(() -> {
                                if (!f.isCombatEnded && f.isAdded()) f.monsterTurnHelper.monsterTurn(0);
                            }, CombatFragment.TURN_ANNOUNCE_DELAY);
                        }
                    }, 800);
                }
            });
        }, result, true);
    }

    // ====================================================================
    // DICE ROLLING
    // ====================================================================

    void rollDice(int diceCount, Runnable onComplete, int[] result, boolean playerRolling) {
        f.currentOnCompleteCallback = onComplete;
        f.currentResultArray = result;
        f.isPlayerRolling = playerRolling;
        f.currentDiceCount = diceCount;

        f.setInteractionBlocked(true);
        f.hideDiceResultDisplay();

        MainActivity mainActivity = (MainActivity) f.getActivity();
        if (mainActivity != null) {
            f.playSound("sfx_dice_roll");
            mainActivity.triggerGlobalDiceRoll(diceCount, results -> {
                try { mainActivity.hideGlobalDice(); } catch (Exception ignored) {}
                processDiceResult(results);
            }, false);
        } else {
            if (diceCount == 1) {
                int d1 = f.random.nextInt(6) + 1;
                processDiceResult(new int[]{d1});
            } else {
                int d1 = f.random.nextInt(6) + 1;
                int d2 = f.random.nextInt(6) + 1;
                processDiceResult(new int[]{d1, d2});
            }
        }
    }

    void processDiceResult(int[] results) {
        if (f.isCombatEnded || !f.isAdded()) return;

        int baseDamage = 0;
        if (f.currentDiceCount == 1) {
            int d1 = results.length > 0 ? results[0] : 0;

            // ══════════ SKILL: Weapon Mastery auto-reroll (single die only) ══════════
            if (f.isPlayerRolling && f.player != null) {
                String primaryName = (f.player.equipment != null && f.player.equipment.primaryHand != null
                        && f.player.equipment.primaryHand.name != null)
                        ? f.player.equipment.primaryHand.name : "";
                String lowerPrimary = primaryName.toLowerCase();

                // Archery (skill_07): auto-reroll if d1 == 1 when using a Bow or Staff
                if (f.player.hasSkill("skill_07") && (lowerPrimary.contains("bow") || lowerPrimary.contains("staff")) && d1 == 1) {
                    f.appendLog("🏹 Archery Mastery! Auto re-rolling bad result...");
                    MainActivity maReroll = (MainActivity) f.getActivity();
                    if (maReroll != null) {
                        f.playSound("sfx_dice_roll");
                        maReroll.triggerGlobalDiceRoll(1, rerollResults -> {
                            try { maReroll.hideGlobalDice(); } catch (Exception ignored) {}
                            processDiceResult(rerollResults);
                        }, false);
                    } else {
                        processDiceResult(new int[]{f.random.nextInt(6) + 1});
                    }
                    return;
                }

                // Cutlass (loot_62): auto-reroll if d1 == 1
                if (f.player.hasEquipped("loot_62") && d1 == 1) {
                    f.appendLog("⚔️ Cutlass! Auto re-rolling low result (" + d1 + ")...");
                    MainActivity maReroll = (MainActivity) f.getActivity();
                    if (maReroll != null) {
                        f.playSound("sfx_dice_roll");
                        maReroll.triggerGlobalDiceRoll(1, rerollResults -> {
                            try { maReroll.hideGlobalDice(); } catch (Exception ignored) {}
                            processDiceResult(rerollResults);
                        }, false);
                    } else {
                        processDiceResult(new int[]{f.random.nextInt(6) + 1});
                    }
                    return;
                }

                // Mace (loot_25) vs Undead: auto-reroll if d1 == 1, 2, or 3
                String monWeaknessD1 = f.currentMonster != null && f.currentMonster.weakness != null
                        ? f.currentMonster.weakness.toLowerCase() : "";
                if (f.player.hasEquipped("loot_25") && "undead".equals(monWeaknessD1) && (d1 == 1 || d1 == 2 || d1 == 3)) {
                    f.appendLog("🔨 Mace smites the undead! Auto re-rolling low result (" + d1 + ")...");
                    MainActivity maReroll = (MainActivity) f.getActivity();
                    if (maReroll != null) {
                        f.playSound("sfx_dice_roll");
                        maReroll.triggerGlobalDiceRoll(1, rerollResults -> {
                            try { maReroll.hideGlobalDice(); } catch (Exception ignored) {}
                            processDiceResult(rerollResults);
                        }, false);
                    } else {
                        processDiceResult(new int[]{f.random.nextInt(6) + 1});
                    }
                    return;
                }

                // Short Bow (loot_19): auto-reroll if d1 == 5 or 6
                if (f.player.hasEquipped("loot_19") && (d1 == 5 || d1 == 6)) {
                    f.appendLog("🏹 Short Bow! Auto re-rolling high result (" + d1 + ")...");
                    MainActivity maReroll = (MainActivity) f.getActivity();
                    if (maReroll != null) {
                        f.playSound("sfx_dice_roll");
                        maReroll.triggerGlobalDiceRoll(1, rerollResults -> {
                            try { maReroll.hideGlobalDice(); } catch (Exception ignored) {}
                            processDiceResult(rerollResults);
                        }, false);
                    } else {
                        processDiceResult(new int[]{f.random.nextInt(6) + 1});
                    }
                    return;
                }
            }

            baseDamage = d1;

            // ══════════ LOOT: Face modifier (single die) ══════════
            if (f.isPlayerRolling && f.player != null) {
                // Long Sword (loot_04): +2 DMG if d1 is 4, 5 or 6
                if (f.player.hasEquipped("loot_04") && (d1 == 4 || d1 == 5 || d1 == 6)) {
                    baseDamage += 2;
                    f.appendLog("⚔️ Long Sword precision strike: +2 DMG! Total: " + baseDamage);
                }
                // Battle Axe (loot_60): if d1 is 1, set DMG to 6
                if (f.player.hasEquipped("loot_60") && d1 == 1) {
                    baseDamage = 6;
                    f.appendLog("🪓 Battle Axe critical reversal! DMG set to 6!");
                }
                // Olum's Slayer (loot_38): rolls of 5 or 6 → +3 DMG and +2 HP
                if (f.player.hasEquipped("loot_38") && (d1 == 5 || d1 == 6)) {
                    baseDamage += 3;
                    f.player.modifyHp(2);
                    f.appendLog("⚔️ Olum's Slayer empowered strike! +3 DMG and +2 HP! (rolled " + d1 + ")");
                    f.updatePlayerUI();
                }
            }

            f.appendLog("🎲 Dice: [" + d1 + "] → DMG: " + baseDamage);
        } else {
            int d1 = results.length > 0 ? results[0] : 0;
            int d2 = results.length > 1 ? results[1] : 0;

            // Consuming Mass (mon_07): primary weapon lost if two identical dice
            if (f.currentMonster != null && "mon_07".equals(f.currentMonster.id) && d1 == d2) {
                if (f.player.equipment != null && f.player.equipment.primaryHand != null) {
                    GameDataModels.Card destroyedWeapon = f.player.equipment.primaryHand;
                    f.player.equipment.primaryHand = null;
                    MainActivity ma = (MainActivity) f.getActivity();
                    if (ma != null) ma.moveItemToDiscard(destroyedWeapon);
                    f.appendLog("⚠️ Catastrophe! Consuming Mass devoured your primary weapon (" + destroyedWeapon.name + ")!");
                }
            }

            if (d1 == d2) {
                if (f.isPlayerRolling && f.player != null) {
                    // Whip (loot_45): deal 2 DMG to monster and auto-reroll 2 dice
                    if (f.player.hasEquipped("loot_45")) {
                        f.appendLog("🎲 Dice: [" + d1 + "] [" + d2 + "] → MISS!");
                        f.monsterCurrentHp -= 2;
                        if (f.monsterCurrentHp < 0) f.monsterCurrentHp = 0;
                        f.playTakeDamageAnim(f.imgMonster);
                        f.showFloatingDamage(f.imgMonster,2);
                        f.updateMonsterUI();
                        f.appendLog("🪢 Whip strikes for 2 damage and rerolls! Monster HP: "
                                + f.monsterCurrentHp + "/" + f.monsterMaxHp);
                        if (f.monsterCurrentHp <= 0) {
                            baseDamage = 0;
                            if (f.currentResultArray != null) f.currentResultArray[0] = baseDamage;
                            f.appendLog("🪢 Whip killed " + f.currentMonster.name + "!");
                            f.monsterTurnHelper.handleVictory();
                            return;
                        }
                        MainActivity maReroll = (MainActivity) f.getActivity();
                        if (maReroll != null) {
                            f.playSound("sfx_dice_roll");
                            maReroll.triggerGlobalDiceRoll(2, rerollResults -> {
                                try { maReroll.hideGlobalDice(); } catch (Exception ignored) {}
                                processDiceResult(rerollResults);
                            }, false);
                        } else {
                            processDiceResult(new int[]{f.random.nextInt(6) + 1, f.random.nextInt(6) + 1});
                        }
                        return;
                    }
                    // Grubrot's Fang (loot_56): miss becomes 5 DMG
                    if (f.player.hasEquipped("loot_56")) {
                        baseDamage = 5;
                        f.appendLog("🎲 Dice: [" + d1 + "] [" + d2 + "] → MISS!");
                        f.appendLog("🦷 Grubrot's Fang turns a miss into 5 damage!");
                    } else {
                        baseDamage = 0;
                        f.appendLog("🎲 Dice: [" + d1 + "] [" + d2 + "] → MISS!");
                    }
                } else {
                    baseDamage = 0;
                    f.appendLog("🎲 Dice: [" + d1 + "] [" + d2 + "] → MISS!");
                }
            } else {
                baseDamage = Math.abs(d1 - d2);
                f.appendLog("🎲 Dice: [" + d1 + "] [" + d2 + "] → Base DMG: " + baseDamage);
            }

            // ══════════ SKILL: Martial Arts (skill_18) — +1 DMG with 2 dice ══════════
            if (f.isPlayerRolling && f.player != null && f.player.hasSkill("skill_18")) {
                baseDamage += 1;
                f.appendLog("🥋 Martial Arts: +1 Damage! Total: " + baseDamage);
            }
        }

        // ══════════ LOOT: Punch Daggers (loot_78) — +2 DMG (1-die & 2-dice) ══════════
        if (f.isPlayerRolling && f.player != null && f.player.hasEquipped("loot_78")) {
            baseDamage += 2;
            f.appendLog("👊 Punch Daggers: +2 DMG! Total: " + baseDamage);
        }

        // ══════════ LOOT: Seer's Blade (loot_39) — +Blessing DMG, max +3 ══════════
        if (f.isPlayerRolling && f.player != null && f.player.hasEquipped("loot_39") && baseDamage > 0) {
            int seerBonus = Math.min(3, f.player.getBlessing());
            if (seerBonus > 0) {
                baseDamage += seerBonus;
                f.appendLog("🔮 Seer's Blade channels Blessing: +" + seerBonus + " DMG! Total: " + baseDamage);
            }
        }

        // ══════════ Additional weapon/loot damage bonuses (hit only) ══════════
        if (f.isPlayerRolling && f.player != null && baseDamage > 0) {
            String monWeakness = f.currentMonster != null && f.currentMonster.weakness != null
                    ? f.currentMonster.weakness.toLowerCase() : "";
            String monName = f.currentMonster != null && f.currentMonster.name != null
                    ? f.currentMonster.name.toLowerCase() : "";

            // loot_01 (Cinder Blade, Primary): +3 DMG vs Fire weakness
            if (f.player.hasEquipped("loot_01") && "fire".equals(monWeakness)) {
                baseDamage += 3;
                f.appendLog("🔥 Cinder Blade ignites! +3 DMG vs Fire weak enemy. Total: " + baseDamage);
            }

            // loot_02 (War Hammer, Two hand): +4 DMG vs Undead weakness
            if (f.player.hasEquipped("loot_02") && "undead".equals(monWeakness)) {
                baseDamage += 4;
                f.appendLog("🔨 War Hammer crushes the Undead! +4 DMG. Total: " + baseDamage);
            }

            // loot_10 (Ice Back, Primary): +3 DMG vs Ice weakness
            if (f.player.hasEquipped("loot_10") && "ice".equals(monWeakness)) {
                baseDamage += 3;
                f.appendLog("❄️ Ice Back shatters the foe! +3 DMG vs Ice weak enemy. Total: " + baseDamage);
            }

            // loot_31 (Madman's Helm, Head): +1 attack DMG
            if (f.player.hasEquipped("loot_31")) {
                baseDamage += 1;
                f.appendLog("🪖 Madman's Helm fuels rage: +1 DMG. Total: " + baseDamage);
            }

            // loot_42 (Talhoffer Buckler, Off hand): +1 attack DMG
            if (f.player.hasEquipped("loot_42")) {
                baseDamage += 1;
                f.appendLog("🛡️ Talhoffer Buckler riposte: +1 DMG. Total: " + baseDamage);
            }

            // loot_64 (Dwarven Blade, Primary): +4 DMG vs Goblins, Mimics, Undead, Orcs, Trolls
            if (f.player.hasEquipped("loot_64")) {
                boolean isDwarvenPrey = monName.contains("goblin") || monName.contains("mimic")
                        || monName.contains("undead") || monName.contains("orc")
                        || monName.contains("troll") ;
                if (isDwarvenPrey) {
                    baseDamage += 4;
                    f.appendLog("⚒️ Dwarven Blade strikes true! +4 DMG vs hated foe. Total: " + baseDamage);
                }
            }

            // loot_67 (Fire Tome, Accessory): +1 DMG vs Fire weakness
            if (f.player.hasItem("loot_67") && "fire".equals(monWeakness)) {
                baseDamage += 1;
                f.appendLog("📕 Fire Tome: +1 DMG vs Fire weak enemy. Total: " + baseDamage);
            }

            // loot_71 (Ice Tome, Accessory): +1 DMG vs Ice weakness
            if (f.player.hasItem("loot_71") && "ice".equals(monWeakness)) {
                baseDamage += 1;
                f.appendLog("📘 Ice Tome: +1 DMG vs Ice weak enemy. Total: " + baseDamage);
            }

            // loot_74 (Moon Dagger, Primary): +1 DMG for every 2 Poison the player has
            if (f.player.hasEquipped("loot_74")) {
                int moonBonus = f.player.getPoison() / 2;
                if (moonBonus > 0) {
                    baseDamage += moonBonus;
                    f.appendLog("🌙 Moon Dagger feeds on poison: +" + moonBonus + " DMG. Total: " + baseDamage);
                }
            }

            // loot_75 (Pilgrim's Staff, Two hand): +1 DMG for every 2 XP (max +3)
            if (f.player.hasEquipped("loot_75")) {
                int staffBonus = Math.min(3, f.player.getXp() / 2);
                if (staffBonus > 0) {
                    baseDamage += staffBonus;
                    f.appendLog("🪄 Pilgrim's Staff channels experience: +" + staffBonus + " DMG. Total: " + baseDamage);
                }
            }

            // loot_87 (Bloodletter, Two hand): +DMG equal to half dungeon level (rounded up)
            if (f.player.hasEquipped("loot_87")) {
                int bloodBonus = (int) Math.ceil(f.player.dungeonLevel / 2.0);
                if (bloodBonus > 0) {
                    baseDamage += bloodBonus;
                    f.appendLog("🩸 Bloodletter thirsts deeper: +" + bloodBonus + " DMG (Lv." + f.player.dungeonLevel + "). Total: " + baseDamage);
                }
            }

            // loot_36 (Morthal's Orb, Accessory): +2 DMG if player HP <= 5
            if (f.player.hasItem("loot_36") && f.player.getCurrentHp() <= 5) {
                baseDamage += 2;
                f.appendLog("🔮 Morthal's Orb glows with low-HP fury: +2 DMG! Total: " + baseDamage);
            }

            // environment_05 (The Plateaus): +2 DMG in Boss Fight
            {
                MainActivity envMa5 = (MainActivity) f.getActivity();
                if (envMa5 != null && envMa5.currentEnvironment != null
                        && "environment_05".equals(envMa5.currentEnvironment.id) && f.isBossFight) {
                    baseDamage += 2;
                    f.appendLog("🌍 The Plateaus empower you: +2 DMG (Boss Fight). Total: " + baseDamage);
                }
            }

            // loot_93: Heal 1 HP when dealing damage (baseDamage > 0)
            if (f.player.hasEquipped("loot_93")) {
                f.player.modifyHp(1);
                f.appendLog("💚 loot_93 life steal: +1 HP!");
                f.updatePlayerUI();
            }

            // ══════════ SKILL: Weapon Mastery (skill_13) — +1 DMG with two-hand weapon ══════════
            if (f.player.hasSkill("skill_13")) {
                boolean hasTwoHand = f.player.hasEquipped("loot_02") || f.player.hasEquipped("loot_03")
                        || f.player.hasEquipped("loot_19") || f.player.hasEquipped("loot_26")
                        || f.player.hasEquipped("loot_53") || f.player.hasEquipped("loot_55")
                        || f.player.hasEquipped("loot_56") || f.player.hasEquipped("loot_60")
                        || f.player.hasEquipped("loot_75") || f.player.hasEquipped("loot_78")
                        || f.player.hasEquipped("loot_79") || f.player.hasEquipped("loot_81")
                        || f.player.hasEquipped("loot_87");
                if (hasTwoHand) {
                    baseDamage += 1;
                    f.appendLog("🪓 Weapon Mastery (skill_13): +1 DMG with two-handed weapon! Total: " + baseDamage);
                }
            }

        }

        if (f.currentResultArray != null) {
            f.currentResultArray[0] = baseDamage;
        }

        f.setInteractionBlocked(false);

        if (f.isPlayerRolling) {
            f.showDiceResultDisplay(true, results, baseDamage);
            f.showDiceButtons(baseDamage);
        } else {
            acceptDiceResult();
        }
    }

    // ====================================================================
    // BOSS / MINIBOSS COUNTER-EFFECTS AFTER PLAYER DEALS DAMAGE
    // ====================================================================

    /**
     * Applies boss/miniboss reactive effects that trigger when the PLAYER deals damage.
     *
     * @param dmgDealt       Amount of damage the player dealt this attack (0 = miss).
     * @param isNormalAttack true  → standard energy-button attack (triggers Crystal Drake rebound)
     *                       false → skill / item attack (Crystal Drake rebound excluded)
     */
    void applyBossCounterEffectsAfterPlayerAttack(int dmgDealt, boolean isNormalAttack) {
        if (f.isCombatEnded || !f.isAdded() || f.player == null || f.currentMonster == null) return;

        // ══════════ BOSS: Crystal Drake (boss_04) ══════════
        // "Each time you deal damage to the Crystal Drake with a normal attack, you take 2 damage."
        if (isNormalAttack && "boss_04".equals(f.currentMonster.id) && dmgDealt > 0) {
            f.player.modifyHp(-2);
            f.appendLog("💎 Crystal Drake's shards rebound! You take 2 damage! HP: "
                    + f.player.getCurrentHp() + "/" + f.player.getMaxHp());
            if (f.isAdded() && f.getContext() != null)
                Toast.makeText(f.getContext(), "💎 Crystal Drake: -2 rebound damage!", Toast.LENGTH_SHORT).show();
            if (f.imgPlayer != null) {
                f.playTakeDamageAnim(f.imgPlayer);
                f.showFloatingDamage(f.imgPlayer, 2);
            }
            f.updatePlayerUI();
        }

        // ══════════ BOSS: Zogar (boss_10) ══════════
        // "If you deal more than 7 damage or less than 2 damage to Zogar, you take 1 damage."
        if ("boss_10".equals(f.currentMonster.id) && (dmgDealt < 2 || dmgDealt > 7)) {
            f.player.modifyHp(-1);
            String reason = dmgDealt > 7 ? "too much (" + dmgDealt + ")" : "too little (" + dmgDealt + ")";
            f.appendLog("🤖 Zogar punishes " + reason + " damage! You take 1 damage. HP: "
                    + f.player.getCurrentHp() + "/" + f.player.getMaxHp());
            if (f.isAdded() && f.getContext() != null)
                Toast.makeText(f.getContext(), "🤖 Zogar: Dealt " + dmgDealt + " — you take 1 damage!", Toast.LENGTH_SHORT).show();
            if (f.imgPlayer != null) {
                f.playTakeDamageAnim(f.imgPlayer);
                f.showFloatingDamage(f.imgPlayer, 1);
            }
            f.updatePlayerUI();
        }

        // ══════════ MINIBOSS: Abomination (miniboss_06) ══════════
        // "If you deal 2 or less damage to the Abomination, it heals 3 health."
        if ("miniboss_06".equals(f.currentMonster.id) && dmgDealt <= 2) {
            int healAmt = 3;
            f.monsterCurrentHp = Math.min(f.monsterMaxHp, f.monsterCurrentHp + healAmt);
            f.appendLog("👹 Abomination absorbs your weak blow (" + dmgDealt + " DMG) and heals "
                    + healAmt + " HP! HP: " + f.monsterCurrentHp + "/" + f.monsterMaxHp);
            if (f.isAdded() && f.getContext() != null)
                Toast.makeText(f.getContext(), "👹 Abomination heals " + healAmt + " HP!", Toast.LENGTH_SHORT).show();
            f.updateMonsterUI();
        }
    }

    void acceptDiceResult() {
        f.hideDiceButtons();
        f.hideDiceResultDisplay();
        if (f.currentOnCompleteCallback != null) {
            Runnable callback = f.currentOnCompleteCallback;
            f.currentOnCompleteCallback = null;
            f.currentResultArray = null;
            f.isPlayerRolling = false;
            callback.run();
        }
    }

    // ====================================================================
    // PLAYER ATTACK EXECUTION (abbreviated)
    // ====================================================================

    void executePlayerAttack(int energyCost, int diceCount) {
        if (f.isCombatEnded) return;

        if (energyCost > 0) {
            f.player.modifyEnergy(-energyCost);
            f.appendLog("⚡ Spend " + energyCost + " Energy (remaining " + f.player.getEnergy() + ")");
        }

        if (f.spiderWebDebuff) {
            f.spiderWebDebuff = false;
            f.appendLog("🕸️ You broke free from the spider web!");
        }

        f.hideActionButtons();
        f.updatePlayerUI();

        f.appendLog("🎲 You attack with " + diceCount + (diceCount == 1 ? " die..." : " dice..."));

        int[] result = new int[1];

        rollDice(diceCount, () -> {
            if (f.isCombatEnded || !f.isAdded()) return;

            if (result[0] == 0) {
                f.appendLog("❌ You MISSED!");
                // ════════════════════════════════════════════════════
                // Boss/MiniBoss counter-effects on miss (0 damage)
                // ════════════════════════════════════════════════════
                applyBossCounterEffectsAfterPlayerAttack(0, true);
                if (f.player.isGameOver()) {
                    f.monsterTurnHelper.handleGameOver();
                    return;
                }
                f.handler.postDelayed(() -> {
                    if (!f.isCombatEnded && f.isAdded()) {
                        f.showTurnAnnouncement("ENEMY TURN");
                        f.handler.postDelayed(() -> {
                            if (!f.isCombatEnded && f.isAdded()) f.monsterTurnHelper.monsterTurn(0);
                        }, CombatFragment.TURN_ANNOUNCE_DELAY);
                    }
                }, 800);
            } else {
                // HIT
                if (!f.hasPlayerAttacked) f.hasPlayerAttacked = true;

                int totalDmg = result[0];

                // Greedy Strike (loot_55): double damage when active
                if (f.isGreedyActive) {
                    totalDmg *= 2;
                    f.isGreedyActive = false;
                    f.appendLog("💰 Greedy Strike! Damage doubled: " + totalDmg);
                }

                // ═══ Ambush Bonus: First player damage +3 if ambush && isRevealed ═══
                int bonusAmmo = 0;
                if (!f.firstPlayerDamageDealt && "ambush".equalsIgnoreCase(f.doorType) && f.isRevealed) {
                    bonusAmmo = 3;
                    f.appendLog("⚔️ Ambush bonus: +3 DMG!");
                }
                f.firstPlayerDamageDealt = true;

                int dmgAfterBonus = totalDmg + bonusAmmo;

                // ═══ mon_40 (Grey Ooze): resists 1 damage from player attacks ═══
                if (f.currentMonster != null && "mon_40".equals(f.currentMonster.id) && dmgAfterBonus > 0) {
                    dmgAfterBonus -= 1;
                    f.appendLog("🟫 Grey Ooze resists 1 damage! (→ " + dmgAfterBonus + " DMG)");
                }
                // ═══ mon_21 (Fire Troll): cannot take more than 4 damage per round ═══
                if (f.currentMonster != null && "mon_21".equals(f.currentMonster.id) && dmgAfterBonus > 4) {
                    f.appendLog("🔥 Fire Troll's thick hide caps damage to 4! (" + dmgAfterBonus + " → 4)");
                    dmgAfterBonus = 4;
                }

                final int finalTotalDmg = dmgAfterBonus;

                f.attackAnimation(f.imgPlayer, f.imgMonster, true, () -> {
                    if (f.isCombatEnded || !f.isAdded()) return;
                    f.playSound("sfx_player_attack");

                    // ═══ mon_39 (Explosive Feeler): explodes if player deals ≤1 DMG ═══
                    if (f.currentMonster != null && "mon_39".equals(f.currentMonster.id) && finalTotalDmg <= 1) {
                        f.appendLog("💥 " + f.currentMonster.name + " EXPLODES in a deadly burst!");
                        try { f.playSound("sfx_explosion"); } catch (Exception ignored) {}
                        if (f.imgPlayer != null) {
                            f.playTakeDamageAnim(f.imgPlayer);
                            f.showFloatingDamage(f.imgPlayer, 6);
                        }
                        f.player.modifyHp(-6);
                        f.updatePlayerUI();
                        f.appendLog("💥 You take 6 DMG from the explosion!");
                        f.isCombatEnded = true;
                        f.stopCombatBGM();
                        if (f.deathCrossMonster != null) {
                            try { f.deathCrossMonster.playDeathAnimation(); } catch (Exception ignored) {}
                        }
                        MainActivity maExpl = (MainActivity) f.getActivity();
                        if (maExpl != null && f.currentMonster != null) maExpl.monsterDiscardDeck.add(f.currentMonster);
                        if (f.player.isGameOver()) {
                            f.handler.postDelayed(f.monsterTurnHelper::handleGameOver, 400);
                        } else {
                            f.handler.postDelayed(() -> {
                                if (f.isAdded()) {
                                    f.showTurnAnnouncement("💥 ENEMY EXPLODED!");
                                    f.getParentFragmentManager().setFragmentResult("door_resolved_key", new android.os.Bundle());
                                    GameMainFragment.popWithDoorTransition(f);
                                }
                            }, 400);
                        }
                        return;
                    }

                    f.monsterHpBeforeLastHit = f.monsterCurrentHp;
                    f.monsterCurrentHp -= finalTotalDmg;
                    f.playTakeDamageAnim(f.imgMonster);
                    f.showFloatingDamage(f.imgMonster, finalTotalDmg);
                    f.appendLog("💥 You dealt " + finalTotalDmg + " DMG! "
                            + f.currentMonster.name + " HP: "
                            + Math.max(0, f.monsterCurrentHp) + "/" + f.monsterMaxHp);
                    f.updateMonsterUI();

                    // ═══ mon_18 (Embermander): take 1 damage when dealing damage ═══
                    if (f.currentMonster != null && "mon_18".equals(f.currentMonster.id) && finalTotalDmg > 0) {
                        f.player.modifyHp(-1);
                        f.appendLog("🔥 Embermander's fiery body burns you! -1 HP.");
                        if (f.imgPlayer != null) {
                            f.playTakeDamageAnim(f.imgPlayer);
                            f.showFloatingDamage(f.imgPlayer, 1);
                        }
                        f.updatePlayerUI();
                    }
                    // ═══ mon_24 (Fungal Horror): take 1 poison when attacking with 1 die ═══
                    if (f.currentMonster != null && "mon_24".equals(f.currentMonster.id) && diceCount == 1 && finalTotalDmg > 0) {
                        f.player.modifyPoison(1);
                        f.appendLog("🍄 Fungal Horror's spores infect you! +1 Poison (1-die attack).");
                        f.updatePlayerUI();
                    }

                    // ════════════════════════════════════════════════════
                    // Boss/MiniBoss counter-effects on normal attack hit
                    // ════════════════════════════════════════════════════
                    applyBossCounterEffectsAfterPlayerAttack(finalTotalDmg, true);

                    if (f.player.isGameOver()) {
                        f.monsterTurnHelper.handleGameOver();
                    } else if (f.monsterCurrentHp <= 0) {
                        f.monsterTurnHelper.handleVictory();
                    } else {
                        f.handler.postDelayed(() -> {
                            if (!f.isCombatEnded && f.isAdded()) {
                                f.showTurnAnnouncement("ENEMY TURN");
                                f.handler.postDelayed(() -> {
                                    if (!f.isCombatEnded && f.isAdded()) f.monsterTurnHelper.monsterTurn(0);
                                }, CombatFragment.TURN_ANNOUNCE_DELAY);
                            }
                        }, 800);
                    }
                });
            }
        }, result, true);
    }

    // ====================================================================
    // SHADOW & PARRY
    // ====================================================================

    void performShadowStrike(Runnable onComplete) {
        int roll = f.random.nextInt(2) + 1;
        f.appendLog("🗡️ Shadow pre-emptive strike! Dealing " + roll + " damage before the enemy attacks.");

        f.attackAnimation(f.imgPlayer, f.imgMonster, true, () -> {
            if (f.isCombatEnded || !f.isAdded()) return;
            f.playSound("sfx_player_attack");

            f.monsterCurrentHp -= roll;
            if (f.monsterCurrentHp < 0) f.monsterCurrentHp = 0;

            f.playTakeDamageAnim(f.imgMonster);
            f.showFloatingDamage(f.imgMonster, roll);
            f.appendLog("🗡️ Pre-emptive strike deals " + roll + " DMG! " + f.currentMonster.name + " HP: " + f.monsterCurrentHp + "/" + f.monsterMaxHp);
            f.updateMonsterUI();

            if (f.monsterCurrentHp <= 0) {
                f.appendLog("🗡️ Pre-emptive strike killed " + f.currentMonster.name + " before it could attack!");
                f.handler.postDelayed(f.monsterTurnHelper::handleVictory, 600);
            } else {
                f.handler.postDelayed(() -> {
                    if (!f.isCombatEnded && f.isAdded()) {
                        onComplete.run();
                    }
                }, 600);
            }
        });
    }

    void showParryDialog(int bonusDamage, Runnable onProceedNormally) {
        if (!f.isAdded()) {
            onProceedNormally.run();
            return;
        }

        String weaponName = f.player.equipment.primaryHand.name;

        GameDialogHelper.showConfirmDialog(f.requireContext(), "Parry",
                "Attempt to Parry the Initial Damage with your " + weaponName + "?\n\n"
                        + "Roll 1d6:\n"
                        + "• 1: Parry fails! Weapon breaks!\n"
                        + "• 2-4: Parry fails. Normal damage.\n"
                        + "• 5-6: PERFECT PARRY! Damage blocked.",
                "Yes (Parry)", "No (Take Hit)",
                () -> {
                    int roll = f.random.nextInt(6) + 1;
                    f.appendLog("⚔️ Parry attempt with " + weaponName + "... Rolled: " + roll);

                    if (roll >= 5) {
                        f.appendLog("🛡️ PERFECT PARRY! Initial damage blocked.");
                        Toast.makeText(f.requireContext(), "🛡️ PERFECT PARRY! (Rolled " + roll + ")", Toast.LENGTH_SHORT).show();
                        f.hasEnemyAttacked = true;
                        f.scheduleNextTurn(CombatFragment.TURN_ANNOUNCE_DELAY, "YOUR TURN", f::startPlayerTurn);
                    } else if (roll <= 1) {
                        GameDataModels.Card brokenWeapon = f.player.equipment.primaryHand;
                        f.player.equipment.primaryHand = null;
                        if (f.player.equipment.offHand == brokenWeapon) {
                            f.player.equipment.offHand = null;
                        }
                        f.appendLog("⚔️ Parry failed! Weapon broken! (" + brokenWeapon.name + " destroyed)");
                        Toast.makeText(f.requireContext(), "⚔️ Parry failed! Weapon broken! (Rolled " + roll + ")", Toast.LENGTH_SHORT).show();
                        MainActivity ma = (MainActivity) f.getActivity();
                        if (ma != null) ma.moveItemToDiscard(brokenWeapon);
                        onProceedNormally.run();
                    } else {
                        f.appendLog("⚔️ Parry failed! The blow lands normally.");
                        Toast.makeText(f.requireContext(), "⚔️ Parry failed! (Rolled " + roll + ")", Toast.LENGTH_SHORT).show();
                        onProceedNormally.run();
                    }
                },
                () -> onProceedNormally.run()
        );
    }
}



