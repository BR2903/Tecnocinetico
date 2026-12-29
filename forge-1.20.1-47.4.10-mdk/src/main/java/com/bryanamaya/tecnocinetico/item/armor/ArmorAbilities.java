package com.bryanamaya.tecnocinetico.item.armor;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorItem.Kind;
import com.bryanamaya.tecnocinetico.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

/**
 * Habilidades activables de las armaduras (tecla Z, conjunto completo). El servidor decide; el cliente solo pide y
 * muestra el tiempo ({@code client/ArmorAbilityHud}).
 * <p><b>Nulita, Desfase</b>: {@link #ACTIVE} ticks en los que ningún ataque hace efecto; el golpe te teletransporta unos
 * bloques (como mucho una vez cada {@link #JUMP_EVERY} ticks, a suelo firme y a la vista). Luego {@link #COOLDOWN} ticks
 * de enfriamiento. No protege del vacío, las caídas ni el fuego del suelo. <b>Pasiva</b>: {@link #PASSIVE} de que un
 * ataque no haga nada, sin moverte.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class ArmorAbilities {

    public static final int ACTIVE = 300, COOLDOWN = 1_800, JUMP_EVERY = 20;
    public static final float PASSIVE = 0.15F;
    private static final String UNTIL = "TecnoPhaseUntil", READY = "TecnoPhaseReady", JUMP = "TecnoPhaseJump";

    private ArmorAbilities() {}

    /** ¿Lleva una armadura con habilidad de tecla? */
    public static boolean hasAbility(LivingEntity e) {
        return Tier2ArmorItem.hasFullSet(e, Kind.NULLITE);
    }

    public static boolean active(Player p) {
        return p.level().getGameTime() < p.getPersistentData().getLong(UNTIL) && hasAbility(p);
    }

    /** Pulsó la tecla. Devuelve si se activó. */
    public static boolean activate(ServerPlayer p) {
        if (!hasAbility(p) || !p.isAlive() || p.isSpectator()) {
            return false;
        }
        CompoundTag d = p.getPersistentData();
        long now = p.level().getGameTime();
        if (now < d.getLong(UNTIL)) {
            return false;
        }
        if (now < d.getLong(READY)) {
            p.displayClientMessage(Component.translatable("message.tecnocinetico.armor_ability_wait", (d.getLong(READY) - now + 19) / 20), true);
            return false;
        }
        d.putLong(UNTIL, now + ACTIVE);
        d.putLong(READY, now + ACTIVE + COOLDOWN);
        d.remove(JUMP);
        p.serverLevel().sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 60, 0.4, 0.8, 0.4, 0.12);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8F, 1.6F);
        sync(p);
        return true;
    }

    private static boolean isAttack(DamageSource src) {
        return !src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !src.is(DamageTypeTags.IS_FALL)
                && (src.getEntity() != null || src.getDirectEntity() != null || src.is(DamageTypeTags.IS_EXPLOSION) || src.is(DamageTypeTags.IS_PROJECTILE));
    }

    /** Prioridad baja: si otra regla (fuego amigo, impulsor) ya anuló el golpe, aquí no pasa nada. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onAttack(LivingAttackEvent event) {
        LivingEntity e = event.getEntity();
        if (!(e.level() instanceof ServerLevel server) || !isAttack(event.getSource()) || !hasAbility(e)) {
            return;
        }
        if (e instanceof Player p && active(p)) {
            event.setCanceled(true);
            long now = server.getGameTime();
            if (now - p.getPersistentData().getLong(JUMP) >= JUMP_EVERY) {
                p.getPersistentData().putLong(JUMP, now);
                if (jump(server, p)) {
                    return;
                }
            }
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, e.getX(), e.getY() + 1, e.getZ(), 8, 0.3, 0.6, 0.3, 0.05);
        } else if (e.getRandom().nextFloat() < PASSIVE) {
            event.setCanceled(true);
            effect(server, e.position());
        }
    }

    private static void effect(ServerLevel server, Vec3 at) {
        server.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1, at.z, 30, 0.3, 0.6, 0.3, 0.05);
        server.playSound(null, at.x, at.y, at.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.4F);
    }

    /** Salta 3-6 bloques a un sitio con suelo firme, sin líquido ni fuego y sin paredes en medio. */
    static boolean jump(ServerLevel server, Player p) {
        if (p.isPassenger() || p.isFallFlying() || p.isSleeping()) {
            return false;                                                        // montado o planeando: solo se anula el golpe
        }
        Vec3 from = p.position();
        for (int i = 0; i < 24; i++) {
            double a = p.getRandom().nextDouble() * Math.PI * 2, r = 3 + p.getRandom().nextDouble() * 3;
            double x = from.x + Math.cos(a) * r, z = from.z + Math.sin(a) * r;
            for (int dy = 2; dy >= -3; dy--) {
                BlockPos feet = BlockPos.containing(x, from.y + dy, z);
                if (!server.isLoaded(feet) || !server.getWorldBorder().isWithinBounds(feet)) {
                    break;
                }
                var ground = server.getBlockState(feet.below());
                if (!ground.isFaceSturdy(server, feet.below(), net.minecraft.core.Direction.UP) || ground.is(Blocks.MAGMA_BLOCK)
                        || ground.is(BlockTags.CAMPFIRES) || server.getBlockState(feet).is(BlockTags.FIRE)
                        || server.getBlockState(feet).is(Blocks.WITHER_ROSE)) {
                    continue;
                }
                Vec3 to = new Vec3(x, feet.getY(), z);
                var box = p.getDimensions(p.getPose()).makeBoundingBox(to);
                if (!server.noCollision(p, box) || server.containsAnyLiquid(box)
                        || server.clip(new ClipContext(p.getEyePosition(), to.add(0, p.getEyeHeight(), 0), ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, p)).getType() != HitResult.Type.MISS) {
                    continue;
                }
                p.teleportTo(to.x, to.y, to.z);
                p.fallDistance = 0;
                effect(server, from);
                server.sendParticles(ParticleTypes.REVERSE_PORTAL, to.x, to.y + 1, to.z, 20, 0.3, 0.6, 0.3, 0.05);
                return true;
            }
        }
        return false;
    }

    /** Aura mientras dura (la ven todos) y sonido al acabar. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p.tickCount % 5 != 0) {
            return;
        }
        CompoundTag d = p.getPersistentData();
        if (!d.contains(UNTIL)) {
            return;
        }
        if (p.level().getGameTime() >= d.getLong(UNTIL)) {
            d.remove(UNTIL);
            p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.6F, 1.6F);
        } else if (hasAbility(p)) {
            p.serverLevel().sendParticles(ParticleTypes.PORTAL, p.getX(), p.getY() + 0.9, p.getZ(), 5, 0.35, 0.6, 0.35, 0.3);
        }
    }

    // ------------------------------------------------------------------ indicador del cliente

    public static void sync(ServerPlayer p) {
        CompoundTag d = p.getPersistentData();
        long now = p.level().getGameTime();
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new ModNetwork.ArmorAbilityStatePacket(
                (int) Math.max(0, d.getLong(UNTIL) - now), (int) Math.max(0, d.getLong(READY) - now)));
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            sync(p);
        }
    }

    /** Volver del End crea otro jugador: conserva los tiempos (al morir sí se reinician). */
    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) {
            for (String k : new String[]{UNTIL, READY}) {
                event.getEntity().getPersistentData().putLong(k, event.getOriginal().getPersistentData().getLong(k));
            }
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            sync(p);
        }
    }
}
