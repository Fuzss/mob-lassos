package fuzs.moblassos.neoforge.init;

import fuzs.moblassos.common.MobLassos;
import fuzs.moblassos.common.init.ModRegistry;
import fuzs.moblassos.common.world.item.LassoType;
import fuzs.moblassos.neoforge.world.item.NeoForgeLassoItem;
import fuzs.puzzleslib.common.api.init.v4.registrar.RegistryManager;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;

public class NeoForgeModRegistry {
    static final RegistryManager REGISTRIES = RegistryManager.from(MobLassos.MOD_ID);
    public static final Holder.Reference<Item> GOLDEN_LASSO_ITEM = REGISTRIES.registerItem("golden_lasso",
            (Item.Properties properties) -> new NeoForgeLassoItem(properties, LassoType.GOLDEN),
            ModRegistry::lassoProperties);
    public static final Holder.Reference<Item> AQUATIC_LASSO_ITEM = REGISTRIES.registerItem("aqua_lasso",
            (Item.Properties properties) -> new NeoForgeLassoItem(properties, LassoType.AQUATIC),
            ModRegistry::lassoProperties);
    public static final Holder.Reference<Item> DIAMOND_LASSO_ITEM = REGISTRIES.registerItem("diamond_lasso",
            (Item.Properties properties) -> new NeoForgeLassoItem(properties, LassoType.DIAMOND),
            ModRegistry::lassoProperties);
    public static final Holder.Reference<Item> EMERALD_LASSO_ITEM = REGISTRIES.registerItem("emerald_lasso",
            (Item.Properties properties) -> new NeoForgeLassoItem(properties, LassoType.EMERALD),
            ModRegistry::lassoProperties);
    public static final Holder.Reference<Item> HOSTILE_LASSO_ITEM = REGISTRIES.registerItem("hostile_lasso",
            (Item.Properties properties) -> new NeoForgeLassoItem(properties, LassoType.HOSTILE),
            ModRegistry::lassoProperties);
    public static final Holder.Reference<Item> CREATIVE_LASSO_ITEM = REGISTRIES.registerItem("creative_lasso",
            (Item.Properties properties) -> new NeoForgeLassoItem(properties, LassoType.CREATIVE),
            ModRegistry::creativeLassoProperties);

    public static void bootstrap() {
        // NO-OP
    }
}
