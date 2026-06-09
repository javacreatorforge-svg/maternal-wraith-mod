package com.redstonedev.iheardittoo.entity;

import com.mojang.math.Vector3f;
import com.redstonedev.iheardittoo.init.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib3.core.IAnimatable;
import software.bernie.geckolib3.core.PlayState;
import software.bernie.geckolib3.core.builder.AnimationBuilder;
import software.bernie.geckolib3.core.controller.AnimationController;
import software.bernie.geckolib3.core.event.predicate.AnimationEvent;
import software.bernie.geckolib3.core.manager.AnimationData;
import software.bernie.geckolib3.core.manager.AnimationFactory;
import software.bernie.geckolib3.util.GeckoLibUtil;

public class MaternalWraithEntity extends Monster implements IAnimatable {

    public static final int MODE_STALK = 0, MODE_HUNT = 1;

    private static final EntityDataAccessor<Boolean> DATA_AGGRESSIVE =
            SynchedEntityData.defineId(MaternalWraithEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SPOTTED =
            SynchedEntityData.defineId(MaternalWraithEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_MOVING =
            SynchedEntityData.defineId(MaternalWraithEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_MODE =
            SynchedEntityData.defineId(MaternalWraithEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_MOVE_ANIM =
            SynchedEntityData.defineId(MaternalWraithEntity.class, EntityDataSerializers.INT);

    private static final double SPEED_NORMAL = 0.30D;
    private static final double SPEED_FAST   = 0.46D; // cannot be outrun

    private final AnimationFactory factory = GeckoLibUtil.createFactory(this);

    private int stalkUnwatchedTicks = 0;
    private int noSpotTicks = 0;
    private int aggroNoKillTicks = 0;
    private boolean pendingDespawn = false;
    private boolean playedChaseStop = false;
    private double lastX, lastZ;

    private int noiseCooldown;
    private boolean clientChaseStarted = false;

    public MaternalWraithEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.xpReward = 0;
        this.maxUpStep = 1.0F;
        this.noiseCooldown = 600 + this.random.nextInt(1200); // never on spawn
        // Decide her gait ONCE for life: 50% crawl, otherwise walk. It never switches.
        this.entityData.set(DATA_MOVE_ANIM, this.random.nextFloat() < 0.5F ? 0 : 1);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 3000.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.MOVEMENT_SPEED, SPEED_NORMAL)
                .add(Attributes.FOLLOW_RANGE, 80.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_AGGRESSIVE, false);
        this.entityData.define(DATA_SPOTTED, false);
        this.entityData.define(DATA_MOVING, false);
        this.entityData.define(DATA_MODE, MODE_HUNT);
        this.entityData.define(DATA_MOVE_ANIM, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
    }

    public boolean isAggressive2() { return this.entityData.get(DATA_AGGRESSIVE); }
    public boolean isSpotted()     { return this.entityData.get(DATA_SPOTTED); }
    public boolean isMovingAnim()  { return this.entityData.get(DATA_MOVING); }
    public int getMode()           { return this.entityData.get(DATA_MODE); }
    public void setMode(int m)     { this.entityData.set(DATA_MODE, m); }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        // She can fit into low spaces (crouch/crawl) but uses no special posture animation.
        int clear = clearance();
        if (clear <= 1) return EntityDimensions.scalable(0.9F, 0.9F);
        if (clear == 2) return EntityDimensions.scalable(0.9F, 1.9F);
        return EntityDimensions.scalable(0.9F, 2.6F);
    }

    private int clearance() {
        if (this.level == null) return 3;
        BlockPos base = this.blockPosition();
        int c = 0;
        for (int i = 0; i < 3; i++) {
            BlockPos p = base.above(i);
            if (this.level.getBlockState(p).getCollisionShape(this.level, p).isEmpty()) c++;
            else break;
        }
        return c;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level.isClientSide) {
            boolean chasing = isAggressive2() && isMovingAnim() && !this.isInWaterOrBubble();
            if (!clientChaseStarted && isAggressive2()) {
                clientChaseStarted = true;
                net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                        net.minecraftforge.api.distmarker.Dist.CLIENT,
                        () -> () -> com.redstonedev.iheardittoo.client.sound.ClientChaseSoundStarter.start(this));
            }
        }
    }

