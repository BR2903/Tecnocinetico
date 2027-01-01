package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.bryanamaya.tecnocinetico.particle.ModParticles;
import com.bryanamaya.tecnocinetico.rules.WaterBallistics;
import com.bryanamaya.tecnocinetico.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Rifle de Riel (tier 3): mantener el clic carga el disparo (1,5 s); al soltar dispara una Bala de Riel con un
 * daño proporcional a la carga (mínimo 30 %). Atraviesa hasta 4 enemigos (cada uno quita un 25 % al siguiente) y
 * bloques blandos (cristal, hojas, lana, plantas...). Se detiene en el primer bloque duro.
 */
public class RailRifleItem extends LongGunItem {

    public static final int CHARGE_TICKS = 30;
    public static final float MIN_CHARGE = 0.3F;
    private static final int MAX_PIERCE = 4, MAX_SOFT_BLOCKS = 6;

    public RailRifleItem(Stats stats, Properties properties) {
        super(WeaponModule.Family.RAIL, Action.CHARGE, stats, properties);
    }

    /** Mira telescópica integrada: al apuntar se mira por el visor (como el francotirador). */
    @Override
    protected boolean integratedScope() {
        return true;
    }

    /** Ticks para la carga completa (Condensadores Rápidos: 20). */
    public static int chargeTicks(ItemStack gun) {
        return WeaponModule.has(gun, WeaponModule.QUICK_CAPACITORS) ? 20 : CHARGE_TICKS;
    }

    @Override
    public int fullCharge(ItemStack gun) {
        return chargeTicks(gun);
    }

    @Override
    public float minCharge() {
        return MIN_CHARGE;
    }

    /** Bloque que la bala atraviesa (casi sin dureza). */
    public static boolean soft(BlockState st, Level level, BlockPos pos) {
        float h = st.getDestroySpeed(level, pos);
        return h >= 0 && h < 1.0F;
    }

    /** El proyectil de riel apenas nota el agua: es el arma de fuego de largo alcance bajo el mar. */
    @Override
    protected WaterBallistics.Loss waterLoss(ItemStack gun) {
        return WaterBallistics.RAIL;
    }

    @Override
    protected void shoot(Level level, ServerPlayer player, ItemStack gun, boolean aiming, float charge) {
        charge = Math.max(MIN_CHARGE, Math.min(1.0F, charge));
        Vec3 eye = player.getEyePosition();
        Vec3 dir = spread(player.getLookAngle(), spread(gun, aiming), player.getRandom());
        double range = range(gun);
        // recorrido: atraviesa bloques blandos hasta el primero duro
        Vec3 from = eye, end = eye.add(dir.scale(range));
        BlockHitResult stop = null;
        boolean rails = WeaponModule.has(gun, WeaponModule.REINFORCED_RAILS);               // Raíles Reforzados
        int maxSoft = rails ? 12 : MAX_SOFT_BLOCKS;
        for (int i = 0; i <= maxSoft; i++) {
            BlockHitResult hit = level.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (hit.getType() == HitResult.Type.MISS) {
                break;
            }
            BlockState st = level.getBlockState(hit.getBlockPos());
            if (i == maxSoft || !soft(st, level, hit.getBlockPos())) {
                stop = hit;
                end = hit.getLocation();
                break;
            }
            if (level instanceof ServerLevel server) {
                server.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, st),
                        hit.getLocation().x, hit.getLocation().y, hit.getLocation().z, 8, 0.1, 0.1, 0.1, 0.15);
            }
            from = hit.getLocation().add(dir.scale(0.05));
            // salta el resto del bloque blando
            AABB box = new AABB(hit.getBlockPos());
            Optional<Vec3> out = box.clip(from.add(dir.scale(2.0)), from);
            from = out.orElse(from).add(dir.scale(0.05));
        }
        WaterBallistics.Loss loss = waterLoss(gun);
        Vec3 wet = WaterBallistics.stop(level, eye, end, loss);
        if (wet != end) {
            end = wet;
            stop = null;
        }
        // enemigos en la línea, del más cercano al más lejano
        Vec3 fEnd = end;
        List<Entity> hits = level.getEntities(player, new AABB(eye, end).inflate(1.0D),
                        e -> (e instanceof LivingEntity || e instanceof com.bryanamaya.tecnocinetico.entity.boss.DredgerPart) && e.isPickable() && !e.isSpectator()
                                && e.getBoundingBox().inflate(0.3D).clip(eye, fEnd).isPresent())
                .stream().sorted(Comparator.comparingDouble(e -> e.distanceToSqr(eye))).limit(rails ? 7 : MAX_PIERCE).toList();
        float dmg = damage(gun) * charge;
        for (Entity t : hits) {
            if (com.bryanamaya.tecnocinetico.rules.FriendlyFire.blocks(player, t)) {                // sin fuego amigo: lo atraviesa sin empujarlo
                continue;
            }
            t.invulnerableTime = 0;
            float left = dmg * WaterBallistics.factor(level, eye, t.getBoundingBox().getCenter(), loss);
            boolean hurt = t.hurt(WeaponDamage.bullet(level, player),
                    com.bryanamaya.tecnocinetico.item.custom.KineticRounds.bulletDamage(t, left, com.bryanamaya.tecnocinetico.item.custom.KineticRounds.is(gun)));
            if (hurt && com.bryanamaya.tecnocinetico.item.custom.KineticRounds.is(gun) && level instanceof net.minecraft.server.level.ServerLevel server) {
                com.bryanamaya.tecnocinetico.item.custom.KineticRounds.onHit(server, player, t, left, dir);                         // impacto cinético
            }
            t.push(dir.x * 0.6 * charge, 0.15, dir.z * 0.6 * charge);
            dmg *= 0.75F;
        }
        if (!hits.isEmpty()) {
            player.playNotifySound(ModSounds.PISTOL_HIT.get(), SoundSource.PLAYERS, 0.6F, 0.7F);
        }
        if (level instanceof ServerLevel server) {
            effects(server, player, dir, end, stop, aiming, true);
            server.sendParticles(ModParticles.KINETIC_SPARK.get(), end.x, end.y, end.z, 16, 0.1, 0.1, 0.1, 0.3);
        }
        if (charge >= 0.99F) {                                                // retroceso a carga completa
            Vec3 back = dir.scale(-0.35);
            player.setDeltaMovement(player.getDeltaMovement().add(back.x, 0.05, back.z));
            player.hurtMarked = true;
        }
    }
}
