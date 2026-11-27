package com.penguinmod.entity;

import com.penguinmod.PenguinMod;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class PenguinEntity extends Animal {

    /** Tamed penguins use the tamed model. Saved as "Tamed". */
    private static final EntityDataAccessor<Boolean> DATA_TAMED =
            SynchedEntityData.defineId(PenguinEntity.class, EntityDataSerializers.BOOLEAN);
    /** True while the penguin holds a cod in its beak (drives the cod shown in the model). */
    private static final EntityDataAccessor<Boolean> DATA_HOLDING_COD =
            SynchedEntityData.defineId(PenguinEntity.class, EntityDataSerializers.BOOLEAN);

    /** The penguin keeps the cod in its beak for 1 second (20 ticks) before eating it. */
    private static final int HOLD_COD_TICKS = 20;

    /** True while the penguin tobogganes on its belly over ice. */
    private static final EntityDataAccessor<Boolean> DATA_SLIDING =
            SynchedEntityData.defineId(PenguinEntity.class, EntityDataSerializers.BOOLEAN);

    private int holdCodTicks;
    /** The player who tamed this penguin (tamed penguins follow them). Saved as "Owner". */
    private UUID ownerUuid;

    public PenguinEntity(EntityType<? extends PenguinEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createAnimalAttributes()
                .add(Attributes.MAX_HEALTH, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.TEMPT_RANGE, 10.0D)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0D);   // swims at full speed
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new PenguinSwimGoal(this));      // swim, dive, float, climb out
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.4D));
        this.goalSelector.addGoal(2, new PenguinCodPickupGoal(this));
        this.goalSelector.addGoal(2, new BreedGoal(this, 1.0D));
        this.goalSelector.addGoal(3, new TemptGoal(this, 1.1D, Ingredient.of(Items.COD, Items.SALMON), false));
        this.goalSelector.addGoal(3, new PenguinSlideGoal(this));     // belly slide on ice
        this.goalSelector.addGoal(4, new PenguinFollowOwnerGoal(this, 1.25D));
        this.goalSelector.addGoal(4, new FollowParentGoal(this, 1.1D));
        this.goalSelector.addGoal(5, new PenguinWanderGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // ---- taming with dropped cod -------------------------------------------------------------

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TAMED, false);
        builder.define(DATA_HOLDING_COD, false);
        builder.define(DATA_SLIDING, false);
    }

    /** Penguins can walk on anything (snow, ice, stone...), not just grass. */
    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return level.getFluidState(pos).isEmpty() ? 10.0F : 0.0F;
    }

    /** Penguins swim underwater without drowning. */
    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    public boolean isSliding() {
        return this.entityData.get(DATA_SLIDING);
    }

    public void setSliding(boolean sliding) {
        this.entityData.set(DATA_SLIDING, sliding);
    }

    /** The player that tamed this penguin, if they are in the world. */
    public Player getOwner() {
        return this.ownerUuid == null ? null : this.level().getPlayerByUUID(this.ownerUuid);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Tamed", this.isTamed());
        if (this.ownerUuid != null) {
            output.putString("Owner", this.ownerUuid.toString());
        }
    }

    @Override
    public void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.setTamed(input.getBooleanOr("Tamed", false));
        String owner = input.getStringOr("Owner", "");
        try {
            this.ownerUuid = owner.isEmpty() ? null : UUID.fromString(owner);
        } catch (IllegalArgumentException e) {
            this.ownerUuid = null;
        }
    }

    public boolean isTamed() {
        return this.entityData.get(DATA_TAMED);
    }

    public void setTamed(boolean tamed) {
        this.entityData.set(DATA_TAMED, tamed);
    }

    public boolean isHoldingCod() {
        return this.entityData.get(DATA_HOLDING_COD);
    }

    /** Only grown-up, untamed penguins pick up dropped cod (babies never do). */
    public boolean canTakeCod() {
        return !this.isBaby() && !this.isTamed() && !this.isHoldingCod() && !this.isInLove();
    }

    /** Called when the penguin picked up a dropped cod: it holds it in its beak, then eats it. */
    public void startHoldingCod() {
        this.holdCodTicks = HOLD_COD_TICKS;
        this.entityData.set(DATA_HOLDING_COD, true);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.holdCodTicks > 0 && this.level() instanceof ServerLevel serverLevel) {
            this.holdCodTicks--;
            if (this.holdCodTicks == 0) {
                this.finishEatingCod(serverLevel);
            }
        }
    }

    private void finishEatingCod(ServerLevel level) {
        this.entityData.set(DATA_HOLDING_COD, false);
        if (this.isBaby()) {
            return;   // safety net: babies never get tamed
        }
        this.setTamed(true);
        Player nearest = level.getNearestPlayer(this, 24.0D);
        if (nearest != null) {
            this.ownerUuid = nearest.getUUID();
        }
        this.playSound(soundOf(SoundEvents.GENERIC_EAT), 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 0.9D, this.getZ(),
                7, 0.4D, 0.4D, 0.4D, 0.02D);
    }

    /** Sound constants are plain SoundEvents or Holders depending on the sound; accept both. */
    public static SoundEvent soundOf(SoundEvent event) {
        return event;
    }

    public static SoundEvent soundOf(Holder<SoundEvent> holder) {
        return holder.value();
    }

    /**
     * Natural / world-generation spawn rule: only on snow, ice or dirt/grass.
     * (Spawn eggs and /summon are not restricted.)
     */
    @Override
    public boolean checkSpawnRules(LevelAccessor level, EntitySpawnReason reason) {
        if (reason == EntitySpawnReason.NATURAL || reason == EntitySpawnReason.CHUNK_GENERATION) {
            BlockState below = level.getBlockState(this.blockPosition().below());
            return below.is(BlockTags.SNOW) || below.is(BlockTags.ICE) || below.is(BlockTags.DIRT);
        }
        return super.checkSpawnRules(level, reason);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Items.COD) || stack.is(Items.SALMON);
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return PenguinMod.PENGUIN.create(level, EntitySpawnReason.BREEDING);
    }

    // Custom penguin sounds (see assets/penguinmod/sounds.json)
    @Override
    protected SoundEvent getAmbientSound() {
        return this.isBaby() ? PenguinMod.PENGUIN_AMBIENT_BABY : PenguinMod.PENGUIN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return PenguinMod.PENGUIN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return PenguinMod.PENGUIN_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(PenguinMod.PENGUIN_STEP, 0.15F, 1.0F);
    }
}
