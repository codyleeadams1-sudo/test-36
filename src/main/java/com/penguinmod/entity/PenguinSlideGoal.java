package com.penguinmod.entity;

import java.util.EnumSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * On ice a penguin flops onto its belly and tobogganes across it, then gets back up.
 * Tamed penguins slide towards their owner when they are a bit away.
 */
public class PenguinSlideGoal extends Goal {
    private static final double TOP_SPEED = 0.2D;

    private final PenguinEntity penguin;
    private float yaw;
    private int ticksLeft;
    private double speed;

    public PenguinSlideGoal(PenguinEntity penguin) {
        this.penguin = penguin;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
    }

    private boolean onIce() {
        return this.penguin.level().getBlockState(this.penguin.blockPosition().below()).is(BlockTags.ICE);
    }

    @Override
    public boolean canUse() {
        return this.penguin.onGround()
                && !this.penguin.isHoldingCod()
                && !this.penguin.isInWater()
                && this.onIce()
                && this.penguin.getRandom().nextInt(30) == 0;
    }

    @Override
    public boolean canContinueToUse() {
        return this.ticksLeft > 0 && !this.penguin.isInWater() && this.onIce();
    }

    @Override
    public void start() {
        this.ticksLeft = 30 + this.penguin.getRandom().nextInt(40);
        this.speed = 0.05D;
        double angle = this.penguin.getRandom().nextDouble() * Math.PI * 2.0D;
        double dx = -Math.sin(angle);
        double dz = Math.cos(angle);
        Player owner = this.penguin.isTamed() ? this.penguin.getOwner() : null;
        if (owner != null) {
            double ox = owner.getX() - this.penguin.getX();
            double oz = owner.getZ() - this.penguin.getZ();
            double dist = Math.sqrt(ox * ox + oz * oz);
            if (dist > 5.0D && dist < 24.0D) {
                dx = ox / dist;
                dz = oz / dist;
            }
        }
        this.yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        this.penguin.setSliding(true);
        this.penguin.getNavigation().stop();
    }

    @Override
    public void stop() {
        this.penguin.setSliding(false);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        this.ticksLeft--;
        if (this.penguin.horizontalCollision) {
            this.ticksLeft = 0;
            return;
        }
        // speed up, then slow down at the end
        this.speed = this.ticksLeft < 10 ? this.speed * 0.85D : Math.min(TOP_SPEED, this.speed + 0.03D);

        double rad = Math.toRadians(this.yaw);
        Vec3 motion = this.penguin.getDeltaMovement();
        this.penguin.setDeltaMovement(-Math.sin(rad) * this.speed, motion.y, Math.cos(rad) * this.speed);
        this.penguin.setYRot(this.yaw);
        this.penguin.yBodyRot = this.yaw;
        this.penguin.yHeadRot = this.yaw;

        if (this.penguin.level() instanceof ServerLevel level && this.ticksLeft % 3 == 0) {
            level.sendParticles(ParticleTypes.SNOWFLAKE, this.penguin.getX(), this.penguin.getY() + 0.1D,
                    this.penguin.getZ(), 2, 0.2D, 0.05D, 0.2D, 0.02D);
        }
    }
}
