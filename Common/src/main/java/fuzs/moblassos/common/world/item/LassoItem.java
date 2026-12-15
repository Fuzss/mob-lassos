package fuzs.moblassos.common.world.item;

import fuzs.moblassos.common.MobLassos;
import fuzs.moblassos.common.config.ServerConfig;
import fuzs.moblassos.common.init.ModEnchantments;
import fuzs.moblassos.common.init.ModRegistry;
import fuzs.puzzleslib.common.api.event.v1.core.EventResultHolder;
import fuzs.puzzleslib.common.api.item.v2.EnchantingHelper;
import fuzs.puzzleslib.common.api.util.v1.CommonHelper;
import fuzs.puzzleslib.common.api.util.v1.ValueSerializationHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class LassoItem extends Item {
    public static final String KEY_REMAINING_TIME_IN_SECONDS = "item.moblassos.lasso.remaining";
    private static final int BAR_COLOR = ARGB.colorFromFloat(1.0F, 0.4F, 0.4F, 1.0F);
    private static final Set<String> PRESERVED_ENTITY_TAGS = Set.of("drop_chances",
            "equipment",
            "CanPickUpLoot",
            "LeftHanded");
    private static final List<String> IGNORED_ENTITY_TAGS = Util.make(() -> {
        List<String> ignoredTags = new ArrayList<>(BeehiveBlockEntity.IGNORED_BEE_TAGS);
        ignoredTags.removeAll(PRESERVED_ENTITY_TAGS);
        return List.copyOf(ignoredTags);
    });

    private final LassoType type;

    public LassoItem(Properties properties, LassoType type) {
        super(properties);
        this.type = type;
    }

    public static EventResultHolder<InteractionResult> onEntityInteract(Player player, Level level, InteractionHand interactionHand, Entity entity, Vec3 hitVector) {
        // we do not override the item method, this is called by an event/callback instead to allow overriding interaction implemented on the entity which runs first and might prevent all this
        ItemStack itemInHand = player.getItemInHand(interactionHand);
        if (itemInHand.getItem() instanceof LassoItem item && entity instanceof Mob mob && entity.isAlive()) {
            if (level instanceof ServerLevel
                    && !itemInHand.has(ModRegistry.ENTITY_RELEASE_TIME_DATA_COMPONENT_TYPE.value())) {
                if (!item.hasOccupant(itemInHand) && item.type.canPlayerPickUp(player, mob)) {
                    item.storeOccupant(itemInHand, mob);
                    if (item.hasMaxHoldingTime(player)) {
                        itemInHand.set(ModRegistry.ENTITY_PICK_UP_TIME_DATA_COMPONENT_TYPE.value(),
                                level.getGameTime());
                    }
                }
            }

            return EventResultHolder.interrupt(InteractionResult.SUCCESS);
        } else {
            return EventResultHolder.pass();
        }
    }

    /**
     * @see BeehiveBlockEntity#addOccupant(Bee)
     */
    public void storeOccupant(ItemStack itemStack, Mob mob) {
        mob.stopRiding();
        mob.ejectPassengers();
        mob.dropLeash();
        TypedEntityData<EntityType<?>> entityData = entityDataOf(mob);
        itemStack.set(DataComponents.ENTITY_DATA, entityData);
        if (mob.hasCustomName()) {
            itemStack.set(DataComponents.CUSTOM_NAME, mob.getCustomName());
        }

        mob.playSound(ModRegistry.LASSO_PICK_UP_SOUND_EVENT.value());
        mob.discard();
    }

    /**
     * @see BeehiveBlockEntity.Occupant#of(Entity)
     */
    public static TypedEntityData<EntityType<?>> entityDataOf(Entity entity) {
        CompoundTag entityTag = ValueSerializationHelper.save(entity.problemPath(),
                entity.registryAccess(),
                (ValueOutput output) -> {
                    entity.save(output);
                    IGNORED_ENTITY_TAGS.forEach(output::discard);
                });
        return TypedEntityData.of(entity.getType(), entityTag);
    }

    public boolean hasOccupant(ItemStack itemStack) {
        return itemStack.has(DataComponents.ENTITY_DATA);
    }

    @Nullable
    public EntityType<?> getStoredEntityType(ItemStack itemStack) {
        if (itemStack.has(DataComponents.ENTITY_DATA)) {
            return itemStack.get(DataComponents.ENTITY_DATA).type();
        } else {
            return null;
        }
    }

    public Component getDescriptionComponent() {
        return Component.translatable(this.getDescriptionId() + ".desc").withStyle(ChatFormatting.GOLD);
    }

    /**
     * @see net.minecraft.world.item.SpawnEggItem#useOn(UseOnContext)
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        ItemStack itemInHand = context.getItemInHand();
        if (this.hasOccupant(itemInHand)) {
            if (context.getLevel() instanceof ServerLevel serverLevel) {
                Player player = context.getPlayer();
                BlockPos blockPos = this.getReleasePosition(context);
                this.releaseContents(player, serverLevel, itemInHand, blockPos);
                this.tryConvertPickUpTime(serverLevel, itemInHand, player);
                player.awardStat(Stats.ITEM_USED.get(this));
            }

            return InteractionResult.SUCCESS;
        } else {
            return InteractionResult.PASS;
        }
    }

    private BlockPos getReleasePosition(UseOnContext context) {
        BlockPos blockPos = context.getClickedPos();
        BlockState blockState = context.getLevel().getBlockState(blockPos);
        if (blockState.getCollisionShape(context.getLevel(), blockPos).isEmpty()) {
            return blockPos;
        } else {
            return blockPos.relative(context.getClickedFace());
        }
    }

    /**
     * @see net.minecraft.world.item.SpawnEggItem#use(Level, Player, InteractionHand)
     */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand interactionHand) {
        ItemStack itemInHand = player.getItemInHand(interactionHand);
        BlockHitResult hitResult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.SOURCE_ONLY);
        if (hitResult.getType() != HitResult.Type.BLOCK) {
            return InteractionResult.PASS;
        }

        if (!this.hasOccupant(itemInHand)) {
            return InteractionResult.FAIL;
        }

        if (level instanceof ServerLevel serverLevel) {
            BlockPos blockPos = hitResult.getBlockPos();
            if (!(level.getBlockState(blockPos).getBlock() instanceof LiquidBlock)) {
                return InteractionResult.PASS;
            }

            if (level.mayInteract(player, blockPos) && player.mayUseItemAt(blockPos,
                    hitResult.getDirection(),
                    itemInHand)) {
                this.releaseContents(player, serverLevel, itemInHand, blockPos);
                this.tryConvertPickUpTime(serverLevel, itemInHand, player);
                player.awardStat(Stats.ITEM_USED.get(this));
                return InteractionResult.SUCCESS;
            } else {
                return InteractionResult.FAIL;
            }
        } else {
            return InteractionResult.SUCCESS;
        }
    }

    private void releaseContents(@Nullable Entity carrierEntity, ServerLevel serverLevel, ItemStack itemStack, BlockPos blockPos) {
        if (itemStack.has(DataComponents.ENTITY_DATA)) {
            EntityType<?> entityType = itemStack.get(DataComponents.ENTITY_DATA).type();
            Entity entity = entityType.create(serverLevel,
                    EntityType.createDefaultStackConfig(serverLevel, itemStack, null),
                    blockPos,
                    EntitySpawnReason.BUCKET,
                    true,
                    false);
            if (entity != null) {
                serverLevel.addFreshEntity(entity);
                serverLevel.gameEvent(carrierEntity, GameEvent.ENTITY_PLACE, blockPos);
                entity.playSound(ModRegistry.LASSO_RELEASE_SOUND_EVENT.value());
            }
        }

        itemStack.remove(DataComponents.ENTITY_DATA);
        itemStack.remove(DataComponents.CUSTOM_NAME);
    }

    private void tryConvertPickUpTime(ServerLevel serverLevel, ItemStack itemStack, Entity entity) {
        if (itemStack.has(ModRegistry.ENTITY_PICK_UP_TIME_DATA_COMPONENT_TYPE.value())) {
            long pickUpTime = itemStack.get(ModRegistry.ENTITY_PICK_UP_TIME_DATA_COMPONENT_TYPE.value());
            itemStack.remove(ModRegistry.ENTITY_PICK_UP_TIME_DATA_COMPONENT_TYPE.value());
            if (this.hasMaxHoldingTime(entity)) {
                long currentHoldingTime = serverLevel.getGameTime() - pickUpTime;
                long releaseTime = serverLevel.getGameTime()
                        + Math.min(0, currentHoldingTime - this.getMaxHoldingTime(serverLevel, itemStack)) / 5;
                itemStack.set(ModRegistry.ENTITY_RELEASE_TIME_DATA_COMPONENT_TYPE.value(), releaseTime);
            }
        }
    }

    private boolean hasMaxHoldingTime(Entity entity) {
        return this.type.hasMaxHoldingTime() && (!(entity instanceof Player player)
                || !player.getAbilities().instabuild);
    }

    @Override
    public void inventoryTick(ItemStack itemStack, ServerLevel serverLevel, Entity entity, @Nullable EquipmentSlot equipmentSlot) {
        if (this.type == LassoType.HOSTILE && this.hasOccupant(itemStack)) {
            int hostileDamageRate = MobLassos.CONFIG.get(ServerConfig.class).hostileLasso.hostileDamageRate;
            if (hostileDamageRate != -1 && serverLevel.getGameTime() % (hostileDamageRate * 20L) == 0) {
                entity.hurtServer(serverLevel, serverLevel.damageSources().magic(), 1.0F);
            }
        }

        if (itemStack.has(ModRegistry.ENTITY_PICK_UP_TIME_DATA_COMPONENT_TYPE.value())) {
            int maxHoldingTime = this.getMaxHoldingTime(serverLevel, itemStack);
            long currentHoldingTime = this.getCurrentHoldingTime(serverLevel,
                    itemStack,
                    ModRegistry.ENTITY_PICK_UP_TIME_DATA_COMPONENT_TYPE.value(),
                    maxHoldingTime);
            if (currentHoldingTime >= maxHoldingTime) {
                this.releaseContents(entity, serverLevel, itemStack, entity.blockPosition());
                this.tryConvertPickUpTime(serverLevel, itemStack, entity);
            }
        }

        if (itemStack.has(ModRegistry.ENTITY_RELEASE_TIME_DATA_COMPONENT_TYPE.value())) {
            int maxHoldingTime = this.getMaxHoldingTime(serverLevel, itemStack) / 5;
            long currentHoldingTime = this.getCurrentHoldingTime(serverLevel,
                    itemStack,
                    ModRegistry.ENTITY_RELEASE_TIME_DATA_COMPONENT_TYPE.value(),
                    maxHoldingTime);
            if (currentHoldingTime >= maxHoldingTime) {
                itemStack.remove(ModRegistry.ENTITY_RELEASE_TIME_DATA_COMPONENT_TYPE.value());
            }
        }
    }

    @Override
    public boolean isBarVisible(ItemStack itemStack) {
        return itemStack.has(ModRegistry.ENTITY_PICK_UP_TIME_DATA_COMPONENT_TYPE.value())
                || itemStack.has(ModRegistry.ENTITY_RELEASE_TIME_DATA_COMPONENT_TYPE.value());
    }

    @Override
    public int getBarWidth(ItemStack itemStack) {
        int maxHoldingTime = this.getMaxHoldingTime(CommonHelper.getClientLevel(), itemStack);
        long currentHoldingTime = 0;
        if (itemStack.has(ModRegistry.ENTITY_PICK_UP_TIME_DATA_COMPONENT_TYPE.value())) {
            currentHoldingTime = this.getCurrentHoldingTime(CommonHelper.getClientLevel(),
                    itemStack,
                    ModRegistry.ENTITY_PICK_UP_TIME_DATA_COMPONENT_TYPE.value(),
                    maxHoldingTime);
        }

        if (itemStack.has(ModRegistry.ENTITY_RELEASE_TIME_DATA_COMPONENT_TYPE.value())) {
            maxHoldingTime /= 5;
            currentHoldingTime = maxHoldingTime - this.getCurrentHoldingTime(CommonHelper.getClientLevel(),
                    itemStack,
                    ModRegistry.ENTITY_RELEASE_TIME_DATA_COMPONENT_TYPE.value(),
                    maxHoldingTime);
        }

        return Math.round(13.0F - currentHoldingTime * 13.0F / maxHoldingTime);
    }

    @Override
    public int getBarColor(ItemStack itemStack) {
        return BAR_COLOR;
    }

    public long getCurrentHoldingTime(Level level, ItemStack itemStack, DataComponentType<Long> dataComponentType, int maxHoldingTime) {
        long time = itemStack.getOrDefault(dataComponentType, -1L);
        long currentHoldingTime = level.getGameTime() - time;
        return Math.min(currentHoldingTime, maxHoldingTime);
    }

    public int getMaxHoldingTime(Level level, ItemStack itemStack) {
        return this.getMaxHoldingTime(level.registryAccess(), itemStack);
    }

    public int getMaxHoldingTime(HolderLookup.Provider registries, ItemStack itemStack) {
        int time = this.type.getMaxHoldingTime();
        Holder<Enchantment> enchantment = EnchantingHelper.lookup(registries, ModEnchantments.HOLDING_ENCHANTMENT);
        int enchantmentLevel = EnchantmentHelper.getItemEnchantmentLevel(enchantment, itemStack);
        if (enchantmentLevel > 0) {
            time += (int) (time * enchantmentLevel * MobLassos.CONFIG.get(ServerConfig.class).holdingMultiplier);
        }

        return time;
    }

    @Override
    public void onDestroyed(ItemEntity itemEntity) {
        if (itemEntity.level() instanceof ServerLevel serverLevel && this.hasOccupant(itemEntity.getItem())) {
            this.releaseContents(null, serverLevel, itemEntity.getItem(), itemEntity.blockPosition());
        }
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }
}