    @Override
    public void aiStep() {
        if (!this.level.isClientSide && pendingDespawn) { this.discard(); return; }
        super.aiStep();
        if (this.level.isClientSide) return;

        if (noiseCooldown > 0) noiseCooldown--;

        double mdx = this.getX() - lastX, mdz = this.getZ() - lastZ;
        boolean moving = (mdx * mdx + mdz * mdz) > 1.0E-5D;
        lastX = this.getX(); lastZ = this.getZ();
        this.entityData.set(DATA_MOVING, moving);
        // gait was chosen once at spawn - do not change it here.

        // refresh hitbox if headroom changed
        this.refreshDimensions();

        Player player = nearestRealPlayer();
        tickRandomSounds();

        if (getMode() == MODE_STALK) tickStalk(player);
        else tickHunt(player);

        // break only doors/glass/wool while hunting (never other blocks)
        if (isAggressive2() || getMode() == MODE_HUNT) breakObstacles();

        // speed
        double speed = isAggressive2() ? SPEED_FAST : SPEED_NORMAL;
        AttributeInstance attr = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attr != null && Math.abs(attr.getBaseValue() - speed) > 1e-6) attr.setBaseValue(speed);
    }

    // Stalk: lurks; vanishes when looked at; despawns if ignored for 1 minute.
    private void tickStalk(Player player) {
        this.entityData.set(DATA_AGGRESSIVE, false);
        this.entityData.set(DATA_SPOTTED, false);
        if (player == null) { stalkUnwatchedTicks++; if (stalkUnwatchedTicks >= 1200) despawn(); return; }
        faceTowards(player);
        double dist = this.distanceTo(player);
        if (dist > 9.0D) this.getNavigation().moveTo(player, 0.9D);
        else this.getNavigation().stop();
        if (isLookedAt(player)) { this.discard(); return; } // disappears when seen while stalking
        stalkUnwatchedTicks++;
        if (stalkUnwatchedTicks >= 1200) despawn(); // 1 minute unnoticed
    }

    // Hunt: wanders to find a player, then the spotted standoff (skinwalker-style), then kills.
    private void tickHunt(Player player) {
        if (player == null) {
            this.entityData.set(DATA_AGGRESSIVE, false);
            this.entityData.set(DATA_SPOTTED, false);
            // Wander around to find a player.
            if (this.getNavigation().isDone() && this.random.nextInt(40) == 0) {
                double ang = this.random.nextDouble() * Math.PI * 2;
                this.getNavigation().moveTo(this.getX() + Math.cos(ang) * 8, this.getY(),
                        this.getZ() + Math.sin(ang) * 8, 0.8D);
            }
            noSpotTicks++;
            if (noSpotTicks >= 2400) despawn(); // spawned, never found anyone, 2 minutes
            return;
        }
        noSpotTicks = 0;
        this.entityData.set(DATA_AGGRESSIVE, true);
        this.setTarget(player);
        aggroNoKillTicks++;

        double dist = this.distanceTo(player);
        if (dist < 1.8D) { kill(player); return; }

        if (isLookedAt(player)) {
            // watched -> freeze and stare back (spotted animation)
            this.entityData.set(DATA_SPOTTED, true);
            this.getNavigation().stop();
            faceTowards(player);
        } else {
            // not watched -> rush the player (fast)
            this.entityData.set(DATA_SPOTTED, false);
            this.getNavigation().moveTo(player, 1.0D);
        }
        if (aggroNoKillTicks >= 3600) despawn(); // aggressive 3 minutes, no kill
    }

    private void kill(Player player) {
        bloodBurst();
        player.hurt(ModDamageSource.MATERNAL_WRAITH, 1000.0F);
        despawn();
    }

    private void despawn() { pendingDespawn = true; }

    private void bloodBurst() {
        if (!(this.level instanceof ServerLevel)) return;
        ServerLevel sl = (ServerLevel) this.level;
        net.minecraft.core.particles.DustParticleOptions blood =
                new net.minecraft.core.particles.DustParticleOptions(new Vector3f(0.55F, 0.0F, 0.0F), 1.6F);
        sl.sendParticles(blood, this.getX(), this.getY() + 1.0D, this.getZ(), 50, 0.4D, 0.7D, 0.4D, 0.02D);
    }

    private void breakObstacles() {
        BlockPos base = this.blockPosition();
        for (int dy = 0; dy <= 2; dy++) {
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos p = base.above(dy).relative(dir);
                BlockState st = this.level.getBlockState(p);
                Block b = st.getBlock();
                boolean breakable = b instanceof DoorBlock
                        || st.is(BlockTags.IMPERMEABLE)            // glass blocks
                        || b instanceof IronBarsBlock              // glass panes / bars
                        || b == Blocks.GLASS_PANE
                        || st.is(BlockTags.WOOL);                  // wool
                if (breakable) this.level.destroyBlock(p, false);
            }
        }
    }

    private void tickRandomSounds() {
        if (noiseCooldown <= 0) {
            SoundEvent s = ModSounds.RANDOM_SOUNDS.get(this.random.nextInt(ModSounds.RANDOM_SOUNDS.size())).get();
            this.level.playSound(null, this.getX(), this.getY(), this.getZ(), s, SoundSource.HOSTILE, 0.9F, 1.0F);
            noiseCooldown = 500 + this.random.nextInt(900);
        }
    }

    private Player nearestRealPlayer() {
        Player best = null;
        double bestSq = 64.0D * 64.0D;
        for (int i = 0; i < this.level.players().size(); i++) {
            Player p = this.level.players().get(i);
            if (p.isCreative() || p.isSpectator() || !p.isAlive()) continue;
            double d = p.distanceToSqr(this);
            if (d < bestSq) { bestSq = d; best = p; }
        }
        return best;
    }

    private boolean isLookedAt(Player p) {
        if (this.distanceTo(p) > 40.0D) return false;
        double dx = this.getX() - p.getX();
        double dy = this.getEyeY() - p.getEyeY();
        double dz = this.getZ() - p.getZ();
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 0.001D) return false;
        dx /= len; dy /= len; dz /= len;
        Vec3 look = p.getViewVector(1.0F);
        return (look.x * dx + look.y * dy + look.z * dz) > 0.9D && p.hasLineOfSight(this);
    }

    private void faceTowards(Player p) {
        double dx = p.getX() - this.getX();
        double dz = p.getZ() - this.getZ();
        float yaw = (float) (Math.atan2(dz, dx) * (180D / Math.PI)) - 90.0F;
        this.setYBodyRot(yaw); this.setYHeadRot(yaw); this.setYRot(yaw);
    }

    // === Animations ===========================================================
    @Override
    public void registerControllers(AnimationData data) {
        data.addAnimationController(new AnimationController<>(this, "controller", 4, this::predicate));
    }

    private <E extends IAnimatable> PlayState predicate(AnimationEvent<E> event) {
        AnimationController<?> controller = event.getController();
        String K = "animation.mt_wrath.";
        boolean moving = isMovingAnim();
        boolean aggressive = isAggressive2();
        boolean inWater = this.isInWaterOrBubble();

        String anim;
        if (inWater) {
            if (!moving) anim = K + "swimidle";
            else if (aggressive) anim = K + "swimaggressive "; // trailing space is intentional
            else anim = K + "swimcalm";
        } else if (isSpotted() && !moving) {
            anim = K + "spotted";
        } else if (moving) {
            anim = (this.entityData.get(DATA_MOVE_ANIM) == 0) ? K + "crawl" : K + "walk";
        } else if (aggressive) {
            anim = K + "idle_aggressive";
        } else {
            anim = K + "idle";
        }
        controller.setAnimation(new AnimationBuilder().loop(anim));
        return PlayState.CONTINUE;
    }

    @Override public AnimationFactory getFactory() { return factory; }

    // === Sounds / damage ======================================================
    @Override protected SoundEvent getHurtSound(DamageSource s) { return null; }
    @Override protected SoundEvent getDeathSound() { return null; }
    @Override protected float getSoundVolume() { return 1.0F; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source == DamageSource.IN_WALL || source == DamageSource.DROWN) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level.isClientSide && !playedChaseStop) {
            playedChaseStop = true;
            if (this.level instanceof ServerLevel) {
                ServerLevel sl = (ServerLevel) this.level;
                ClientboundStopSoundPacket pkt = new ClientboundStopSoundPacket(
                        ModSounds.CHASE_THEME.get().getLocation(), SoundSource.HOSTILE);
                for (ServerPlayer p : sl.players())
                    if (p.distanceToSqr(this) < 96.0D * 96.0D) p.connection.send(pkt);
            }
        }
        super.remove(reason);
    }

    // === NBT ==================================================================
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Mode", getMode());
        tag.putBoolean("Aggressive", isAggressive2());
        tag.putInt("NoSpot", noSpotTicks);
        tag.putInt("AggroNoKill", aggroNoKillTicks);
        tag.putInt("StalkUnwatched", stalkUnwatchedTicks);
        tag.putInt("Gait", this.entityData.get(DATA_MOVE_ANIM));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setMode(tag.getInt("Mode"));
        this.entityData.set(DATA_AGGRESSIVE, tag.getBoolean("Aggressive"));
        noSpotTicks = tag.getInt("NoSpot");
        aggroNoKillTicks = tag.getInt("AggroNoKill");
        stalkUnwatchedTicks = tag.getInt("StalkUnwatched");
        if (tag.contains("Gait")) this.entityData.set(DATA_MOVE_ANIM, tag.getInt("Gait"));
    }
}
