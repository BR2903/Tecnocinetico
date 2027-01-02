package com.bryanamaya.tecnocinetico.gear;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.custom.CombustionDrillItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Pionero (une a los antiguos Ingeniero y Explorador): la Prospección y sus tres habilidades activas (tecla V): Túnel,
 * Escáner de Terreno y Campo de Sigilo. Los bonos numéricos los da {@link ExoClass} y las mejoras que vienen de un
 * módulo, {@link ExoModuleEvents} y {@link ExoEvents}. Todo en el servidor; el estado, en el {@link TacticalGear}.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class ExoPioneerEvents {

    public static final float PROSPECTING = .25F, AMBUSH = .60F;
    public static final int TUNNEL_FE = 600, SCANNER_FE = 200, STEALTH_FE = 600;
    public static final int TUNNEL_DEPTH = 8, TUNNEL_EVERY = 2, STEALTH_TICKS = 300;

    private ExoPioneerEvents() {}

    /** Túnel a medio abrir: una capa de 3x3 cada {@link #TUNNEL_EVERY} ticks. */
    public static final class Tunnel {
        final ServerLevel level;
        final BlockPos from;
        final Direction dir, side;
        int ticks;

        Tunnel(ServerLevel level, BlockPos from, Direction dir, Direction side) {
            this.level = level;
            this.from = from;
            this.dir = dir;
            this.side = side;
        }
    }

    // ------------------------------------------------------------------ Prospección

    /** Una de cada cuatro menas suelta el doble (no con Toque de Seda: la mena entera no se duplica). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer p) || p.isCreative() || !event.getState().is(Tags.Blocks.ORES)
                || !ExoTree.has(p, ExoTree.Node.PROSPECTING) || !p.hasCorrectToolForDrops(event.getState())) {
            return;
        }
        ItemStack tool = p.getMainHandItem();
        if (EnchantmentHelper.getItemEnchantmentLevel(Enchantments.SILK_TOUCH, tool) == 0 && p.getRandom().nextFloat() < PROSPECTING) {
            BlockPos at = event.getPos();
            Block.dropResources(event.getState(), p.level(), at, null, p, tool);
            p.serverLevel().sendParticles(ParticleTypes.WAX_ON, at.getX() + .5, at.getY() + .5, at.getZ() + .5, 8, .35, .35, .35, 0);
        }
    }

    // ------------------------------------------------------------------ habilidad activa

    /** ¿Sigue en marcha el Campo de Sigilo? */
    static boolean hidden(Player p, TacticalGear g) {
        return p.level().getGameTime() < g.abilityUntil && g.abilityKind == ExoTree.Active.STEALTH
                && ExoTree.active(g.get(TacticalGear.FRAME)) == ExoTree.Active.STEALTH && ExoClass.PIONEER.tier(p) > 0;
    }

    /** Atacar descubre al jugador: se acaba el sigilo y empieza la espera. */
    static void reveal(ServerPlayer p, TacticalGear g) {
        ExoModuleEvents.setStealth(p, g, false);
        if (g.abilityKind == ExoTree.Active.STEALTH && g.abilityUntil > 0) {
            g.abilityUntil = 0;
            g.abilityReadyAt = p.level().getGameTime() + ExoTree.Active.STEALTH.cooldown;
            ExoMeleeEvents.sync(p, g);
        }
    }

    /** Tecla V con el marco del Pionero. Devuelve si se activó. */
    public static boolean activate(ServerPlayer p, TacticalGear g) {
        ExoTree.Active a = ExoTree.active(g.get(TacticalGear.FRAME));
        long now = p.level().getGameTime();
        if (a == ExoTree.Active.NONE) {
            p.displayClientMessage(Component.translatable("message.tecnocinetico.exo_no_ability"), true);
            return false;
        }
        if (ExoClass.PIONEER.tier(p) <= 0 || now < g.abilityUntil || g.tunnel != null) {
            return false;
        }
        if (now < g.abilityReadyAt) {
            p.displayClientMessage(Component.translatable("message.tecnocinetico.armor_ability_wait", (g.abilityReadyAt - now + 19) / 20), true);
            return false;
        }
        if (a == ExoTree.Active.TUNNEL && !digs(p)) {
            p.displayClientMessage(Component.translatable("message.tecnocinetico.exo_need_tool"), true);
            return false;
        }
        int fe = a == ExoTree.Active.TUNNEL ? TUNNEL_FE : a == ExoTree.Active.SCANNER ? SCANNER_FE : STEALTH_FE;
        if (!p.getAbilities().instabuild && !g.drain(fe)) {
            p.displayClientMessage(Component.translatable("message.tecnocinetico.exo_low_battery", fe).withStyle(ChatFormatting.RED), true);
            return false;
        }
        g.abilityKind = a;
        switch (a) {
            case TUNNEL -> {
                Direction ahead = p.getDirection(), dir = p.getXRot() > 55 ? Direction.DOWN : p.getXRot() < -55 ? Direction.UP : ahead;
                g.tunnel = new Tunnel(p.serverLevel(), p.blockPosition(), dir, ahead.getClockWise());
                p.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 1.2F, .5F);
            }
            case SCANNER -> ExoModuleEvents.scan(p);
            default -> {
                g.abilityUntil = now + STEALTH_TICKS;
                ExoModuleEvents.setStealth(p, g, true);
            }
        }
        g.abilityReadyAt = Math.max(now, g.abilityUntil) + a.cooldown;
        ExoMeleeEvents.sync(p, g);
        return true;
    }

    /** Cada tick, desde {@link ExoModuleEvents}. */
    public static void tick(ServerPlayer p, TacticalGear g) {
        if (g.abilityUntil > 0 && g.abilityKind == ExoTree.Active.STEALTH && !hidden(p, g)) {
            g.abilityUntil = 0;
            ExoMeleeEvents.sync(p, g);
        }
        Tunnel t = g.tunnel;
        if (t == null) {
            return;
        }
        if (t.level != p.level() || !p.isAlive() || p.isSpectator() || ExoClass.PIONEER.tier(p) <= 0 || t.ticks >= TUNNEL_DEPTH * TUNNEL_EVERY
                || !digs(p)) {
            g.tunnel = null;                                                         // acabado, o guardó o rompió la herramienta
            return;
        }
        if (t.ticks++ % TUNNEL_EVERY == 0) {
            int layer = t.ticks / TUNNEL_EVERY;
            CombustionDrillItem.blockByBlock(p, () -> dig(p, g, t, layer));
        }
    }

    /** ¿Lleva en la mano algo con lo que picar? (pico, hacha, pala, azada o el Taladro de Combustión). */
    private static boolean digs(Player p) {
        return p.getMainHandItem().getItem() instanceof DiggerItem || p.getMainHandItem().getItem() instanceof CombustionDrillItem;
    }

    /** Una capa: rompe como lo haría el jugador (con su herramienta, sus encantamientos y las protecciones del servidor). */
    private static void dig(ServerPlayer p, TacticalGear g, Tunnel t, int layer) {
        boolean flat = t.dir.getAxis().isHorizontal();
        BlockPos mid = flat ? t.from.relative(t.dir, layer + 1).above() : t.from.relative(t.dir, t.dir == Direction.UP ? layer + 2 : layer + 1);
        Direction other = flat ? Direction.UP : t.side.getClockWise();
        ItemStack frame = g.get(TacticalGear.FRAME);
        int fe = ExoFrameItem.energy(frame);
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                BlockPos at = mid.relative(t.side, a).relative(other, b);
                BlockState s = t.level.getBlockState(at);
                if (!s.isAir() && s.getFluidState().isEmpty() && s.getDestroySpeed(t.level, at) >= 0 && !s.hasBlockEntity()
                        && digs(p) && p.hasCorrectToolForDrops(s) && t.level.mayInteract(p, at)) {
                    p.gameMode.destroyBlock(at);
                }
            }
        }
        if (ExoFrameItem.energy(frame) != fe) {
            ExoFrameItem.setEnergy(frame, fe);                                       // el Túnel ya se pagó: cada bloque no gasta ni carga
            g.setChanged();
        }
        Vec3 c = Vec3.atCenterOf(mid);
        t.level.sendParticles(ParticleTypes.POOF, c.x, c.y, c.z, 6, .8, .8, .8, .02);
        t.level.playSound(null, c.x, c.y, c.z, SoundEvents.PISTON_CONTRACT, SoundSource.PLAYERS, .6F, .7F + layer * .05F);
    }
}
