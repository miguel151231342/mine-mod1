package br.knocker;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.Tags;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.EnumSet;

public class Knocker extends Monster implements GeoEntity {
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("animation.knocker.walk");
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("animation.knocker.idle");
    private static final RawAnimation KNOCK = RawAnimation.begin().thenPlay("animation.knocker.knock");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    boolean summoned;
    private static final EntityDataAccessor<Boolean> SITTING = SynchedEntityData.defineId(Knocker.class, EntityDataSerializers.BOOLEAN);
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("animation.knocker.sit");
    private int sitTicks;

    public boolean isSitting() { return entityData.get(SITTING); }

    public void setSitting(boolean sitting) {
        entityData.set(SITTING, sitting);
        sitTicks = sitting ? 2400 : 0;
        if (sitting) {
            getNavigation().stop();
            setTarget(null);
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SITTING, false);
    }

    @Override
    public boolean isImmobile() { return super.isImmobile() || isSitting(); }
    private int angerTicks;

    public Knocker(EntityType<? extends Knocker> type, Level level) {
        super(type, level);
        ((GroundPathNavigation) getNavigation()).setCanOpenDoors(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 200)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.FOLLOW_RANGE, 48)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.addGoal(2, new OpenDoorGoal(this, false));
        goalSelector.addGoal(3, new KnockGoal());
        goalSelector.addGoal(4, new StalkGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 48));
        // Obcecado: protege o jogador contra monstros
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, 10, true, false, m -> {
            Player p = level().getNearestPlayer(this, 24);
            return p != null && Dialogue.tier(p) == 3 && !(m instanceof Knocker);
        }));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        if (sitTicks > 0 && --sitTicks == 0) setSitting(false);
        if (tickCount % 100 == 0 && level().getNearestPlayer(this, 16) instanceof ServerPlayer owner) Dialogue.book(owner);
        if (!summoned && level().isDay() && level().dimension() == Level.OVERWORLD && tickCount > 100) {
            discard();
            return;
        }
        if (angerTicks > 0 && --angerTicks == 0 && getTarget() instanceof Player) setTarget(null);
        if (tickCount % 40 == 0 && level().getNearestPlayer(this, 4) instanceof ServerPlayer p
                && !p.isCreative() && !p.isSpectator() && random.nextInt(8) == 0) {
            int tier = Dialogue.tier(p);
            if (tier == 1 || tier == 2) provoke(p);
        }
        if (tickCount % 600 == 0 && level().getNearestPlayer(this, 24) instanceof ServerPlayer p
                && random.nextInt(3) == 0) Dialogue.speak(p, "ambient");
    }

    private void provoke(ServerPlayer p) {
        if (Dialogue.pacifist(p)) {
            Dialogue.speak(p, "threats");
        } else {
            setSitting(false);
            setTarget(p);
            angerTicks = 200;
            playSound(KnockerMod.SCARE.get(), 2f, 1f);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && (!(source.getEntity() instanceof LivingEntity) || source.is(DamageTypeTags.IS_PROJECTILE))) return false;
        boolean result = super.hurt(source, amount);
        if (result && source.getEntity() instanceof ServerPlayer p && !p.isCreative()) provoke(p);
        return result;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p && hand == InteractionHand.MAIN_HAND) Dialogue.menu(p, 1);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return random.nextBoolean() ? KnockerMod.BREATH.get() : KnockerMod.IDLE.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) { return KnockerMod.IDLE.get(); }

    @Override
    protected SoundEvent getDeathSound() { return KnockerMod.SCARE.get(); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "move", 5,
                state -> state.setAndContinue(isSitting() ? SIT : state.isMoving() ? WALK : IDLE)));
        controllers.add(new AnimationController<>(this, "action", 3, state -> PlayState.STOP)
                .triggerableAnim("knock", KNOCK));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }

    /** Segue o jogador mantendo distancia menor conforme o vinculo aumenta. */
    private class StalkGoal extends Goal {
        private Player player;

        StalkGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        private int distance() { return new int[]{24, 16, 9, 4}[Dialogue.tier(player)]; }

        @Override
        public boolean canUse() {
            player = level().getNearestPlayer(Knocker.this, 64);
            return player != null && !isSitting() && !Dialogue.data(player).getBoolean("knockerNoFollow") && !player.isSpectator() && distanceTo(player) > distance() + 3;
        }

        @Override
        public boolean canContinueToUse() {
            return player.isAlive() && !isSitting() && !Dialogue.data(player).getBoolean("knockerNoFollow") && distanceTo(player) > distance() && distanceTo(player) < 72;
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(player);
            if (tickCount % 10 == 0) getNavigation().moveTo(player, 0.9);
        }

        @Override
        public void stop() { getNavigation().stop(); }
    }

    /** Vai ate uma porta ou janela proxima do jogador e bate. */
    private class KnockGoal extends Goal {
        private BlockPos target;
        private boolean door, done;
        private int time, nextTry;

        KnockGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            if (getTarget() != null || tickCount < nextTry) return false;
            nextTry = tickCount + 400 + random.nextInt(600);
            Player p = level().getNearestPlayer(Knocker.this, 24);
            if (p == null) return false;
            for (BlockPos pos : BlockPos.betweenClosed(p.blockPosition().offset(-10, -2, -10), p.blockPosition().offset(10, 3, 10))) {
                BlockState s = level().getBlockState(pos);
                boolean isDoor = s.getBlock() instanceof DoorBlock;
                if (isDoor || (s.is(Tags.Blocks.GLASS_PANES) && random.nextInt(4) == 0)) {
                    target = pos.immutable();
                    door = isDoor;
                    return true;
                }
            }
            return false;
        }

        @Override
        public void start() {
            time = 0;
            done = false;
            getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, 1.0);
        }

        @Override
        public boolean canContinueToUse() { return time < 160 && getTarget() == null; }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            time++;
            getLookControl().setLookAt(target.getX() + 0.5, target.getY() + 0.5, target.getZ() + 0.5);
            if (!done && distanceToSqr(target.getCenter()) < 6) {
                done = true;
                time = 110;
                getNavigation().stop();
                triggerAnim("action", "knock");
                playSound(door ? KnockerMod.DOOR.get() : KnockerMod.WINDOW.get(), 2.5f, 1f);
            }
        }
    }
}
