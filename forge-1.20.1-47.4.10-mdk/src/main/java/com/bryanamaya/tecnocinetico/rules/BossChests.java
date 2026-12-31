package com.bryanamaya.tecnocinetico.rules;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.block.entity.CoreConsoleBlockEntity;
import com.bryanamaya.tecnocinetico.particle.ModParticles;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Los cofres principales de los sitios con jefe están cerrados hasta que el jefe muere (usuario, 2026-12-29).
 * <p>Al cargar su chunk, un cofre sin abrir con una de estas tablas pierde la tabla de botín, que pasa a sus datos
 * persistentes: mientras tanto está vacío de verdad (ni tolvas ni máquinas de Create sacan nada) y no se puede abrir,
 * romper ni volar. Manda la consola del jefe ({@link CoreConsoleBlockEntity#isBeaten()}): al caer devuelve la tabla a
 * todos. Si el sitio no tiene consola (instalaciones antiguas), el cofre se abre sin más.
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID)
public final class BossChests {

    private static final Map<String, String> GUARDIANS = Map.of(
            "chests/ai_core", "siege_spider", "chests/relay_antenna", "network_watcher", "chests/swarm_laboratory", "swarm_matriarch",
            "chests/foundry_supplies", "abyss_foundry", "chests/excavation_supplies", "slag_devourer",
            "chests/sunken_shipyard", "dredger", "chests/containment_mine", "suppressor");
    private static final String TAG = "TecnoBossLoot", SEED = "TecnoBossLootSeed";
    /** Chunks a la redonda donde puede estar la consola (la Instalación es la mayor). */
    private static final int RADIUS = 4;

    private BossChests() {}

    @Nullable
    private static String guardian(@Nullable BlockEntity be) {
        String loot = be instanceof RandomizableContainerBlockEntity ? be.getPersistentData().getString(TAG) : "";
        return loot.isEmpty() ? null : GUARDIANS.get(ResourceLocation.parse(loot).getPath());
    }

    /** Guarda aparte el botín de un cofre de jefe sin abrir. Solo toca el cofre: se llama mientras carga el chunk. */
    public static boolean seal(BlockEntity be) {
        if (!(be instanceof RandomizableContainerBlockEntity box)) {
            return false;
        }
        CompoundTag tag = box.saveWithoutMetadata();
        ResourceLocation loot = ResourceLocation.tryParse(tag.getString("LootTable"));
        if (loot == null || !loot.getNamespace().equals(Tecnocinetico.MOD_ID) || !GUARDIANS.containsKey(loot.getPath())) {
            return false;
        }
        box.getPersistentData().putString(TAG, loot.toString());
        box.getPersistentData().putLong(SEED, tag.getLong("LootTableSeed"));
        box.setLootTable(null, 0L);
        return true;
    }

    private static void release(BlockEntity be) {
        CompoundTag d = be.getPersistentData();
        ((RandomizableContainerBlockEntity) be).setLootTable(ResourceLocation.parse(d.getString(TAG)), d.getLong(SEED));
        d.remove(TAG);
        d.remove(SEED);
        be.setChanged();
    }

    /** ¿Sigue cerrado? Si su jefe ya cayó (o no hay consola), le devuelve el botín y contesta que no. */
    public static boolean locked(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        String guardian = guardian(be);
        if (guardian == null) {
            return false;
        }
        CoreConsoleBlockEntity best = null;
        int cx = SectionPos.blockToSectionCoord(pos.getX()), cz = SectionPos.blockToSectionCoord(pos.getZ());
        for (int x = cx - RADIUS; x <= cx + RADIUS; x++) {
            for (int z = cz - RADIUS; z <= cz + RADIUS; z++) {
                for (BlockEntity o : level.getChunk(x, z).getBlockEntities().values()) {
                    if (o instanceof CoreConsoleBlockEntity c && c.guardian().equals(guardian)
                            && (best == null || c.getBlockPos().distSqr(pos) < best.getBlockPos().distSqr(pos))) {
                        best = c;
                    }
                }
            }
        }
        if (best != null && !best.isBeaten()) {
            return true;
        }
        release(be);
        return false;
    }

    /** El jefe de esa consola cayó: se abren sus cofres. */
    public static void bossDefeated(ServerLevel level, BlockPos console, String guardian) {
        int cx = SectionPos.blockToSectionCoord(console.getX()), cz = SectionPos.blockToSectionCoord(console.getZ());
        List<BlockEntity> open = new ArrayList<>();
        for (int x = cx - RADIUS; x <= cx + RADIUS; x++) {
            for (int z = cz - RADIUS; z <= cz + RADIUS; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);     // los que no estén cargados se abren al usarlos
                if (chunk != null) {
                    chunk.getBlockEntities().values().stream().filter(b -> guardian.equals(guardian(b))).forEach(open::add);
                }
            }
        }
        for (BlockEntity be : open) {
            release(be);
            BlockPos p = be.getBlockPos();
            level.sendParticles(ModParticles.KINETIC_SPARK.get(), p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5, 30, 0.4, 0.3, 0.4, 0.15);
            level.playSound(null, p, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 2.0F, 0.7F);
        }
        if (!open.isEmpty()) {
            Component text = Component.translatable("message.tecnocinetico.boss_chest_open").withStyle(ChatFormatting.GREEN);
            level.players().stream().filter(p -> p.blockPosition().closerThan(console, 64)).forEach(p -> p.sendSystemMessage(text));
        }
    }

    // ------------------------------------------------------------------ eventos

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel && event.getChunk() instanceof LevelChunk chunk) {
            for (BlockEntity be : List.copyOf(chunk.getBlockEntities().values())) {
                if (seal(be)) {
                    chunk.setUnsaved(true);
                }
            }
        }
    }

    private static void deny(ServerLevel level, BlockPos pos, Player p) {
        String guardian = guardian(level.getBlockEntity(pos));
        p.displayClientMessage(Component.translatable("message.tecnocinetico.boss_chest_locked",
                Component.translatable("entity.tecnocinetico." + guardian)).withStyle(ChatFormatting.RED), true);
        level.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1.0F, 0.8F);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel() instanceof ServerLevel level && locked(level, event.getPos())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            deny(level, event.getPos(), event.getEntity());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && locked(level, event.getPos()) && !event.getPlayer().isCreative()) {
            event.setCanceled(true);
            deny(level, event.getPos(), event.getPlayer());
        }
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel level) {
            event.getAffectedBlocks().removeIf(p -> level.getBlockState(p).hasBlockEntity() && locked(level, p));
        }
    }
}
