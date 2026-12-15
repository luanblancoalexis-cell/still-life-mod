package com.stilllife.entity;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Still Life Player: una estatua que solo se mueve cuando nadie la mira.
 */
public class StillLifeEntity extends Monster {

    /** Velocidad base (zombie = 0.23). 0.30 es un poco más rápido que un jugador corriendo. */
    private static final double MOVE_SPEED = 0.30D;
    /** Distancia máxima a la que un jugador "congela" al mob al mirarlo. */
    private static final double WATCH_RANGE = 128.0D;
    /** cos(ángulo): 0.55 ≈ 57° a cada lado del centro de la mirada. */
    private static final double VIEW_COS = 0.55D;
    /** Distancia a la que mata (en bloques, inflando su hitbox). */
    private static final double KILL_REACH = 0.8D;

    private boolean frozen = false;
    private float frozenYaw, frozenBodyYaw, frozenHeadYaw, frozenPitch;

    public StillLifeEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60.0D)
                .add(Attributes.MOVEMENT_SPEED, MOVE_SPEED)
                .add(Attributes.FOLLOW_RANGE, 64.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D)
                .add(Attributes.ATTACK_DAMAGE, 1.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new StalkGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 10, false, false, null));
    }

    public boolean isFrozen() {
        return this.frozen;
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void tick() {
        if (!this.level().isClientSide) {
            boolean wasFrozen = this.frozen;
            this.frozen = this.isBeingWatched();

            if (this.frozen) {
                if (!wasFrozen) {
                    this.frozenYaw = this.getYRot();
                    this.frozenBodyYaw = this.yBodyRot;
                    this.frozenHeadYaw = this.getYHeadRot();
                    this.frozenPitch = this.getXRot();
                }
                this.haltMovement();
            }
        }

        super.tick();

        if (!this.level().isClientSide) {
            if (this.frozen) {
                // Congelado: misma posición y misma dirección de mirada, sin interpolación.
                this.haltMovement();
                this.setYRot(this.frozenYaw);
                this.yRotO = this.frozenYaw;
                this.yBodyRot = this.frozenBodyYaw;
                this.yBodyRotO = this.frozenBodyYaw;
                this.setYHeadRot(this.frozenHeadYaw);
                this.yHeadRotO = this.frozenHeadYaw;
                this.setXRot(this.frozenPitch);
                this.xRotO = this.frozenPitch;
            } else {
                this.tryInstantKill();
            }
        }
    }

    private void haltMovement() {
        this.getNavigation().stop();
        this.getMoveControl().setWantedPosition(this.getX(), this.getY(), this.getZ(), 0.0D);
        this.setSpeed(0.0F);
        this.setZza(0.0F);
        this.setXxa(0.0F);
        Vec3 v = this.getDeltaMovement();
        this.setDeltaMovement(0.0D, Math.min(v.y, 0.0D), 0.0D); // conserva la caída por gravedad
    }

    /** Si nadie lo ve y un jugador está pegado a él: muerte instantánea. */
    private void tryInstantKill() {
        for (Player p : this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(KILL_REACH))) {
            if (p.isCreative() || p.isSpectator() || !p.isAlive()) continue;
            p.hurt(this.damageSources().mobAttack(this), Float.MAX_VALUE);
            if (p.isAlive()) {
                p.kill(); // por si un tótem lo salvó: genericKill ignora tótems
            }
        }
    }

    // ------------------------------------------------------- visión del jugador

    private boolean isBeingWatched() {
        for (Player p : this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(WATCH_RANGE))) {
            if (p.isSpectator() || !p.isAlive()) continue;
            if (p.hasEffect(MobEffects.BLINDNESS)) continue; // ciego = no lo ve
            if (this.canPlayerSeeMe(p)) return true;
        }
        return false;
    }

    private boolean canPlayerSeeMe(Player p) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getViewVector(1.0F).normalize();
        // Se revisan varios puntos del cuerpo: ojos, torso y pies.
        double[] heights = {this.getEyeHeight(), this.getBbHeight() * 0.5D, 0.2D};
        for (double h : heights) {
            Vec3 target = new Vec3(this.getX(), this.getY() + h, this.getZ());
            Vec3 to = target.subtract(eye);
            double dist = to.length();
            if (dist < 1.0E-4D) return true;
            if (look.dot(to.scale(1.0D / dist)) < VIEW_COS) continue;
            HitResult hit = this.level().clip(new ClipContext(eye, target,
                    ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
            if (hit.getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    // -------------------------------------------------------------- inmortalidad

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // /kill y el vacío siempre funcionan (para que sea administrable).
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        // Solo una espada con Castigo puede dañarlo.
        if (this.isSmiteSword(source.getDirectEntity())) {
            return super.hurt(source, amount);
        }
        return false;
    }

    private boolean isSmiteSword(Entity attacker) {
        if (!(attacker instanceof LivingEntity living)) return false;
        ItemStack stack = living.getMainHandItem();
        if (!stack.is(ItemTags.SWORDS)) return false;
        Holder<Enchantment> smite = this.level().registryAccess()
                .registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(Enchantments.SMITE);
        return EnchantmentHelper.getItemEnchantmentLevel(smite, stack) > 0;
    }

    @Override
    public boolean isPushable() {
        return !this.frozen && super.isPushable();
    }

    @Override
    public boolean removeWhenFarAway(double distanceSqr) {
        return false;
    }

    // ------------------------------------------------------------------- goal

    /** Persigue al objetivo y se gira hacia él, pero solo cuando nadie lo mira. */
    private static class StalkGoal extends Goal {
        private final StillLifeEntity mob;

        StalkGoal(StillLifeEntity mob) {
            this.mob = mob;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !mob.frozen && mob.getTarget() != null && mob.getTarget().isAlive();
        }

        @Override
        public boolean canContinueToUse() {
            return this.canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null) return;

            // Se gira de golpe hacia el jugador (cuerpo, cabeza y pitch).
            double dx = target.getX() - mob.getX();
            double dz = target.getZ() - mob.getZ();
            double dy = target.getEyeY() - mob.getEyeY();
            float yaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
            float pitch = (float) (-(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * (180.0D / Math.PI)));
            mob.setYRot(yaw);
            mob.yBodyRot = yaw;
            mob.setYHeadRot(yaw);
            mob.setXRot(pitch);

            mob.getNavigation().moveTo(target, 1.0D);
        }

        @Override
        public void stop() {
            mob.getNavigation().stop();
        }
    }
}
