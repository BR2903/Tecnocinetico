package com.bryanamaya.tecnocinetico.entity.custom;

import com.bryanamaya.tecnocinetico.entity.corrupted.CorruptedGunnerEntity.Weapon;
import com.bryanamaya.tecnocinetico.sound.ModSounds;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.function.Supplier;

/**
 * Disparo con armas del mod para mobs humanos (Tirador Corrupto, bandidos): acercarse hasta su distancia preferida,
 * moverse de lado y disparar según el arma (pistola en ráfagas de 2, escopeta de 6 perdigones, rifle cargado con línea
 * roja que se fija antes del disparo). {@code ally}: clase a la que no dispara (los de su bando).
 */
public class GunAttackGoal extends Goal {
    private int cooldown = 20, shotsLeft, shotTimer, charge, seeTime, strafeTime;
    private boolean strafeLeft;
    private Vec3 lockPoint = Vec3.ZERO;

    private final PathfinderMob mob;
    private final Supplier<Weapon> weapon;
    private final Class<?> ally;
    /** Multiplicador de daño (el Cabecilla pega más) y si se queda en su puesto (francotirador en su torre). */
    private float damage = 1.0F;
    private boolean holdPosition;

    public GunAttackGoal(PathfinderMob mob, Supplier<Weapon> weapon, Class<?> ally) {
        this.mob = mob;
        this.weapon = weapon;
        this.ally = ally;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public GunAttackGoal damage(float multiplier) {
        this.damage = multiplier;
        return this;
    }

    public GunAttackGoal holdPosition() {
        this.holdPosition = true;
        return this;
    }

    @Override
    public boolean canUse() {
        LivingEntity t = mob.getTarget();
        return t != null && t.isAlive();
    }

    @Override
    public void start() {
        mob.setAggressive(true);
    }

    @Override
    public void stop() {
        mob.setAggressive(false);
        charge = 0;
        shotsLeft = 0;
        mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity t = mob.getTarget();
        if (t == null) {
            return;
        }
        Weapon w = weapon.get();
        double range = w == Weapon.SHOTGUN ? 10.0D : w == Weapon.RIFLE ? 30.0D : 18.0D;
        double keep = w == Weapon.SHOTGUN ? 4.0D : w == Weapon.RIFLE ? 16.0D : 9.0D;
        double dist = mob.distanceTo(t);
        boolean see = mob.getSensing().hasLineOfSight(t);
        seeTime = see ? seeTime + 1 : 0;
        mob.getLookControl().setLookAt(t, 30.0F, 30.0F);

        // movimiento
        if (holdPosition) {
            mob.getNavigation().stop();                                     // en su puesto: solo gira y dispara
        } else if (!see || dist > range * 0.85D) {
            com.bryanamaya.tecnocinetico.util.Chase.moveTo(mob, t, 1.05D);
        } else {
            mob.getNavigation().stop();
            if (++strafeTime > 25 + mob.getRandom().nextInt(30)) {
                strafeLeft = !strafeLeft;
                strafeTime = 0;
            }
            float forward = dist > keep + 3 ? 0.4F : dist < keep - 2 ? -0.5F : 0.0F;
            mob.getMoveControl().strafe(forward, strafeLeft ? 0.45F : -0.45F);
            mob.lookAt(t, 30.0F, 30.0F);
        }

        // disparo
        if (cooldown > 0) {
            cooldown--;
        }
        Vec3 muzzle = mob.getEyePosition().subtract(0, 0.25, 0).add(mob.getViewVector(1.0F).scale(0.6));
        if (charge > 0) {                                                   // rifle: carga con aviso
            charge++;
            if (charge <= 22) {
                lockPoint = CoreShots.aimPoint(t);                          // sigue... y se fija los últimos 8 ticks
            }
            if (charge % 2 == 0) {
                CoreShots.laser(mob, muzzle, lockPoint.add(lockPoint.subtract(muzzle).normalize().scale(3)));
            }
            if (charge >= 30) {
                CoreShots.fire(mob, muzzle, lockPoint.subtract(muzzle), range + 4, 11.0F * damage, 0.0,
                        ally, true);
                mob.playSound(ModSounds.PISTOL_FIRE.get(), 1.6F, 0.55F);
                mob.swing(InteractionHand.MAIN_HAND);
                charge = 0;
                cooldown = 45;
            }
            return;
        }
        if (shotsLeft > 0) {                                                // pistola: ráfaga
            if (--shotTimer <= 0) {
                CoreShots.fire(mob, muzzle, CoreShots.aimPoint(t).subtract(muzzle), range + 4, 3.0F * damage,
                        3.5, ally, false);
                mob.playSound(ModSounds.PISTOL_FIRE.get(), 1.0F, 1.1F + mob.getRandom().nextFloat() * 0.15F);
                mob.swing(InteractionHand.MAIN_HAND);
                shotsLeft--;
                shotTimer = 4;
            }
            return;
        }
        if (cooldown > 0 || !see || seeTime < 8 || dist > range) {
            return;
        }
        switch (w) {
            case PISTOL -> {
                shotsLeft = 2;
                shotTimer = 0;
                cooldown = 26;
            }
            case SHOTGUN -> {
                for (int i = 0; i < 6; i++) {
                    CoreShots.fire(mob, muzzle, CoreShots.aimPoint(t).subtract(muzzle), range + 2, 2.0F * damage,
                            7.0, ally, false);
                }
                mob.playSound(ModSounds.PISTOL_FIRE.get(), 1.5F, 0.7F);
                mob.swing(InteractionHand.MAIN_HAND);
                cooldown = 40;
            }
            case RIFLE -> {
                charge = 1;
                lockPoint = CoreShots.aimPoint(t);
                mob.playSound(ModSounds.SENTRY_TURRET_CHARGE.get(), 0.6F, 1.7F);
            }
        }
    }
}
