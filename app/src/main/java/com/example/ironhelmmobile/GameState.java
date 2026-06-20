package com.example.ironhelmmobile;

import java.util.ArrayList;
import java.util.List;

/**
 * GameState - POJO lưu trữ toàn bộ trạng thái ván đấu
 * Dùng để serialize/deserialize qua Gson khi Save/Load game
 */
public class GameState {

    // ============ Player ============
    public Player currentPlayer;

    // ============ Door Decks ============
    public List<GameDataModels.DoorData> doorDrawDeck = new ArrayList<>();
    public List<GameDataModels.DoorData> doorDiscardDeck = new ArrayList<>();

    // ============ Monster Decks ============
    public List<GameDataModels.MonsterData> monsterDrawDeck = new ArrayList<>();
    public List<GameDataModels.MonsterData> monsterDiscardDeck = new ArrayList<>();

    // ============ Loot Decks ============
    public List<GameDataModels.LootData> lootDrawDeck = new ArrayList<>();
    public List<GameDataModels.LootData> lootDiscardDeck = new ArrayList<>();

    // ============ Skill Decks ============
    public List<GameDataModels.SkillData> skillDrawDeck = new ArrayList<>();
    public List<GameDataModels.SkillData> skillDiscardDeck = new ArrayList<>();

    // ============ Potion Decks ============
    public List<GameDataModels.PotionData> potionDrawDeck = new ArrayList<>();
    public List<GameDataModels.PotionData> potionDiscardDeck = new ArrayList<>();

    // ============ Plot Decks ============
    public List<GameDataModels.PlotData> plotDrawDeck = new ArrayList<>();
    public List<GameDataModels.PlotData> plotDiscardDeck = new ArrayList<>();

    // ============ Boss Decks ============
    public List<GameDataModels.BossData> bossDrawDeck = new ArrayList<>();
    public List<GameDataModels.BossData> bossDiscardDeck = new ArrayList<>();

    // ============ Mini-Boss Decks ============
    public List<GameDataModels.MonsterData> minibossDrawDeck = new ArrayList<>();
    public List<GameDataModels.MonsterData> minibossDiscardDeck = new ArrayList<>();


    // ============ Environment Decks ============
    public List<GameDataModels.EnvironmentData> environmentDrawDeck = new ArrayList<>();
    public List<GameDataModels.EnvironmentData> environmentDiscardDeck = new ArrayList<>();

    // ============ Cờ bật/tắt hệ thống Môi trường ============
    public boolean useEnvironmentSystem = true;
}

