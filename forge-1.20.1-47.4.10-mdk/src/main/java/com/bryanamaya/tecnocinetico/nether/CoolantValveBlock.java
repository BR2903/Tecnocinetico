package com.bryanamaya.tecnocinetico.nether;

import com.bryanamaya.tecnocinetico.block.ModBlocks;
import com.bryanamaya.tecnocinetico.block.ModWorldBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Válvula de refrigerante de los pilares de la Fundición del Abismo. Al abrirla suelta un chorro durante
 * {@link #OPEN_TICKS}: si el {@link AbyssFoundryEntity Fundidor} está delante, el choque térmico le agrieta la coraza
 * (lo comprueba él). Después tarda {@link #REFILL_TICKS} en recuperar presión. Solo tiene presión durante la pelea.
 * Indestructible y sin objeto: es parte de la arena.
 */
public class CoolantValveBlock extends HorizontalDirectionalBlock implements ArenaControl {

    public enum Pressure implements StringRepresentable {
        READY, OPEN, EMPTY;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Pressure> PRESSURE = EnumProperty.create("pressure", Pressure.class);
    public static final int OPEN_TICKS = 40, REFILL_TICKS = 500;
    /** Alcance del chorro delante de la válvula y hacia los lados. */
    public static final double REACH = 6.5, SIDE = 3.5;

    /** Sitio de las cuatro válvulas respecto a donde despierta el Fundidor (InfernalSitePiece.foundry). */
    private static final int[][] OFFSETS = {{-4, 1, -1}, {5, 1, -1}, {-4, 1, 11}, {5, 1, 11}};

    private static final VoxelShape NORTH = box(2, 1, 9, 14, 15, 16), SOUTH = box(2, 1, 0, 14, 15, 7),
            WEST = box(9, 1, 2, 16, 15, 14), EAST = box(0, 1, 2, 7, 15, 14);

    public CoolantValveBlock() {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()
                .sound(SoundType.METAL).pushReaction(PushReaction.BLOCK).lightLevel(s -> s.getValue(PRESSURE) == Pressure.EMPTY ? 0 : 7));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PRESSURE, Pressure.READY));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PRESSURE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
            default -> NORTH;
        };
    }

    // ------------------------------------------------------------------ sitio en la arena

    /** Estado de la válvula número {@code i} (las pares miran al este y las impares al oeste: hacia el centro). */
    public static BlockState placed(int i) {
        return ModBlocks.COOLANT_VALVE.get().defaultBlockState().setValue(FACING, i % 2 == 0 ? Direction.EAST : Direction.WEST);
    }

    /** Las válvulas de la arena; si es una fundición generada antes de que existieran, las pone en sus pilares. */
    public static List<BlockPos> findOrPlace(ServerLevel level, BlockPos home) {
        List<BlockPos> out = new ArrayList<>();
        for (int i = 0; i < OFFSETS.length; i++) {
            BlockPos p = home.offset(OFFSETS[i][0], OFFSETS[i][1], OFFSETS[i][2]);
            BlockState there = level.getBlockState(p), valve = placed(i);
            if (there.canBeReplaced() && level.getBlockState(p.relative(valve.getValue(FACING).getOpposite())).is(ModWorldBlocks.INFERNAL_CASING.get())) {
                level.setBlock(p, valve, 3);
                out.add(p);
            } else if (there.is(ModBlocks.COOLANT_VALVE.get())) {
                if (there.getValue(PRESSURE) != Pressure.READY) {
                    level.setBlock(p, there.setValue(PRESSURE, Pressure.READY), 3);              // pelea nueva: a tope
                }
                out.add(p);
            }
        }
        return out;
    }

    /** ¿Alcanza el chorro de esta válvula (abierta) a ese punto? */
    public static boolean hits(BlockState state, BlockPos valve, Vec3 target) {
        if (!state.is(ModBlocks.COOLANT_VALVE.get()) || state.getValue(PRESSURE) != Pressure.OPEN) {
            return false;
        }
        Direction f = state.getValue(FACING);
        double dx = target.x - (valve.getX() + 0.5), dz = target.z - (valve.getZ() + 0.5);
        double front = dx * f.getStepX() + dz * f.getStepZ(), side = Math.abs(dx * f.getStepZ()) + Math.abs(dz * f.getStepX());
        return front > -1.0 && front <= REACH && side <= SIDE && Math.abs(target.y - valve.getY()) < 4.0;
    }

    /** Chorro de refrigerante (lo dibuja el servidor mientras está abierta). */
    static void jet(ServerLevel level, BlockPos valve, BlockState state) {
        Direction f = state.getValue(FACING);
        Vec3 from = Vec3.atCenterOf(valve).add(f.getStepX() * 0.3, -0.1, f.getStepZ() * 0.3);
        for (int i = 0; i < 5; i++) {
            double d = 0.5 + i * 1.2;
            level.sendParticles(ParticleTypes.CLOUD, from.x + f.getStepX() * d, from.y - 0.1 * i, from.z + f.getStepZ() * d,
                    3, 0.15 + 0.12 * i, 0.15 + 0.1 * i, 0.15 + 0.12 * i, 0.02);
            level.sendParticles(ParticleTypes.SNOWFLAKE, from.x + f.getStepX() * d, from.y - 0.1 * i, from.z + f.getStepZ() * d,
                    2, 0.2 + 0.12 * i, 0.2, 0.2 + 0.12 * i, 0.03);
        }
    }

    // ------------------------------------------------------------------ uso

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            String problem = open(server, pos, state);
            if (problem != null) {
                player.displayClientMessage(Component.translatable("message.tecnocinetico.valve." + problem).withStyle(ChatFormatting.GRAY), true);
                server.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 0.8F, 0.7F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Abre la válvula. Devuelve null si se abrió o el motivo (clave del mensaje) por el que no. */
    public static String open(ServerLevel level, BlockPos pos, BlockState state) {
        AbyssFoundryEntity boss = level.getEntitiesOfClass(AbyssFoundryEntity.class, new AABB(pos).inflate(NetherBossEntity.ARENA),
                b -> b.isAlive() && b.shell() != AbyssFoundryEntity.SHELL_NONE).stream().findFirst().orElse(null);
        if (boss == null) {
            return "idle";
        }
        if (state.getValue(PRESSURE) != Pressure.READY) {
            return "empty";
        }
        if (boss.shell() == AbyssFoundryEntity.SHELL_CRACKED) {
            return "cracked";                                                       // no se desperdicia
        }
        BlockState open = state.setValue(PRESSURE, Pressure.OPEN);
        level.setBlock(pos, open, 3);
        level.scheduleTick(pos, state.getBlock(), OPEN_TICKS);
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 2.0F, 0.6F);
        level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1.5F, 0.6F);
        for (Player p : level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(REACH), p -> hits(open, pos, p.position()))) {
            p.clearFire();                                                          // el chorro también alivia a los jugadores
            p.getPersistentData().putFloat(NetherHazards.HEAT, Math.max(0.0F, NetherHazards.heat(p) - 40.0F));
        }
        return null;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(PRESSURE) == Pressure.OPEN) {
            level.setBlock(pos, state.setValue(PRESSURE, Pressure.EMPTY), 3);
            level.scheduleTick(pos, this, REFILL_TICKS);
        } else if (state.getValue(PRESSURE) == Pressure.EMPTY) {
            level.setBlock(pos, state.setValue(PRESSURE, Pressure.READY), 3);
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.5F, 1.2F);
        }
    }
}
