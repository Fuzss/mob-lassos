package fuzs.moblassos.common.data.tags;

import fuzs.moblassos.common.init.ModRegistry;
import fuzs.moblassos.common.init.ModTags;
import fuzs.puzzleslib.common.api.data.v3.core.DataProviderContext;
import fuzs.puzzleslib.common.api.data.v3.tags.AbstractTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;

public class ModItemTagsProvider extends AbstractTagsProvider<Item> {

    public ModItemTagsProvider(DataProviderContext context) {
        super(Registries.ITEM, context);
    }

    @Override
    public void addTags(HolderLookup.Provider provider) {
        this.tag(ModTags.Items.LASSOS_ITEM_TAG)
                .add(ModRegistry.GOLDEN_LASSO_ITEM,
                        ModRegistry.AQUATIC_LASSO_ITEM,
                        ModRegistry.DIAMOND_LASSO_ITEM,
                        ModRegistry.EMERALD_LASSO_ITEM,
                        ModRegistry.HOSTILE_LASSO_ITEM,
                        ModRegistry.CREATIVE_LASSO_ITEM);
        this.tag(ModTags.Items.LASSO_ENCHANTABLE_ITEM_TAG).addTag(ModTags.Items.LASSOS_ITEM_TAG);
    }
}
