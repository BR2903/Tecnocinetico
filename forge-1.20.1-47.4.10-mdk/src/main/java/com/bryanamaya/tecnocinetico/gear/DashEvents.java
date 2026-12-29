package com.bryanamaya.tecnocinetico.gear;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.particle.ModParticles;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Impulsor de Esquiva (gadget de cinturón). El impulso lo aplica el cliente (su movimiento lo calcula él, ver
 * {@code client/DashClient}); aquí el servidor comprueba el gadget, la batería y el enfriamiento, gasta la carga y
 * da la ventana de esquiva. El Impulsor de Nulita ({@link BlinkThrusterItem}) teletransporta desde el servidor y no gasta. Durante {@link #IFRAMES} ticks se anulan los golpes y las balas (no las caídas ni el vacío).
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class DashEvents {

    public static final int COOLDOWN = 20, BLINK_COOLDOWN = 30, IFRAMES = 6, COST = 10;
    /** Bloques que avanza el Impulsor de Nulita. */
    public static final double BLINK = 6.0D;
    private static final String TAG_LAST = "TecnoDashLast", TAG_UNTIL = "TecnoDashUntil";

    private DashEvents() {}

    /** ¿Lleva el impulsor con batería? (lo usan cliente y servidor). */
    public static ItemStack thruster(Player p) {
        return TacticalGear.of(p).map(g -> g.active(p, TacticalGear.BELT)).filter(s -> isBlink(s)
                || s.is(ModItems.DASH_THRUSTER.get()) && GadgetItem.hasCharge(s)).orElse(ItemStack.EMPTY);
    }

    public static boolean isBlink(ItemStack s) {
        return s.is(ModItems.BLINK_THRUSTER.get());
    }

    public static int cooldown(ItemStack thruster) {
        return isBlink(thruster) ? BLINK_COOLDOWN : COOLDOWN;
    }

    public static void serverDash(ServerPlayer p) {
        serverDash(p, 0, 0);
    }

    /** {@code dx, dz}: hacia dónde se mueve (lo dice el cliente; solo lo usa el de Nulita). Sin dirección, hacia delante. */
    public static void serverDash(ServerPlayer p, double dx, double dz) {
        long now = p.level().getGameTime();
        ItemStack s = thruster(p);
        if (s.isEmpty() || now - p.getPersistentData().getLong(TAG_LAST) < cooldown(s) - 2 || p.isPassenger() || p.isSpectator() || p.isSleeping()) {
            return;
        }
        if (isBlink(s)) {
            Vec3 dir = new Vec3(dx, 0, dz);
            if (!(dir.lengthSqr() > 1.0E-4) || !Double.isFinite(dir.lengthSqr())) {
                dir = Vec3.directionFromRotation(0, p.getYRot());
            }
            if (blink(p, dir.normalize())) {
                p.getPersistentData().putLong(TAG_LAST, now);
                p.getPersistentData().putLong(TAG_UNTIL, now + IFRAMES);
            }
            return;
        }
        p.getPersistentData().putLong(TAG_LAST, now);
        p.getPersistentData().putLong(TAG_UNTIL, now + IFRAMES);
        if (!p.getAbilities().instabuild) {
            GadgetItem.drain(s, COST);
            TacticalGear.of(p).ifPresent(TacticalGear::setChanged);
        }
        p.fallDistance = 0.0F;
        p.serverLevel().sendParticles(ModParticles.KINETIC_SPARK.get(), p.getX(), p.getY() + 0.6, p.getZ(), 14, 0.3, 0.3, 0.3, 0.12);
        p.serverLevel().sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, p.getX(), p.getY() + 0.2, p.getZ(), 6, 0.2, 0.05, 0.2, 0.02);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), com.bryanamaya.tecnocinetico.sound.ModSounds.JETPACK_THRUST.get(),
                SoundSource.PLAYERS, 0.9F, 1.6F);
    }

    /**
     * Teletransporte corto: recorre el camino a pasos de un cuarto de bloque con la caja del jugador (sube escalones de un
     * bloque), se para en la primera pared y no termina dentro de la lava.
     */
    private static boolean blink(ServerPlayer p, Vec3 dir) {
        var level = p.serverLevel();
        Vec3 from = p.position(), at = from, best = from;
        double climbed = 0;
        for (int i = 0; i < BLINK * 4; i++) {
            Vec3 next = at.add(dir.scale(0.25));
            if (!level.isLoaded(net.minecraft.core.BlockPos.containing(next)) || !level.getWorldBorder().isWithinBounds(next.x, next.z)) {
                break;
            }
            if (!free(p, next)) {
                if (climbed >= 2 || !free(p, at.add(0, 1, 0)) || !free(p, next.add(0, 1, 0))) {
                    break;
                }
                next = next.add(0, 1, 0);
                climbed++;
            }
            at = next;
            if (level.getFluidState(net.minecraft.core.BlockPos.containing(at)).isEmpty()
                    || !level.getFluidState(net.minecraft.core.BlockPos.containing(at)).is(net.minecraft.tags.FluidTags.LAVA)) {
                best = at;
            }
        }
        if (best.distanceToSqr(from) < 0.5 * 0.5) {
            return false;                                                         // pegado a una pared
        }
        p.teleportTo(best.x, best.y, best.z);
        p.fallDistance = 0.0F;
        p.setDeltaMovement(dir.scale(0.3));                                       // sale andando, no clavado en el sitio
        p.hurtMarked = true;
        com.bryanamaya.tecnocinetico.util.ParticleShapes.line(level, net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL,
                from.add(0, 0.9, 0), best.add(0, 0.9, 0), 24);
        level.sendParticles(net.minecraft.core.particles.ParticleTypes.REVERSE_PORTAL, best.x, best.y + 0.9, best.z, 16, 0.25, 0.5, 0.25, 0.05);
        level.playSound(null, best.x, best.y, best.z, net.minecraft.sounds.SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.5F, 1.8F);
        return true;
    }

    private static boolean free(ServerPlayer p, Vec3 at) {
        return p.level().noCollision(p, p.getBoundingBox().move(at.subtract(p.position())).deflate(1.0E-4));
    }

    /** Ventana de esquiva: los ataques y balas que llegan durante el impulso no hacen nada. */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player p) || p.level().isClientSide) {
            return;
        }
        var src = event.getSource();
        if (p.level().getGameTime() <= p.getPersistentData().getLong(TAG_UNTIL) && src.getEntity() != null
                && !src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !src.is(DamageTypeTags.IS_FALL)) {
            event.setCanceled(true);
        }
    }
}
