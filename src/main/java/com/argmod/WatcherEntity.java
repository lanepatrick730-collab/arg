package com.argmod;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class WatcherEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> DATA_POSE =
            SynchedEntityData.defineId(WatcherEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MODE =
            SynchedEntityData.defineId(WatcherEntity.class, EntityDataSerializers.INT);

    public WatcherEntity(EntityType<? extends WatcherEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 500.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 96.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_POSE, 0);
        builder.define(DATA_MODE, 0);
    }

    public WatcherPose getWatcherPose() { return WatcherPose.byOrdinal(this.entityData.get(DATA_POSE)); }

    public void setWatcherPose(WatcherPose pose) {
        this.entityData.set(DATA_POSE, pose.ordinal());
        this.setNoGravity(pose.ceiling);
    }

    public WatcherMode getMode() { return WatcherMode.byOrdinal(this.entityData.get(DATA_MODE)); }
    public void setMode(WatcherMode mode) { this.entityData.set(DATA_MODE, mode.ordinal()); }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) return;

        WatcherMode mode = getMode();
        if (mode == WatcherMode.IDLE || mode == WatcherMode.FROZEN || getWatcherPose().ceiling) {
            this.getNavigation().stop();
            return;
        }
        Player target = this.level().getNearestPlayer(this, 80.0);
        if (target == null) return;

        this.getLookControl().setLookAt(target, 30.0f, 30.0f);
        if (mode == WatcherMode.STALK && isSeenBy(target)) {
            this.getNavigation().stop(); // weeping-angel rule
            return;
        }
        this.getNavigation().moveTo(target, mode == WatcherMode.CHASE ? 1.5 : 0.8);
    }

    private boolean isSeenBy(Player p) {
        Vec3 view = p.getViewVector(1.0f).normalize();
        Vec3 toMe = this.getEyePosition().subtract(p.getEyePosition()).normalize();
        return view.dot(toMe) > 0.6 && p.hasLineOfSight(this);
    }

    @Override
    protected SoundEvent getAmbientSound() { return SoundEvents.WARDEN_AMBIENT; }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("WatcherPose", this.entityData.get(DATA_POSE));
        out.putInt("WatcherMode", this.entityData.get(DATA_MODE));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        setWatcherPose(WatcherPose.byOrdinal(in.getIntOr("WatcherPose", 0)));
        setMode(WatcherMode.byOrdinal(in.getIntOr("WatcherMode", 0)));
    }
}
