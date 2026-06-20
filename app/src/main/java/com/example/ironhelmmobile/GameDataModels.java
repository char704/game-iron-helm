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

        /**
         * Lấy cân nặng của card. Mặc định = 0 (SkillData, DoorData...).
         * Các class con có thuộc tính weight riêng sẽ override hàm này.
         */
        public int getWeight() {
            return 0;
        }

        /**
         * Lấy slot trang bị đã chuẩn hóa (lowercase, gạch dưới).
         * Chuyển từ JSON ("Head","Body","Primary hand","Off hand","Two hand","Accessories")
         * sang mã nội bộ ("head","body","primary_hand","off_hand","two_hand","accessories").
         * @return slot đã chuẩn hóa, hoặc null nếu card không có slot
         */
        public String getEquipSlot() {
            String raw = null;
            if (this instanceof LootData) raw = ((LootData) this).slot;
            else if (this instanceof PotionData) raw = ((PotionData) this).slot;
            if (raw == null) return null;
            return raw.trim().toLowerCase().replace(" ", "_");
        }
    }

    public static class GameData {
        @SerializedName("characters")
        public List<CharacterData> characters;

        @SerializedName("monsters")
        public List<MonsterData> monsters;

        @SerializedName("doors")
        public List<DoorData> doors;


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

        @SerializedName("mini_bosses")
        public List<MonsterData> mini_bosses;


        @SerializedName("Environments")
        public List<EnvironmentData> environments;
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

        @SerializedName("starting_items")
        public List<String> startingItems;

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

        @SerializedName("eff_1")
        public String eff1;
    }

    public static class DoorData extends Card {
        // ...existing code...
        // (id, name, imageName được kế thừa từ Card)

        @SerializedName("eff_1")
        public String eff1;

        @SerializedName("eff_2")
        public String eff2;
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

        @Override
        public int getWeight() {
            return weight;
        }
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

        @Override
        public int getWeight() {
            return weight;
        }
    }

    public static class PlotData extends Card {
        // (id, name, imageName được kế thừa từ Card)

        @SerializedName("description")
        public String description;

        @SerializedName("curse")
        public int curse;

        @SerializedName("bt1text")
        public String bt1text;

        @SerializedName("bt1cont")
        public String bt1cont;

        @SerializedName("bt2text")
        public String bt2text;

        @SerializedName("bt2cont")
        public String bt2cont;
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

        @SerializedName("eff_1")
        public String eff1;
    }

    // ============ ENVIRONMENT DATA ============
    public static class EnvironmentData {
        @SerializedName("id")
        public String id;

        @SerializedName("name")
        public String name;

        @SerializedName("image_name")
        public String imageName;

        @SerializedName("description")
        public String description;

        @SerializedName("bad effect")
        public String badEffect;

        @SerializedName("good effect")
        public String goodEffect;
    }
}






