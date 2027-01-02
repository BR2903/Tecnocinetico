package com.bryanamaya.tecnocinetico.gear;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.custom.GuidedRocketEntity;
import com.bryanamaya.tecnocinetico.entity.custom.KineticGrenadeEntity;
import com.bryanamaya.tecnocinetico.entity.ship.CoreFighterEntity;
import com.bryanamaya.tecnocinetico.item.weapon.WeaponDamage;
import com.bryanamaya.tecnocinetico.item.weapon.WeaponTiers;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

/**
 * Tirador: lo que hacen las mejoras de {@link ExoTree} con las armas de fuego, y sus tres habilidades activas (tecla V):
 * Fuego a Discreción, Marcado y Salva de Micromisiles. Recarga, retroceso, dispersión y freno los da {@link ExoClass};
 * la Computadora, la Recarga en Carrera y el Recargador siguen en {@link ExoModuleEvents} y el cliente. Todo en el
 * servidor; el estado, en el {@link TacticalGear} de cada jugador.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class ExoShooterEvents {

    public static final float CALIBER = .10F, COMPUTER = .10F, HEADSHOT = .30F, SAVER = .20F, TRIGGER = .85F, TRIGGER_AUTO = .6F;
    public static final double COMPUTER_MIN = 15.0;
    public static final int FE = 600;
    public static final int BARRAGE_TICKS = 160;
    public static final float BARRAGE_DAMAGE = .20F, BARRAGE_RATE = .70F;
    public static final int MARK_TICKS = 200, MARK_MAX = 16;
    public static final double MARK_RADIUS = 32.0;
    public static final float MARK_DAMAGE = .40F;
    public static final int SALVO = 8, SALVO_EVERY = 2, SALVO_LIFE = 60;
    public static final double SALVO_RANGE = 32.0, SALVO_SPLASH = 2.5;
    public static final float SALVO_DAMAGE = 14.0F;

    private ExoShooterEvents() {}

    /** Micromisil: sin entidad, se mueve aquí y se ve por sus partículas. */
    public static final class Missile {
        final ServerLevel level;
        Vec3 pos = Vec3.ZERO, vel = Vec3.ZERO;
        LivingEntity target;
        final int side;
        int age;

        Missile(ServerLevel level, LivingEntity target, int side, int delay) {
            this.level = level;
            this.target = target;
            this.side = side;
            this.age = -delay;
        }
    }

    private static boolean running(Player p, TacticalGear g, ExoTree.Active a) {
        return p.level().getGameTime() < g.abilityUntil && g.abilityKind == a && ExoTree.active(g.get(TacticalGear.FRAME)) == a
                && ExoClass.SHOOTER.tier(p) > 0;
    }

    public static boolean barrage(Player p) {
        return TacticalGear.of(p).map(g -> running(p, g, ExoTree.Active.BARRAGE)).orElse(false);
    }

    // ------------------------------------------------------------------ lo que preguntan las armas

    /** ¿Este disparo no gasta munición? (Fuego a Discreción o suerte con el Ahorro). Las de tier 4 y 5 siempre gastan. */
    public static boolean freeShot(Player p, Item gun) {
        return WeaponTiers.required(gun) == null
                && (barrage(p) || ExoTree.has(p, ExoTree.Node.SAVER) && p.getRandom().nextFloat() < SAVER);
    }

    /** Espera entre disparos de las armas que no son automáticas. */
    public static int cooldown(Player p, int ticks) {
        return Math.max(2, Math.round(ticks * (ExoTree.has(p, ExoTree.Node.TRIGGER) ? TRIGGER : 1) * (barrage(p) ? BARRAGE_RATE : 1)));
    }

    /** Dispersión: el Gatillo Rápido cierra las ráfagas de las automáticas. */
    public static float spread(Player p, boolean auto) {
        return auto && ExoTree.has(p, ExoTree.Node.TRIGGER) ? TRIGGER_AUTO : 1.0F;
    }

    // ------------------------------------------------------------------ daño

    /** ¿Es un disparo de un arma del jugador? (balas, energía, granadas y cohetes; no las armas del caza). */
    private static boolean isShot(DamageSource src, Player p) {
        return !(p.getVehicle() instanceof CoreFighterEntity) && (src.is(WeaponDamage.BULLET) || src.is(WeaponDamage.ENERGY)
                || src.is(WeaponDamage.ANTIMATTER) || src.is(WeaponDamage.NUCLEAR)
                || src.getDirectEntity() instanceof KineticGrenadeEntity || src.getDirectEntity() instanceof GuidedRocketEntity);
    }

    /** ¿La línea de tiro pasa por la cabeza? (el cuarto de arriba, alrededor de los ojos). */
    private static boolean atHead(Player p, LivingEntity t) {
        AABB b = t.getBoundingBox();
        double low = Math.max(b.minY, t.getEyeY() - .13 * t.getBbHeight());
        Vec3 eye = p.getEyePosition();
        return new AABB(b.minX, low, b.minZ, b.maxX, b.maxY, b.maxZ).clip(eye, eye.add(p.getLookAngle().scale(256))).isPresent();
    }

    @SubscribeEvent
    public static void onShot(LivingHurtEvent event) {
        LivingEntity t = event.getEntity();
        DamageSource src = event.getSource();
        if (!(src.getEntity() instanceof ServerPlayer p) || t == p || ExoClass.SHOOTER.tier(p) <= 0 || !isShot(src, p)) {
            return;
        }
        TacticalGear g = TacticalGear.of(p).orElse(null);
        if (g == null) {
            return;
        }
        float bonus = ExoTree.has(p, ExoTree.Node.CALIBER) ? CALIBER : 0;
        if (ExoTree.has(p, ExoTree.Node.FIRE_COMPUTER) && p.distanceToSqr(t) >= COMPUTER_MIN * COMPUTER_MIN) {
            bonus += COMPUTER;
        }
        if (ExoTree.has(p, ExoTree.Node.HEADSHOT) && (src.is(WeaponDamage.BULLET) || src.is(WeaponDamage.ANTIMATTER)) && atHead(p, t)) {
            bonus += HEADSHOT;
            p.serverLevel().sendParticles(ParticleTypes.CRIT, t.getX(), t.getEyeY(), t.getZ(), 8, .2, .2, .2, .2);
            p.playNotifySound(SoundEvents.ARROW_HIT_PLAYER, SoundSource.PLAYERS, .4F, 1.5F);
        }
        if (running(p, g, ExoTree.Active.BARRAGE)) {
            bonus += BARRAGE_DAMAGE;
        } else if (running(p, g, ExoTree.Active.MARK) && g.marked.contains(t.getUUID())) {
            bonus += MARK_DAMAGE;
        }
        event.setAmount(event.getAmount() * (1 + bonus));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPierce(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer p && event.getEntity() != p && isShot(event.getSource(), p)
                && ExoTree.has(p, ExoTree.Node.ARMOR_PIERCING)) {
            ExoMeleeEvents.pierce(event);
        }
    }

    // ------------------------------------------------------------------ habilidad activa

    /** Tecla V con el marco del Tirador. Devuelve si se activó. */
    public static boolean activate(ServerPlayer p, TacticalGear g) {
        ExoTree.Active a = ExoTree.active(g.get(TacticalGear.FRAME));
        long now = p.level().getGameTime();
        if (a == ExoTree.Active.NONE) {
            p.displayClientMessage(Component.translatable("message.tecnocinetico.exo_no_ability"), true);
            return false;
        }
        if (ExoClass.SHOOTER.tier(p) <= 0 || now < g.abilityUntil) {
            return false;
        }
        if (now < g.abilityReadyAt) {
            p.displayClientMessage(Component.translatable("message.tecnocinetico.armor_ability_wait", (g.abilityReadyAt - now + 19) / 20), true);
            return false;
        }
        List<LivingEntity> foes = a == ExoTree.Active.MARK ? foes(p, MARK_RADIUS, false) : a == ExoTree.Active.SALVO ? foes(p, SALVO_RANGE, true) : List.of();
        if (a != ExoTree.Active.BARRAGE && foes.isEmpty()) {
            p.displayClientMessage(Component.translatable("message.tecnocinetico.exo_no_targets"), true);
            return false;                                                           // sin enemigos no se gasta
        }
        if (!p.getAbilities().instabuild && !g.drain(FE)) {
            p.displayClientMessage(Component.translatable("message.tecnocinetico.exo_low_battery", FE).withStyle(ChatFormatting.RED), true);
            return false;
        }
        g.abilityKind = a;
        ServerLevel level = p.serverLevel();
        switch (a) {
            case BARRAGE -> {
                g.abilityUntil = now + BARRAGE_TICKS;
                level.sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1.1, p.getZ(), 24, .4, .5, .4, .3);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 1.0F, 1.5F);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.IRON_DOOR_OPEN, SoundSource.PLAYERS, 1.0F, 1.4F);
            }
            case MARK -> {
                g.abilityUntil = now + MARK_TICKS;
                g.marked.clear();
                for (LivingEntity t : foes.subList(0, Math.min(MARK_MAX, foes.size()))) {
                    g.marked.add(t.getUUID());
                    t.addEffect(new MobEffectInstance(MobEffects.GLOWING, MARK_TICKS, 0, false, false), p);
                }
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SPYGLASS_USE, SoundSource.PLAYERS, 1.2F, .8F);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, .8F, 1.6F);
            }
            default -> {
                for (int i = 0; i < SALVO; i++) {
                    g.missiles.add(new Missile(level, foes.get(i % foes.size()), i % 2 == 0 ? 1 : -1, i * SALVO_EVERY));
                }
            }
        }
        g.abilityReadyAt = Math.max(now, g.abilityUntil) + a.cooldown;
        ExoMeleeEvents.sync(p, g);
        return true;
    }

    /** Enemigos cerca, del más cercano al más lejano; {@code ahead}: solo los que están delante y a la vista. */
    private static List<LivingEntity> foes(ServerPlayer p, double radius, boolean ahead) {
        List<LivingEntity> out = new ArrayList<>(p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(radius),
                t -> p.distanceToSqr(t) <= radius * radius && ExoMeleeEvents.foe(p, t) && (!ahead || p.hasLineOfSight(t)
                        && t.getBoundingBox().getCenter().subtract(p.getEyePosition()).normalize().dot(p.getLookAngle()) > .5)));
        out.sort(Comparator.comparingDouble(p::distanceToSqr));
        return out;
    }

    /** Cada tick, desde {@link ExoModuleEvents}. */
    public static void tick(ServerPlayer p, TacticalGear g) {
        if (!g.missiles.isEmpty()) {
            fly(p, g);
        }
        if (g.abilityUntil <= 0 || g.abilityKind.exoClass() != ExoClass.SHOOTER) {
            return;
        }
        long now = p.level().getGameTime();
        if (!p.isAlive() || !running(p, g, g.abilityKind)) {
            g.abilityUntil = 0;
            g.marked.clear();
            ExoMeleeEvents.sync(p, g);
        } else if (g.abilityKind == ExoTree.Active.BARRAGE && now % 4 == 0) {
            p.serverLevel().sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1.1, p.getZ(), 2, .35, .4, .35, .05);
            p.serverLevel().sendParticles(ParticleTypes.SMOKE, p.getX(), p.getY() + 1.4, p.getZ(), 1, .25, .2, .25, .01);
        }
    }

    private static void fly(ServerPlayer p, TacticalGear g) {
        for (Iterator<Missile> it = g.missiles.iterator(); it.hasNext(); ) {
            Missile m = it.next();
            if (m.level != p.level() || !p.isAlive() || m.age > SALVO_LIFE) {
                it.remove();
                continue;
            }
            if (m.age++ < 0) {
                continue;                                                           // aún en el lanzador del hombro
            }
            if (m.age == 1) {
                Vec3 look = p.getLookAngle(), right = Vec3.directionFromRotation(0, p.getYRot() + 90);
                m.pos = p.position().add(0, 1.55, 0).add(right.scale(.45 * m.side));
                m.vel = look.scale(.5).add(right.scale(.25 * m.side)).add(0, .45, 0);
                m.level.playSound(null, m.pos.x, m.pos.y, m.pos.z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, .7F, 1.5F);
            }
            if (!m.target.isAlive()) {
                LivingEntity next = m.level.getEntitiesOfClass(LivingEntity.class, new AABB(m.pos, m.pos).inflate(12), t -> ExoMeleeEvents.foe(p, t))
                        .stream().min(Comparator.comparingDouble(t -> t.distanceToSqr(m.pos))).orElse(null);
                if (next != null) {
                    m.target = next;
                }
            }
            if (m.target.isAlive()) {                                                // gira cada vez más fuerte: no se queda dando vueltas
                Vec3 want = m.target.getBoundingBox().getCenter().subtract(m.pos).normalize().scale(1.3);
                m.vel = m.vel.lerp(want, Math.min(1, .10 + m.age * .03));
            }
            Vec3 to = m.pos.add(m.vel);
            HitResult wall = m.level.clip(new ClipContext(m.pos, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            Vec3 end = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation();
            boolean hit = m.target.isAlive() && (m.target.getBoundingBox().inflate(.35).contains(m.pos) || m.target.getBoundingBox().inflate(.35).clip(m.pos, end).isPresent());
            m.level.sendParticles(ParticleTypes.FLAME, m.pos.x, m.pos.y, m.pos.z, 1, 0, 0, 0, 0);
            m.level.sendParticles(ParticleTypes.SMOKE, (m.pos.x + end.x) / 2, (m.pos.y + end.y) / 2, (m.pos.z + end.z) / 2, 2, .03, .03, .03, 0);
            m.pos = end;
            if (hit || wall.getType() != HitResult.Type.MISS) {
                burst(p, m, hit);
                it.remove();
            }
        }
    }

    private static void burst(ServerPlayer p, Missile m, boolean hit) {
        Vec3 c = hit ? m.target.getBoundingBox().getCenter() : m.pos;
        m.level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        m.level.sendParticles(ParticleTypes.LAVA, c.x, c.y, c.z, 4, .2, .2, .2, 0);
        m.level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, .6F, 1.5F);
        for (LivingEntity t : m.level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(SALVO_SPLASH), t -> ExoMeleeEvents.foe(p, t))) {
            boolean direct = hit && t == m.target;
            if (direct || t.getBoundingBox().getCenter().distanceTo(c) <= SALVO_SPLASH + t.getBbWidth() * .5) {
                t.invulnerableTime = 0;
                t.hurt(WeaponDamage.energy(m.level, p), direct ? SALVO_DAMAGE : SALVO_DAMAGE * .5F);
            }
        }
    }
}
