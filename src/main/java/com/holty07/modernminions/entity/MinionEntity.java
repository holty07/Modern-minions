package com.holty07.modernminions.entity;

import com.holty07.modernminions.entity.goal.ChopTreeGoal;
import com.holty07.modernminions.entity.goal.FollowOwnerGoal;
import com.holty07.modernminions.entity.goal.ShapedMineGoal;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class MinionEntity extends PathfinderMob {

    // ---- Synced data ----
    private static final EntityDataAccessor<Optional<UUID>> OWNER_UUID =
            SynchedEntityData.defineId(MinionEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(MinionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MINING_SHAPE =
            SynchedEntityData.defineId(MinionEntity.class, EntityDataSerializers.INT);

    // ---- Server-only fields ----
    @Nullable private BlockPos storagePos;
    private final List<ItemStack> miningInventory = new ArrayList<>();

    public MinionEntity(EntityType<? extends MinionEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER_UUID, Optional.empty());
        builder.define(MODE, MinionMode.FIGHT.ordinal());
        builder.define(MINING_SHAPE, MiningShape.STRIP.ordinal());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));

        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true) {
            @Override public boolean canUse() {
                if (getMode() != MinionMode.FIGHT && getTarget() == null) return false;
                return super.canUse();
            }
        });

        goalSelector.addGoal(2, new ChopTreeGoal(this));
        goalSelector.addGoal(2, new ShapedMineGoal(this));

        goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.1, 10f, 3f));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, true) {
            @Override public boolean canUse() {
                return getMode() == MinionMode.FIGHT && super.canUse();
            }
        });
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    // ---- Mode ----

    public MinionMode getMode() {
        int idx = entityData.get(MODE);
        MinionMode[] v = MinionMode.values();
        return idx >= 0 && idx < v.length ? v[idx] : MinionMode.FIGHT;
    }

    public void setMode(MinionMode mode) {
        entityData.set(MODE, mode.ordinal());
    }

    // ---- Mining shape ----

    public MiningShape getMiningShape() {
        int idx = entityData.get(MINING_SHAPE);
        MiningShape[] v = MiningShape.values();
        return idx >= 0 && idx < v.length ? v[idx] : MiningShape.STRIP;
    }

    public void setMiningShape(MiningShape shape) {
        entityData.set(MINING_SHAPE, shape.ordinal());
    }

    // ---- Storage ----

    @Nullable
    public BlockPos getStoragePos() { return storagePos; }

    public void setStoragePos(@Nullable BlockPos pos) { storagePos = pos; }

    /**
     * Deposit all mining inventory items into the storage container using the
     * NeoForge IItemHandler capability.  Leftover items stay in inventory.
     */
    public void depositToStorage() {
        if (storagePos == null || level().isClientSide()) return;
        var be = level().getBlockEntity(storagePos);
        if (be == null) return;
        IItemHandler handler = be.getCapability(Capabilities.ItemHandler.BLOCK, null);
        if (handler == null) return;

        miningInventory.replaceAll(stack -> {
            if (stack.isEmpty()) return ItemStack.EMPTY;
            return ItemHandlerHelper.insertItemStacked(handler, stack, false);
        });
        miningInventory.removeIf(ItemStack::isEmpty);
    }

    // ---- Mining inventory ----

    public void addToMiningInventory(ItemStack stack) {
        if (stack.isEmpty()) return;
        // Merge with existing matching stacks first
        for (ItemStack existing : miningInventory) {
            if (ItemStack.isSameItemSameComponents(existing, stack)
                    && existing.getCount() < existing.getMaxStackSize()) {
                int space = existing.getMaxStackSize() - existing.getCount();
                int transfer = Math.min(space, stack.getCount());
                existing.grow(transfer);
                stack.shrink(transfer);
                if (stack.isEmpty()) return;
            }
        }
        if (!stack.isEmpty()) miningInventory.add(stack.copy());
    }

    /** Total number of individual items (not stacks) in the mining inventory. */
    public int getMiningInventorySize() {
        return miningInventory.stream().mapToInt(ItemStack::getCount).sum();
    }

    // ---- Owner ----

    public void setOwner(Player player) {
        entityData.set(OWNER_UUID, Optional.of(player.getUUID()));
    }

    public Optional<UUID> getOwnerUUID() {
        return entityData.get(OWNER_UUID);
    }

    @Nullable
    public Player getOwner() {
        Optional<UUID> uuid = getOwnerUUID();
        if (uuid.isEmpty() || level().isClientSide()) return null;
        return ((ServerLevel) level()).getServer().getPlayerList().getPlayer(uuid.get());
    }

    // ---- Persistence ----

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        getOwnerUUID().ifPresent(uuid -> tag.putUUID("OwnerUUID", uuid));
        tag.putString("Mode", getMode().name());
        tag.putString("MiningShape", getMiningShape().name());
        if (storagePos != null) tag.putLong("StoragePos", storagePos.asLong());
        // Note: miningInventory is intentionally not persisted; items drop if server stops mid-run.
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("OwnerUUID"))
            entityData.set(OWNER_UUID, Optional.of(tag.getUUID("OwnerUUID")));
        if (tag.contains("Mode")) {
            try { setMode(MinionMode.valueOf(tag.getString("Mode"))); }
            catch (IllegalArgumentException ignored) {}
        }
        if (tag.contains("MiningShape")) {
            try { setMiningShape(MiningShape.valueOf(tag.getString("MiningShape"))); }
            catch (IllegalArgumentException ignored) {}
        }
        if (tag.contains("StoragePos"))
            storagePos = BlockPos.of(tag.getLong("StoragePos"));
    }
}
