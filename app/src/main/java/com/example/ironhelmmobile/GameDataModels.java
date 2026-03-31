package com.example.ironhelmmobile;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class GameDataModels {

    // ============ CLASS CHA CHUNG CHO TẤT CẢ CARD ============
    public static abstract class Card {
        @SerializedName("id")
        public String id;

        @SerializedName("name")
        public String name;

        @SerializedName("image_name")
        public String imageName;
    }

    public static class GameData {
        @SerializedName("characters")
        public List<CharacterData> characters;

        @SerializedName("monsters")
        public List<MonsterData> monsters;

        @SerializedName("doors")
        public List<DoorData> doors;

        @SerializedName("trappings")
        public List<TrappingData> trappings;

        @SerializedName("loots")
        public List<LootData> loots;

        @SerializedName("skills")
        public List<SkillData> skills;

        @SerializedName("potions")
        public List<PotionData> potions;

        @SerializedName("plots")
        public List<PlotData> plots;

        @SerializedName("bosses")
        public List<BossData> bosses;
    }

    public static class CharacterData extends Card {
        // ...existing code...
        // (id, name, imageName được kế thừa từ Card)

        @SerializedName("hp")
        public int hp;

        @SerializedName("energy")
        public int energy;

        @SerializedName("ration")
        public int ration;

        @SerializedName("gold")
        public int gold;

        @SerializedName("trappings")
        public List<String> trappings;

        @SerializedName("skills")
        public List<String> skills;

        @SerializedName("weight_max")
        public int weightMax;
    }

    public static class MonsterData extends Card {
        // ...existing code...
        // (id, name, imageName được kế thừa từ Card)

        @SerializedName("hp")
        public int hp;

        @SerializedName("base_damage")
        public int baseDamage;

        @SerializedName("reward_type")
        public int rewardType;

        @SerializedName("loot_gold")
        public int lootGold;

        @SerializedName("exp")
        public int exp;

        @SerializedName("weakness")
        public String weakness;
    }

    public static class DoorData extends Card {
        // ...existing code...
        // (id, name, imageName được kế thừa từ Card)

        @SerializedName("eff_1")
        public String eff1;

        @SerializedName("eff_2")
        public String eff2;
    }

    public static class TrappingData extends Card {
        // ...existing code...
        // (id, name, imageName được kế thừa từ Card)

        @SerializedName("eff_1")
        public String eff1;

        @SerializedName("slot")
        public String slot;

        @SerializedName("price")
        public int price;

        @SerializedName("weight")
        public int weight;
    }

    public static class LootData extends Card {
        // ...existing code...
        // (id, name, imageName được kế thừa từ Card)

        @SerializedName("eff_1")
        public String eff1;

        @SerializedName("slot")
        public String slot;

        @SerializedName("price")
        public int price;

        @SerializedName("weight")
        public int weight;
    }

    public static class SkillData extends Card {
        // ...existing code...
        // (id, name, imageName được kế thừa từ Card)

        @SerializedName("eff_1")
        public String eff1;
    }

    public static class PotionData extends Card {
        // ...existing code...
        // (id, name, imageName được kế thừa từ Card)

        @SerializedName("eff_1")
        public String eff1;

        @SerializedName("slot")
        public String slot;

        @SerializedName("price")
        public int price;

        @SerializedName("weight")
        public int weight;
    }

    public static class PlotData extends Card {
        // ...existing code...
        // (id, name, imageName được kế thừa từ Card)

        @SerializedName("description")
        public String description;

        @SerializedName("doom")
        public int doom;
    }

    // ============ BOSS DATA (tách riêng khỏi Monster) ============
    public static class BossData extends Card {
        // (id, name, imageName được kế thừa từ Card)

        @SerializedName("hp")
        public int hp;

        @SerializedName("base_damage")
        public int baseDamage;

        @SerializedName("reward_type")
        public int rewardType;

        @SerializedName("loot_gold")
        public int lootGold;

        @SerializedName("exp")
        public int exp;

        @SerializedName("weakness")
        public String weakness;
    }
}






