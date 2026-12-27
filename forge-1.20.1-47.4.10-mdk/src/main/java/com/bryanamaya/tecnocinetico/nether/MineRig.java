package com.bryanamaya.tecnocinetico.nether;

import com.bryanamaya.tecnocinetico.block.ModBlocks;
import com.bryanamaya.tecnocinetico.block.ModWorldBlocks;
import com.bryanamaya.tecnocinetico.nether.MineMachineBlock.Phase;
import com.bryanamaya.tecnocinetico.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Las máquinas de la mina durante la pelea del Devorador: la perforadora abandonada (cuadro de mando + broca) y tres
 * pisones. Lo lleva el propio jefe ({@link SlagDevourerEntity#rig()}); no se guarda: al recargar o al empezar otra
 * pelea todo vuelve a estar listo. Las posiciones son relativas a la consola (la estructura no rota).
 */
public final class MineRig {

    public static final int SPIN_UP = 60, DRILL_RUN = 240, DRILL_REST = 200, JAM = 500, TAMP = 100, TAMPER_REST = 400;

    /** Consola en coordenadas locales de InfernalSitePiece.excavation. */
    private static final BlockPos CONSOLE = new BlockPos(11, 1, 29);
    private static final BlockPos PANEL = new BlockPos(8, -6, 10), TOWER = new BlockPos(8, -6, 9);
    private static final int AUGER_X = 13, AUGER_Z = 8, AUGER_LOW = -7, AUGER_TOP = -3;
    private static final BlockPos[] TAMPERS = {new BlockPos(23, -7, 7), new BlockPos(22, -7, 22), new BlockPos(8, -7, 23)};

    private final BlockPos origin;
    private Phase drill = Phase.READY;
    private int drillLeft;
    private final int[] working = new int[TAMPERS.length], resting = new int[TAMPERS.length];

    private MineRig(BlockPos origin) {
        this.origin = origin;
    }

    /** Todo lo que hay que colocar, en coordenadas locales de la excavación. */
    public static Map<BlockPos, BlockState> layout() {
        Map<BlockPos, BlockState> out = new LinkedHashMap<>();
        out.put(PANEL, ModBlocks.DRILL_PANEL.get().defaultBlockState());
        for (int y = AUGER_LOW; y <= AUGER_TOP; y++) {
            out.put(new BlockPos(AUGER_X, y, AUGER_Z), ModBlocks.DRILL_AUGER.get().defaultBlockState().setValue(MineMachineBlock.LOW, y == AUGER_LOW));
        }
        Direction[] face = {Direction.WEST, Direction.NORTH, Direction.NORTH};
        for (int i = 0; i < TAMPERS.length; i++) {
            out.put(TAMPERS[i], ModBlocks.MINE_TAMPER.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, face[i]));
        }
        return out;
    }

    /** Las máquinas de esta excavación, listas para usar (en una antigua las pone); null si la perforadora no está. */
    @Nullable
    public static MineRig at(ServerLevel level, BlockPos console) {
        BlockPos origin = console.subtract(CONSOLE);
        if (!level.getBlockState(origin.offset(TOWER)).is(ModWorldBlocks.INFERNAL_CASING.get())) {
            return null;
        }
        layout().forEach((off, state) -> {
            BlockPos p = origin.offset(off);
            BlockState there = level.getBlockState(p);
            if (there.is(state.getBlock()) || there.canBeReplaced() || there.is(Blocks.POLISHED_BASALT)) {
                level.setBlock(p, state, 3);
            }
        });
        return new MineRig(origin);
    }

    public boolean owns(BlockPos pos) {
        return layout().containsKey(pos.subtract(origin));
    }

    public BlockPos panel() {
        return origin.offset(PANEL);
    }

    public BlockPos tamper(int i) {
        return origin.offset(TAMPERS[i]);
    }

    /** Pie de la broca. */
    public Vec3 auger() {
        return Vec3.atBottomCenterOf(origin.offset(AUGER_X, AUGER_LOW, AUGER_Z));
    }

    /** Hueco libre junto a cada pisón (para salir de la tierra sin quedar encajado en cofres, gradas o rampa). */
    private static final double[][] BESIDE = {{19.5, 7.6}, {19.5, 20.5}, {11.5, 23.0}};

    Vec3 beside(Vec3 tamper) {
        for (int i = 0; i < TAMPERS.length; i++) {
            if (Vec3.atBottomCenterOf(tamper(i)).distanceToSqr(tamper) < 1.0) {
                return new Vec3(origin.getX() + BESIDE[i][0], tamper.y, origin.getZ() + BESIDE[i][1]);
            }
        }
        return tamper;
    }

    /** Sitio despejado al este de la broca (lejos de la rampa), desde donde se la puede embestir en línea recta. */
    Vec3 runUp() {
        return Vec3.atBottomCenterOf(origin.offset(18, -7, 9));
    }

    /** Un punto libre del fondo por donde rondar. */
    Vec3 roam(net.minecraft.util.RandomSource random) {
        return Vec3.atBottomCenterOf(origin.offset(11 + random.nextInt(12), -7, 10 + random.nextInt(4)));
    }

    public Phase drill() {
        return drill;
    }

    public boolean tamping(int i) {
        return working[i] > 0;
    }

    public int tampers() {
        return TAMPERS.length;
    }

    @Nullable
    String start(BlockPos pos) {
        BlockPos off = pos.subtract(origin);
        for (int i = 0; i < TAMPERS.length; i++) {
            if (TAMPERS[i].equals(off)) {
                if (working[i] > 0 || resting[i] > 0) {
                    return working[i] > 0 ? "busy" : "resting";
                }
                working[i] = TAMP;
                return null;
            }
        }
        if (drill != Phase.READY) {
            return drill == Phase.SPENT ? "jammed" : "busy";
        }
        drill = Phase.STARTING;
        drillLeft = SPIN_UP;
        return null;
    }

    /** La broca se atasca con la placa que acaba de arrancar. */
    void jam(ServerLevel level) {
        drill = Phase.SPENT;
        drillLeft = JAM;
        showDrill(level);
        silence(level);
        level.playSound(null, BlockPos.containing(auger()), ModSounds.DRILL_SPUTTER.get(), SoundSource.BLOCKS, 3.0F, 0.5F);
    }

    /** El Devorador muerde un pisón que está cerca de ahí: se para. */
    void bite(ServerLevel level, Vec3 at) {
        for (int i = 0; i < TAMPERS.length; i++) {
            if (working[i] > 0 && Vec3.atBottomCenterOf(tamper(i)).distanceToSqr(at) < 9.0) {
                working[i] = 0;
                resting[i] = TAMPER_REST;
                show(level, tamper(i), Phase.SPENT, true);
            }
        }
    }

    void tick(ServerLevel level) {
        if (drill != Phase.READY) {
            tickDrill(level);
        }
        for (int i = 0; i < TAMPERS.length; i++) {
            BlockPos p = tamper(i);
            if (working[i] > 0) {
                int t = --working[i];
                if (t == 0) {
                    resting[i] = TAMPER_REST;
                    show(level, p, Phase.SPENT, true);
                } else if (t % 10 == 9) {
                    show(level, p, Phase.RUNNING, false);
                } else if (t % 10 == 4) {                                             // golpe
                    show(level, p, Phase.RUNNING, true);
                    level.playSound(null, p, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.6F, 0.5F);
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState()),
                            p.getX() + 0.5, p.getY() + 0.15, p.getZ() + 0.5, 14, 0.6, 0.05, 0.6, 0.12);
                }
            } else if (resting[i] > 0 && --resting[i] == 0) {
                show(level, p, Phase.READY, false);
                level.playSound(null, p, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.2F, 0.8F);
            }
        }
    }

    private void tickDrill(ServerLevel level) {
        Vec3 a = auger();
        BlockPos at = BlockPos.containing(a);
        int t = --drillLeft;
        if (drill == Phase.STARTING) {
            if (t == SPIN_UP - 1 || t == SPIN_UP / 2) {
                showDrill(level);
                level.playSound(null, at, ModSounds.DRILL_REV.get(), SoundSource.BLOCKS, 3.0F, t > SPIN_UP / 2 ? 0.5F : 0.65F);
            }
            if (t <= 0) {
                drill = Phase.RUNNING;
                drillLeft = DRILL_RUN;
                showDrill(level);
            }
        } else if (drill == Phase.RUNNING) {
            if (t % 60 == 59) {
                level.playSound(null, at, ModSounds.DRILL_LOOP.get(), SoundSource.BLOCKS, 3.5F, 0.6F);
            }
            if (t % 3 == 0) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState()), a.x, a.y + 0.2, a.z, 8, 0.6, 0.1, 0.6, 0.2);
                level.sendParticles(ParticleTypes.LAVA, a.x, a.y + 0.2, a.z, 1, 0.4, 0.1, 0.4, 0.0);
            }
            if (t <= 0) {
                drill = Phase.SPENT;                                                   // nadie picó: se para a enfriar
                drillLeft = DRILL_REST;
                showDrill(level);
                silence(level);
            }
        } else {
            if (t % 8 == 0) {
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, a.x, a.y + 1.5, a.z, 1, 0.4, 0.8, 0.4, 0.01);
            }
            if (t <= 0) {
                drill = Phase.READY;
                showDrill(level);
                level.playSound(null, panel(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 2.5F, 1.0F);
            }
        }
    }

    private void showDrill(ServerLevel level) {
        show(level, panel(), drill, false);
        for (int y = AUGER_LOW; y <= AUGER_TOP; y++) {
            show(level, origin.offset(AUGER_X, y, AUGER_Z), drill, y == AUGER_LOW);
        }
    }

    private static void show(ServerLevel level, BlockPos p, Phase phase, boolean low) {
        BlockState s = level.getBlockState(p);
        if (s.getBlock() instanceof MineMachineBlock) {
            level.setBlock(p, s.setValue(MineMachineBlock.PHASE, phase).setValue(MineMachineBlock.LOW, low), 2);
        }
    }

    private void silence(ServerLevel level) {
        var packet = new ClientboundStopSoundPacket(ModSounds.DRILL_LOOP.getId(), SoundSource.BLOCKS);
        for (ServerPlayer p : level.players()) {
            if (p.position().distanceToSqr(auger()) < 80 * 80) {
                p.connection.send(packet);
            }
        }
    }

    /** Fin de la pelea: todo parado y listo. */
    public void reset(ServerLevel level) {
        if (drill == Phase.RUNNING) {
            silence(level);
        }
        drill = Phase.READY;
        showDrill(level);
        for (int i = 0; i < TAMPERS.length; i++) {
            working[i] = resting[i] = 0;
            show(level, tamper(i), Phase.READY, false);
        }
    }
}
