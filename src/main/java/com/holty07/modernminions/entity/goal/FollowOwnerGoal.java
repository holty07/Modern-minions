package com.holty07.modernminions.entity.goal;

import com.holty07.modernminions.entity.MinionEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;

public class FollowOwnerGoal extends Goal {

    private final MinionEntity minion;
    private final double speedModifier;
    private final float startDistance;
    private final float stopDistance;
    private Player owner;
    private int recalcTimer;

    public FollowOwnerGoal(MinionEntity minion, double speed, float startDistance, float stopDistance) {
        this.minion = minion;
        this.speedModifier = speed;
        this.startDistance = startDistance;
        this.stopDistance = stopDistance;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        owner = minion.getOwner();
        if (owner == null) return false;
        return minion.distanceTo(owner) > startDistance;
    }

    @Override
    public boolean canContinueToUse() {
        return owner != null && minion.distanceTo(owner) > stopDistance;
    }

    @Override
    public void start() {
        recalcTimer = 0;
    }

    @Override
    public void stop() {
        owner = null;
        minion.getNavigation().stop();
    }

    @Override
    public void tick() {
        minion.getLookControl().setLookAt(owner, 10f, minion.getMaxHeadXRot());
        if (--recalcTimer <= 0) {
            recalcTimer = 10;
            minion.getNavigation().moveTo(owner, speedModifier);
        }
    }
}
