package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.effect.InertiaAnchorEffect;
import com.bryanamaya.tecnocinetico.effect.ModEffects;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.bryanamaya.tecnocinetico.network.WeaponEffectPacket;
import com.bryanamaya.tecnocinetico.particle.ModParticles;
import com.bryanamaya.tecnocinetico.rules.FriendlyFire;
import com.bryanamaya.tecnocinetico.sound.ModSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/**
 * Escopeta de Gravedad (tier 3): suelta un anillo de gravedad aumentada (cono de 22°, 18 bloques) con Cartuchos de Inercita.
 * Hiere a los de tierra y los frena; a los voladores los tira al suelo ({@link InertiaAnchorEffect Lastre de Inercia}) y se
 * llevan otro golpe al estrellarse. Un jefe volador solo baja un momento, y no otra vez hasta {@link #BOSS_REST} ticks después.
 */
public class GravityShotgunItem extends LongGunItem {

    public static final float SMASH = 14.0F;
    public static final int PRESSED = 60, BOSS_PRESSED = 10, BOSS_REST = 120, MAX_TARGETS = 15;
    private static final double CONE_COS = Math.cos(Math.toRadians(22));
    private static final String BOSS_NEXT = "TecnoGravityNext";

    public GravityShotgunItem(Stats stats, Properties properties) {
        super(WeaponModule.Family.HEAVY, Action.PUMP, stats, properties);               // sin módulos propios por ahora
    }

    /** ¿Está volando? Mobs sin gravedad o voladores, y jugadores con élitros. */
    public static boolean flying(LivingEntity e) {
        if (e.onGround() || e.isInWater()) {
            return false;
        }
        return e instanceof Player p ? p.isFallFlying() || p.getAbilities().flying && !p.isCreative()
                : e.isNoGravity() || e instanceof FlyingMob || e instanceof FlyingAnimal || e instanceof Blaze
                || e instanceof Mob m && m.getMoveControl() instanceof FlyingMoveControl;                 // p. ej. el Wither
    }

    @Override
    protected void shoot(Level level, ServerPlayer player, ItemStack gun, boolean aiming, float charge) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        double range = range(gun);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().expandTowards(look.scale(range)).inflate(range * 0.45),
                        t -> t != player && t.isAlive() && !t.isSpectator() && !player.isPassengerOfSameVehicle(t) && !t.hasPassenger(player)
                                && reaches(level, player, eye, look, range, t) && !FriendlyFire.blocks(player, t))
                .stream().sorted(Comparator.comparingDouble(t -> t.distanceToSqr(player))).limit(MAX_TARGETS).toList();
        int hits = 0;
        for (LivingEntity t : targets) {
            float dmg = (float) (damage(gun) * (1.0 - 0.5 * t.getBoundingBox().getCenter().distanceTo(eye) / range));
            t.invulnerableTime = 0;
            if (t.hurt(WeaponDamage.energy(level, player), dmg)) {
                hits++;
                press((ServerLevel) level, t, player);
            }
        }
        if (hits > 0) {
            player.playNotifySound(ModSounds.PISTOL_HIT.get(), SoundSource.PLAYERS, 0.6F, 0.6F);
        }
        WeaponEffects.send(player, gun, aiming, WeaponEffectPacket.GRAVITY, eye.add(look.scale(range)), false);
    }

    private static boolean reaches(Level level, Player player, Vec3 eye, Vec3 look, double range, LivingEntity t) {
        Vec3 to = t.getBoundingBox().getCenter().subtract(eye);
        double d = to.length();
        // de muy cerca el cono es más estrecho que el propio enemigo: basta con que la mirada lo toque
        boolean inside = d > 1e-3 && to.scale(1 / d).dot(look) >= CONE_COS
                || t.getBoundingBox().inflate(0.4).clip(eye, eye.add(look.scale(range))).isPresent();
        return inside && d <= range + t.getBbWidth() / 2 && level.clip(new ClipContext(eye, eye.add(to), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    /** Jefes (los del mod no retroceden con nada) y máquinas ancladas. */
    public static boolean unmovable(LivingEntity t) {
        return !t.canChangeDimensions() || t.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) >= 1.0D;
    }

    private static void press(ServerLevel level, LivingEntity t, Player shooter) {
        // jefes (los del mod no retroceden con nada) y máquinas ancladas; estas últimas no se mueven: solo el daño
        boolean flying = flying(t), boss = unmovable(t);
        if (t.getAttributeValue(Attributes.MOVEMENT_SPEED) <= 0) {
            return;
        }
        if (boss) {
            long now = level.getGameTime();
            if (!flying || t.getPersistentData().getLong(BOSS_NEXT) > now && t.getPersistentData().getLong(BOSS_NEXT) <= now + BOSS_REST) {
                return;
            }
            t.getPersistentData().putLong(BOSS_NEXT, now + BOSS_REST);
        }
        t.addEffect(new MobEffectInstance(ModEffects.INERTIA_ANCHOR.get(), boss ? BOSS_PRESSED : PRESSED, 1, false, false, true), shooter);
        if (flying && !boss && !(t instanceof Player)) {
            InertiaAnchorEffect.smashOnLanding(t, SMASH);
        }
        if (flying) {                                                                   // un anillo que lo empuja desde arriba
            level.sendParticles(ModParticles.GRAVITY_RING.get(), t.getX(), t.getY() + t.getBbHeight() + 0.6, t.getZ(), 0, 0, -1, 0, 0.3);
        }
    }
}
