package com.holty07.modernminions.entity;

import com.holty07.modernminions.entity.goal.ChopTreeGoal;
import com.holty07.modernminions.entity.goal.FollowOwnerGoal;
import com.holty07.modernminions.entity.goal.MineBlockGoal;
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
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

public class MinionEntity extends PathfinderMob {

    private static final EntityDataAccessor<Optional<UUID>> OWNER_UUID =
            SynchedEntityData.defineId(MinionEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final EntityDataAccessor<Integer> MODE =
            SynchedEntityData.defineId(MinionEntity.class, EntityDataSerializers.INT);

    public MinionEntity(EntityType<? extends MinionEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OWNER_UUID, Optional.empty());
        builder.define(MODE, MinionMode.FIGHT.ordinal());
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));

        // Attack only when in FIGHT mode or when retaliating
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true) {
            @Override
            public boolean canUse() {
                if (getMode() != MinionMode.FIGHT && getTarget() == null) return false;
                return super.canUse();
            }
        });

        goalSelector.addGoal(2, new ChopTreeGoal(this));
        goalSelector.addGoal(2, new MineBlockGoal(this));

        // Follow owner when not busy with a task
        goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.1, 10f, 3f));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8f));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        // Always retaliate when hit; only seek out monsters in FIGHT mode
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Monster.class, true) {
            @Override
            public boolean canUse() {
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
        MinionMode[] values = MinionMode.values();
        return idx >= 0 && idx < values.length ? values[idx] : MinionMode.FIGHT;
    }

    public void setMode(MinionMode mode) {
        entityData.set(MODE, mode.ordinal());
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
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("OwnerUUID")) {
            entityData.set(OWNER_UUID, Optional.of(tag.getUUID("OwnerUUID")));
        }
        if (tag.contains("Mode")) {
            try {
                setMode(MinionMode.valueOf(tag.getString("Mode")));
            } catch (IllegalArgumentException ignored) {}
        }
    }
}
