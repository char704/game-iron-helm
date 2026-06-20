package com.example.ironhelmmobile;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;

import java.lang.reflect.Type;

/**
 * GsonHelper - Cung cấp instance Gson đã được cấu hình
 * để xử lý đúng các class kế thừa Card (polymorphism)
 *
 * Vấn đề: Player.inventory là List<Card> chứa nhiều kiểu con (LootData, SkillData, PotionData...)
 * Gson mặc định KHÔNG biết kiểu con khi deserialize abstract class.
 * => Cần thêm trường "_card_type" vào JSON để phân biệt.
 */
public class GsonHelper {

    private static final String CARD_TYPE_FIELD = "_card_type";

    private static Gson configuredGson;

    /**
     * Lấy instance Gson đã được cấu hình với CardAdapter
     * Dùng Singleton pattern để tránh tạo lại nhiều lần
     */
    public static Gson getGson() {
        if (configuredGson == null) {
            configuredGson = new GsonBuilder()
                    .registerTypeHierarchyAdapter(GameDataModels.Card.class, new CardAdapter())
                    .create();
        }
        return configuredGson;
    }

    /**
     * CardAdapter - Custom serializer/deserializer cho class cha Card
     * Khi serialize: Thêm trường "_card_type" = tên class con (ví dụ: "LootData")
     * Khi deserialize: Đọc "_card_type" để biết cần tạo đúng kiểu con nào
     */
    private static class CardAdapter implements JsonSerializer<GameDataModels.Card>,
            JsonDeserializer<GameDataModels.Card> {

        // Gson riêng KHÔNG có adapter (tránh đệ quy vô hạn)
        private final Gson rawGson = new Gson();

        @Override
        public JsonElement serialize(GameDataModels.Card src, Type typeOfSrc,
                                     JsonSerializationContext context) {
            // Serialize bằng Gson thường (không qua adapter) để lấy tất cả field
            JsonObject json = rawGson.toJsonTree(src, src.getClass()).getAsJsonObject();
            // Thêm trường phân biệt kiểu
            json.addProperty(CARD_TYPE_FIELD, src.getClass().getSimpleName());
            return json;
        }

        @Override
        public GameDataModels.Card deserialize(JsonElement json, Type typeOfT,
                                                JsonDeserializationContext context) throws JsonParseException {
            JsonObject obj = json.getAsJsonObject();

            // Đọc trường phân biệt kiểu
            if (!obj.has(CARD_TYPE_FIELD)) {
                throw new JsonParseException("Thiếu trường '" + CARD_TYPE_FIELD + "' trong JSON Card");
            }
            String typeName = obj.get(CARD_TYPE_FIELD).getAsString();

            // Map tên class sang kiểu cụ thể
            switch (typeName) {
                case "TrappingData": // backward compat: old saves had TrappingData
                case "LootData":
                    return rawGson.fromJson(json, GameDataModels.LootData.class);
                case "SkillData":
                    return rawGson.fromJson(json, GameDataModels.SkillData.class);
                case "PotionData":
                    return rawGson.fromJson(json, GameDataModels.PotionData.class);
                case "PlotData":
                    return rawGson.fromJson(json, GameDataModels.PlotData.class);
                case "MonsterData":
                    return rawGson.fromJson(json, GameDataModels.MonsterData.class);
                case "DoorData":
                    return rawGson.fromJson(json, GameDataModels.DoorData.class);
                case "CharacterData":
                    return rawGson.fromJson(json, GameDataModels.CharacterData.class);
                case "BossData":
                    return rawGson.fromJson(json, GameDataModels.BossData.class);
                default:
                    throw new JsonParseException("Không nhận dạng được kiểu Card: " + typeName);
            }
        }
    }
}

