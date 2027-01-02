package com.bryanamaya.tecnocinetico.gear;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.end.NetworkHack;
import com.bryanamaya.tecnocinetico.entity.custom.PracticeDummyEntity;
import com.bryanamaya.tecnocinetico.entity.custom.SingularityEntity;
import com.bryanamaya.tecnocinetico.network.ModNetwork;
import com.bryanamaya.tecnocinetico.util.ParticleShapes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.CombatRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;

/**
 * Combatiente: lo que hacen las mejoras de {@link ExoTree} al golpear y al recibir golpes, y sus tres habilidades
 * activas (tecla V). Los atributos (armadura, vida, velocidades, empuje, alcance) los pone {@link ExoClassEvents}; los
 * Puños Hidráulicos, las Placas y la Adrenalina siguen en {@link ExoModuleEvents}. Todo en el servidor; el estado, en el
 * {@link TacticalGear} de cada jugador.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class ExoMeleeEvents {

    public static final float BASE_DAMAGE = .10F, STRENGTH = .10F, STREAK_STEP = .05F, FURY_DAMAGE = .40F;
    public static final float PIERCE = .25F, LEECH = .10F, FURY_LEECH = .15F, MAX_HEAL = 4.0F;
    public static final int STREAK_MAX = 5, STREAK_TICKS = 80;
    public static final int FURY_TICKS = 200, FURY_FE = 600;
    public static final int UNSTOPPABLE_TICKS = 160, UNSTOPPABLE_FE = 600;
    public static final float UNSTOPPABLE_CUT = .80F, WAVE_BASE = 8.0F, WAVE_SHARE = .5F, WAVE_MAX = 40.0F;
    public static final double WAVE_RADIUS = 5.0;
    public static final int METEOR_FE = 400, METEOR_TIMEOUT = 100;
    public static final double METEOR_RANGE = 20.0, METEOR_RADIUS = 6.0;
    public static final float METEOR_DAMAGE = 30.0F;

    private static final DustParticleOptions FURY_DUST = new DustParticleOptions(new Vector3f(.95F, .32F, .08F), 1.1F);
    private static final DustParticleOptions STEEL_DUST = new DustParticleOptions(new Vector3f(.62F, .66F, .72F), 1.2F);

    private ExoMeleeEvents() {}

    public static boolean isMelee(DamageSource src, Player p) {
        return src.is(DamageTypes.PLAYER_ATTACK) && src.getDirectEntity() == p;
    }

    private static boolean running(Player p, TacticalGear g, ExoTree.Active a) {
        return p.level().getGameTime() < g.abilityUntil && g.abilityKind == a && ExoTree.active(g.get(TacticalGear.FRAME)) == a && ExoClass.MELEE.tier(p) > 0;
    }

    public static boolean fury(Player p) {
        return TacticalGear.of(p).map(g -> running(p, g, ExoTree.Active.FURY)).orElse(false);
    }

    public static boolean unstoppable(Player p) {
        return TacticalGear.of(p).map(g -> running(p, g, ExoTree.Active.UNSTOPPABLE)).orElse(false);
    }

    // ------------------------------------------------------------------ golpes

    @SubscribeEvent
    public static void onHit(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || event.getEntity() == p || !isMelee(event.getSource(), p)
                || ExoClass.MELEE.tier(p) <= 0) {
            return;
        }
        TacticalGear g = TacticalGear.of(p).orElse(null);
        if (g == null) {
            return;
        }
        float bonus = BASE_DAMAGE + (ExoTree.has(p, ExoTree.Node.STRENGTH) ? STRENGTH : 0) + (running(p, g, ExoTree.Active.FURY) ? FURY_DAMAGE : 0);
        if (ExoTree.has(p, ExoTree.Node.STREAK)) {
            long now = p.level().getGameTime();
            if (now >= g.streakUntil) {
                g.streak = 0;
            }
            bonus += g.streak * STREAK_STEP;
            if (now != g.streakAt) {                                                 // un barrido a varios cuenta una vez
                g.streak = Math.min(STREAK_MAX, g.streak + 1);
                g.streakAt = now;
                g.streakUntil = now + STREAK_TICKS;
                sync(p, g);
            }
        }
        event.setAmount(event.getAmount() * (1 + bonus));
        ExoClass.use(p, ExoClass.USE_FE);
    }

    /** Perforación: compensa la parte de la armadura que el golpe ignora. Al final, con el daño ya decidido. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPierce(LivingHurtEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer p && event.getEntity() != p && isMelee(event.getSource(), p)
                && ExoTree.has(p, ExoTree.Node.PIERCE)) {
            pierce(event);
        }
    }

    /** El golpe ignora {@link #PIERCE} de la armadura del objetivo. */
    static void pierce(LivingHurtEvent event) {
        LivingEntity t = event.getEntity();
        if (t.getArmorValue() > 0 && !event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) {
            float tough = (float) t.getAttributeValue(Attributes.ARMOR_TOUGHNESS), d = event.getAmount();
            float full = CombatRules.getDamageAfterAbsorb(d, t.getArmorValue(), tough);
            if (full > 0) {
                event.setAmount(d * CombatRules.getDamageAfterAbsorb(d, t.getArmorValue() * (1 - PIERCE), tough) / full);
            }
        }
    }

    /** Inamovible: casi todo el daño se guarda para la onda del final. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onVictim(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            TacticalGear.of(p).filter(g -> running(p, g, ExoTree.Active.UNSTOPPABLE)).ifPresent(g -> {
                float cut = event.getAmount() * UNSTOPPABLE_CUT;
                g.absorbed += cut;
                event.setAmount(event.getAmount() - cut);
                p.serverLevel().sendParticles(ParticleTypes.CRIT, p.getX(), p.getY() + 1, p.getZ(), 10, .35, .5, .35, .25);
                p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, .25F, 1.7F);
            });
        }
    }

    /** Daño ya aplicado: Recuperación y Furia curan, y los golpes rápidos no se pierden en la inmunidad tras el golpe. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDealt(LivingDamageEvent event) {
        LivingEntity t = event.getEntity();
        if (!(event.getSource().getEntity() instanceof ServerPlayer p) || t == p || !isMelee(event.getSource(), p) || event.getAmount() <= 0) {
            return;
        }
        boolean fury = fury(p);
        if (fury || ExoTree.has(p, ExoTree.Node.PISTONS)) {
            t.invulnerableTime = Math.min(t.invulnerableTime, 15);                  // como los Guantes Cinéticos
        }
        float share = (ExoTree.has(p, ExoTree.Node.LEECH) ? LEECH : 0) + (fury ? FURY_LEECH : 0);
        if (share > 0 && p.getHealth() < p.getMaxHealth()) {
            p.heal(Math.min(MAX_HEAL, Math.min(event.getAmount(), t.getHealth()) * share));
        }
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && TacticalGear.of(p).map(g -> g.meteorTicks >= 0).orElse(false)) {
            event.setCanceled(true);                                                // la caída la paga el suelo
        }
    }

    // ------------------------------------------------------------------ habilidad activa

    /** Tecla V con el marco del Combatiente. Devuelve si se activó. */
    public static boolean activate(ServerPlayer p, TacticalGear g) {
        ExoTree.Active a = ExoTree.active(g.get(TacticalGear.FRAME));
        long now = p.level().getGameTime();
        if (a == ExoTree.Active.NONE) {
            p.displayClientMessage(Component.translatable("message.tecnocinetico.exo_no_ability"), true);
            return false;
        }
        if (ExoClass.MELEE.tier(p) <= 0 || now < g.abilityUntil || g.meteorTicks >= 0) {
            return false;
        }
        if (now < g.abilityReadyAt) {
            p.displayClientMessage(Component.translatable("message.tecnocinetico.armor_ability_wait", (g.abilityReadyAt - now + 19) / 20), true);
            return false;
        }
        Vec3 leap = null;
        if (a == ExoTree.Active.METEOR) {
            if (p.isPassenger() || p.isFallFlying() || p.isInWater() || p.isInLava()) {
                return false;
            }
            leap = leap(p, target(p));
        }
        int fe = a == ExoTree.Active.FURY ? FURY_FE : a == ExoTree.Active.UNSTOPPABLE ? UNSTOPPABLE_FE : METEOR_FE;
        if (!p.getAbilities().instabuild && !g.drain(fe)) {
            p.displayClientMessage(Component.translatable("message.tecnocinetico.exo_low_battery", fe).withStyle(ChatFormatting.RED), true);
            return false;
        }
        g.abilityKind = a;
        ServerLevel level = p.serverLevel();
        switch (a) {
            case FURY -> {
                g.abilityUntil = now + FURY_TICKS;
                g.abilityReadyAt = g.abilityUntil + a.cooldown;
                level.sendParticles(ParticleTypes.LAVA, p.getX(), p.getY() + 1, p.getZ(), 14, .3, .5, .3, 0);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, .8F, 1.3F);
            }
            case UNSTOPPABLE -> {
                g.abilityUntil = now + UNSTOPPABLE_TICKS;
                g.abilityReadyAt = g.abilityUntil + a.cooldown;
                g.absorbed = 0;
                ParticleShapes.ring(level, STEEL_DUST, p.position().add(0, .2, 0), 1.2, 24);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PISTON_CONTRACT, SoundSource.PLAYERS, 1.2F, .5F);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, .6F, .7F);
            }
            default -> {
                g.meteorTicks = 0;
                g.abilityReadyAt = now + a.cooldown;
                p.setDeltaMovement(leap);
                p.hurtMarked = true;                                                // el salto lo mueve el cliente del jugador
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, p.getX(), p.getY() + .1, p.getZ(), 12, .4, .05, .4, .03);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 1.3F, .5F);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0F, .6F);
            }
        }
        ExoClassEvents.apply(p);
        sync(p, g);
        return true;
    }

    /** Cada tick, desde {@link ExoModuleEvents}. */
    public static void tick(ServerPlayer p, TacticalGear g) {
        long now = p.level().getGameTime();
        if (g.abilityUntil > 0 && g.abilityKind.exoClass() == ExoClass.MELEE) {
            ExoTree.Active a = g.abilityKind;
            boolean powered = ExoTree.active(g.get(TacticalGear.FRAME)) == a && ExoClass.MELEE.tier(p) > 0 && p.isAlive();
            if (!powered || now >= g.abilityUntil) {                                 // sin batería, con EMP o sin marco se corta sin onda
                g.abilityUntil = 0;
                if (powered && a == ExoTree.Active.UNSTOPPABLE) {
                    wave(p, g.absorbed);
                }
                g.absorbed = 0;
                ExoClassEvents.apply(p);
                sync(p, g);
            } else if (now % 3 == 0) {
                DustParticleOptions dust = a == ExoTree.Active.FURY ? FURY_DUST : STEEL_DUST;
                p.serverLevel().sendParticles(dust, p.getX(), p.getY() + 1, p.getZ(), 4, .35, .55, .35, 0);
                if (a == ExoTree.Active.FURY) {
                    p.serverLevel().sendParticles(ParticleTypes.SMALL_FLAME, p.getX(), p.getY() + 1, p.getZ(), 2, .35, .5, .35, .01);
                } else if (now % 12 == 0) {
                    ParticleShapes.ring(p.serverLevel(), STEEL_DUST, p.position().add(0, .1, 0), .9, 16);
                }
            }
        }
        if (g.meteorTicks >= 0) {
            g.meteorTicks++;
            p.serverLevel().sendParticles(ParticleTypes.SMOKE, p.getX(), p.getY() + .3, p.getZ(), 4, .2, .2, .2, .01);
            if (g.meteorTicks > 3 && p.onGround()) {
                impact(p);
                g.meteorTicks = -1;
            } else if (g.meteorTicks > METEOR_TIMEOUT || p.isInWater() || p.isInLava() || p.isPassenger() || p.isFallFlying() || !p.isAlive()) {
                g.meteorTicks = -1;
            }
        }
    }

    /** Punto al que se salta: el enemigo o el bloque que mira, hasta {@link #METEOR_RANGE}; al cielo, hacia delante. */
    private static Vec3 target(ServerPlayer p) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle(), end = eye.add(look.scale(METEOR_RANGE));
        BlockHitResult block = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, p));
        Vec3 stop = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        EntityHitResult e = ProjectileUtil.getEntityHitResult(p.level(), p, eye, stop, new AABB(eye, stop).inflate(1),
                t -> t instanceof LivingEntity l && foe(p, l), .4F);
        if (e != null) {
            return e.getEntity().position();
        }
        if (block.getType() == HitResult.Type.MISS) {
            return new Vec3(end.x, p.getY(), end.z);
        }
        return block.getDirection().getStepY() > 0 ? stop : stop.subtract(look.multiply(1, 0, 1).scale(.6));
    }

    /**
     * Velocidad inicial para caer en {@code to}. Repite las cuentas del movimiento del jugador: gravedad 0,08, freno
     * vertical 0,98 y horizontal 0,91 (el primer tick, aún en el suelo, 0,546).
     */
    private static Vec3 leap(Player p, Vec3 to) {
        double dx = to.x - p.getX(), dz = to.z - p.getZ(), dy = Math.max(-40, Math.min(14, to.y - p.getY()));
        double rise = Math.max(3.5, dy + 2.0), vy = .5;
        while (vy < 2.5 && apex(vy) < rise) {
            vy += .05;
        }
        int ticks = 0;
        for (double y = 0, v = vy; ticks < 90 && !(v < 0 && y <= dy); ticks++) {
            y += v;
            v = (v - .08) * .98;
        }
        double path = 1, f = p.onGround() ? .546 : .91;
        for (int i = 1; i < ticks; i++) {
            path += f;
            f *= .91;
        }
        double vx = dx / path, vz = dz / path, h = Math.sqrt(vx * vx + vz * vz), cut = h > 3.6 ? 3.6 / h : 1;
        return new Vec3(vx * cut, vy, vz * cut);
    }

    private static double apex(double v) {
        double y = 0;
        while (v > 0) {
            y += v;
            v = (v - .08) * .98;
        }
        return y;
    }

    private static void impact(ServerPlayer p) {
        ServerLevel level = p.serverLevel();
        Vec3 c = p.position();
        p.fallDistance = 0;
        BlockPos below = BlockPos.containing(c.x, c.y - .2, c.z);
        BlockState ground = level.getBlockState(below);
        if (ground.isAir()) {
            ground = Blocks.STONE.defaultBlockState();
        }
        var debris = new BlockParticleOption(ParticleTypes.BLOCK, ground);
        level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + .3, c.z, 3, .8, .1, .8, 0);
        level.sendParticles(debris, c.x, c.y + .2, c.z, 80, 1.5, .2, 1.5, .3);
        ParticleShapes.disk(level, debris, c.add(0, .15, 0), 1.5, METEOR_RADIUS, 1.5, 24, 2, .1, .3, .1, .15);
        ParticleShapes.ring(level, ParticleTypes.CAMPFIRE_COSY_SMOKE, c.add(0, .15, 0), METEOR_RADIUS * .6, 20);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.2F, .7F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, .7F, .5F);
        blast(p, METEOR_RADIUS, METEOR_DAMAGE, .5);
    }

    private static void wave(ServerPlayer p, float absorbed) {
        ServerLevel level = p.serverLevel();
        Vec3 c = p.position().add(0, .3, 0);
        for (double r = 1; r <= WAVE_RADIUS; r++) {
            ParticleShapes.ring(level, STEEL_DUST, c, r, (int) (r * 12));
        }
        level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + .5, c.z, 1, 0, 0, 0, 0);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.IRON_GOLEM_DAMAGE, SoundSource.PLAYERS, 1.2F, .5F);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, .7F, 1.3F);
        blast(p, WAVE_RADIUS, Math.min(WAVE_MAX, WAVE_BASE + absorbed * WAVE_SHARE), .25);
    }

    /** Golpe en área a los enemigos: todo el daño en el centro, la mitad en el borde; los aparta. */
    private static void blast(ServerPlayer p, double radius, float damage, double lift) {
        Vec3 c = p.position();
        for (LivingEntity t : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(radius, 2.5, radius), t -> foe(p, t))) {
            Vec3 d = t.position().subtract(c).multiply(1, 0, 1);
            double dist = Math.max(0, d.length() - t.getBbWidth() * .5);
            if (dist > radius) {
                continue;
            }
            t.invulnerableTime = 0;
            if (t.hurt(p.damageSources().playerAttack(p), (float) (damage * (1 - .5 * dist / radius)))) {
                double k = 1 - t.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                if (k > 0 && !SingularityEntity.boss(t)) {
                    Vec3 dir = d.lengthSqr() < 1e-4 ? Vec3.ZERO : d.normalize();
                    t.push(dir.x * .6 * k, lift * k, dir.z * .6 * k);
                    t.hurtMarked = true;
                }
            }
        }
    }

    /** Solo enemigos: ni jugadores, ni mascotas, ni máquinas controladas, ni animales tranquilos. */
    public static boolean foe(Player p, LivingEntity t) {
        return t != p && t.isAlive() && (t instanceof Enemy || t instanceof PracticeDummyEntity || t instanceof Mob m && m.getTarget() instanceof Player)
                && !NetworkHack.hacked(t) && !(t instanceof TamableAnimal a && a.isTame()) && !t.hasPassenger(e -> e instanceof Player);
    }

    // ------------------------------------------------------------------ indicador del cliente

    static void sync(ServerPlayer p, TacticalGear g) {
        if (p.connection == null || p instanceof net.minecraftforge.common.util.FakePlayer) {
            return;
        }
        long now = p.level().getGameTime();
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new ModNetwork.ExoAbilityStatePacket(
                (int) Math.max(0, g.abilityUntil - now), (int) Math.max(0, g.abilityReadyAt - now), now < g.streakUntil ? g.streak : 0));
    }
}
