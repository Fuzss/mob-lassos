package fuzs.moblassos.common.init;

import fuzs.moblassos.common.MobLassos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

public class ModTags {
    public static class Items {
        public static final TagKey<Item> LASSO_ENCHANTABLE_ITEM_TAG = register("enchantable/lasso");
        public static final TagKey<Item> LASSOS_ITEM_TAG = register("lassos");

        private static TagKey<Item> register(String name) {
            return TagKey.create(Registries.ITEM, MobLassos.id(name));
        }
    }

    public static class EntityTypes {
        public static final TagKey<EntityType<?>> CAPTURED_BY_GOLDEN_LASSO_ENTITY_TYPE_TAG = register(
                "captured_by_golden_lasso");
        public static final TagKey<EntityType<?>> NOT_CAPTURED_BY_GOLDEN_LASSO_ENTITY_TYPE_TAG = register(
                "not_captured_by_golden_lasso");
        public static final TagKey<EntityType<?>> CAPTURED_BY_AQUATIC_LASSO_ENTITY_TYPE_TAG = register(
                "captured_by_aqua_lasso");
        public static final TagKey<EntityType<?>> NOT_CAPTURED_BY_AQUATIC_LASSO_ENTITY_TYPE_TAG = register(
                "not_captured_by_aqua_lasso");
        public static final TagKey<EntityType<?>> CAPTURED_BY_DIAMOND_LASSO_ENTITY_TYPE_TAG = register(
                "captured_by_diamond_lasso");
        public static final TagKey<EntityType<?>> NOT_CAPTURED_BY_DIAMOND_LASSO_ENTITY_TYPE_TAG = register(
                "not_captured_by_diamond_lasso");
        public static final TagKey<EntityType<?>> CAPTURED_BY_EMERALD_LASSO_ENTITY_TYPE_TAG = register(
                "captured_by_emerald_lasso");
        public static final TagKey<EntityType<?>> NOT_CAPTURED_BY_EMERALD_LASSO_ENTITY_TYPE_TAG = register(
                "not_captured_by_emerald_lasso");
        public static final TagKey<EntityType<?>> CAPTURED_BY_HOSTILE_LASSO_ENTITY_TYPE_TAG = register(
                "captured_by_hostile_lasso");
        public static final TagKey<EntityType<?>> NOT_CAPTURED_BY_HOSTILE_LASSO_ENTITY_TYPE_TAG = register(
                "not_captured_by_hostile_lasso");
        public static final TagKey<EntityType<?>> NOT_CAPTURED_BY_CREATIVE_LASSO_ENTITY_TYPE_TAG = register(
                "not_captured_by_creative_lasso");

        private static TagKey<EntityType<?>> register(String name) {
            return TagKey.create(Registries.ENTITY_TYPE, MobLassos.id(name));
        }
    }
}
