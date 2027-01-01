package com.bryanamaya.tecnocinetico.rules;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Daño al terreno de las armas (configuración de SERVIDOR, mismo archivo que el fuego amigo):
 * <ul>
 *   <li>{@code explosivesBreakBlocks}: cohetes y granadas LANZADOS POR JUGADORES rompen bloques como la explosión de una
 *       criatura (respeta la regla mobGriefing; solo parte de los bloques suelta objeto). Los de enemigos no.</li>
 *   <li>{@code flamethrowerIgnites}: el lanzallamas prende fuego normal donde da el chorro (se propaga según doFireTick).</li>
 *   <li>{@code explosionBlockRadius}: radio en el que esas explosiones rompen bloques (1 por defecto: el bloque del
 *       impacto y alguno pegado); el daño a criaturas no cambia.</li>
 *   <li>{@code nuclearCrater}: el Misil Nuclear (tier 5) abre un cráter.</li>
 *   <li>{@code protectMachines}: las explosiones no rompen bloques con datos propios (máquinas de Create y del mod,
 *       cofres, hornos…) ni se prende fuego sobre ellos.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class WeaponTerrain {

    static ForgeConfigSpec.BooleanValue BREAK_BLOCKS, IGNITE, PROTECT_MACHINES, NUCLEAR_CRATER;
    static ForgeConfigSpec.DoubleValue BLOCK_RADIUS;

    private WeaponTerrain() {}

    /** Se llama desde {@link FriendlyFire} al construir la configuración de servidor. */
    static void define(ForgeConfigSpec.Builder b) {
        BREAK_BLOCKS = b.comment("Cohetes y granadas de jugadores rompen bloques (respeta mobGriefing).",
                        "Player rockets and grenades break blocks (respects mobGriefing).")
                .define("explosivesBreakBlocks", true);
        BLOCK_RADIUS = b.comment("Radio (bloques) en el que esas explosiones rompen bloques; el daño a criaturas no cambia. 1 = el bloque del impacto y alguno pegado.",
                        "Radius (blocks) in which those explosions break blocks; damage to creatures is unchanged. 1 = the hit block and a few next to it.")
                .defineInRange("explosionBlockRadius", 1.0, 0.5, 6.0);
        IGNITE = b.comment("El lanzallamas prende fuego al terreno (se propaga segun doFireTick).",
                        "The flamethrower sets the ground on fire (spreads according to doFireTick).")
                .define("flamethrowerIgnites", true);
        PROTECT_MACHINES = b.comment("Las armas no rompen ni queman bloques con datos (maquinas, cofres, hornos...).",
                        "Weapons don't break or burn blocks with block entities (machines, chests, furnaces...).")
                .define("protectMachines", true);
        NUCLEAR_CRATER = b.comment("El Misil Nuclear abre un crater (respeta mobGriefing). Apagado, sigue hiriendo y dejando radiacion.",
                        "The Nuclear Missile opens a crater (respects mobGriefing). When off, it still deals damage and leaves radiation.")
                .define("nuclearCrater", true);
    }

    /** ¿El Misil Nuclear abre cráter? (regla del servidor y mobGriefing) */
    public static boolean nuclearCrater(ServerLevel level) {
        return get(NUCLEAR_CRATER, true) && level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_MOBGRIEFING);
    }

    public static boolean protectsMachines() {
        return get(PROTECT_MACHINES, true);
    }

    private static boolean get(ForgeConfigSpec.BooleanValue v, boolean fallback) {
        try {
            return v != null ? v.get() : fallback;
        } catch (IllegalStateException notLoaded) {
            return fallback;
        }
    }

    /** Cómo explota un proyectil explosivo: rompe bloques solo si lo lanzó un jugador y la regla lo permite. */
    public static Level.ExplosionInteraction explosion(Entity projectile) {
        Entity owner = projectile instanceof Projectile p ? p.getOwner() : null;
        return owner instanceof Player && get(BREAK_BLOCKS, true) ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE;
    }

    @SubscribeEvent
    public static void onDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getExplosion().getExploder() instanceof Projectile p && p.getOwner() instanceof Player)) {
            return;
        }
        // solo los bloques cerca del impacto (el daño y el empujón a criaturas siguen con la potencia completa)
        Vec3 c = event.getExplosion().getPosition();
        double r = radius();
        boolean protect = get(PROTECT_MACHINES, true);
        event.getAffectedBlocks().removeIf(pos -> pos.getCenter().distanceToSqr(c) > r * r
                || protect && event.getLevel().getBlockEntity(pos) != null);
    }

    private static double radius() {
        try {
            return BLOCK_RADIUS != null ? BLOCK_RADIUS.get() : 1.0;
        } catch (IllegalStateException notLoaded) {
            return 1.0;
        }
    }

    /** Lanzallamas: prende fuego en el bloque que alcanza el chorro (si hay sitio y la regla lo permite). */
    public static void ignite(ServerLevel level, Player player, Vec3 eye, Vec3 look, double range) {
        if (!get(IGNITE, true)) {
            return;
        }
        BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(range)), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY, player));
        if (hit.getType() != HitResult.Type.BLOCK || !level.getFluidState(hit.getBlockPos()).isEmpty()) {
            return;                                                           // no prende en el agua
        }
        BlockPos burned = hit.getBlockPos();
        if (get(PROTECT_MACHINES, true) && level.getBlockEntity(burned) != null) {
            return;
        }
        BlockPos at = burned.relative(hit.getDirection());
        if (level.isEmptyBlock(at) && BaseFireBlock.canBePlacedAt(level, at, hit.getDirection() == Direction.UP
                ? Direction.NORTH : hit.getDirection())) {
            level.setBlock(at, BaseFireBlock.getState(level, at), 11);
        }
    }
}
