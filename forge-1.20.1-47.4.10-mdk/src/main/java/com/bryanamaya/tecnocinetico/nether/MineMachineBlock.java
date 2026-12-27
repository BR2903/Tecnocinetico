package com.bryanamaya.tecnocinetico.nether;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Máquinas de la Excavación de Escoria que se usan en la pelea del {@link SlagDevourerEntity Devorador}: el cuadro de
 * mando de la perforadora, su broca y los pisones. El bloque solo guarda el aspecto; los tiempos los lleva
 * {@link MineRig} desde el jefe. Indestructibles y sin objeto: son parte de la arena.
 */
public class MineMachineBlock extends HorizontalDirectionalBlock implements ArenaControl {

    public enum Kind { PANEL, AUGER, TAMPER }

    public enum Phase implements StringRepresentable {
        READY, STARTING, RUNNING, SPENT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Phase> PHASE = EnumProperty.create("phase", Phase.class);
    /** Broca: el tramo de la punta. Pisón: la maza abajo. */
    public static final BooleanProperty LOW = BooleanProperty.create("low");

    private static final VoxelShape AUGER = box(2, 0, 2, 14, 16, 14), TAMPER = box(1, 0, 1, 15, 16, 15);
    private static final VoxelShape NORTH = box(1, 1, 9, 15, 15, 16), SOUTH = box(1, 1, 0, 15, 15, 7),
            WEST = box(9, 1, 1, 16, 15, 15), EAST = box(0, 1, 1, 7, 15, 15);

    public final Kind kind;

    public MineMachineBlock(Kind kind) {
        super(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()
                .sound(SoundType.METAL).pushReaction(PushReaction.BLOCK)
                .lightLevel(s -> kind == Kind.AUGER || s.getValue(PHASE) == Phase.SPENT ? 0 : 7));
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(PHASE, Phase.READY).setValue(LOW, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PHASE, LOW);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (kind) {
            case AUGER -> AUGER;
            case TAMPER -> TAMPER;
            case PANEL -> switch (state.getValue(FACING)) {
                case SOUTH -> SOUTH;
                case WEST -> WEST;
                case EAST -> EAST;
                default -> NORTH;
            };
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (kind == Kind.AUGER) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            String problem = start(level, pos);
            if (problem != null) {
                player.displayClientMessage(Component.translatable("message.tecnocinetico.mine." + problem).withStyle(ChatFormatting.GRAY), true);
                level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6F, 0.6F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Arranca la máquina. Devuelve null si arrancó o el motivo (clave del mensaje) por el que no. */
    public static String start(Level level, BlockPos pos) {
        for (SlagDevourerEntity boss : level.getEntitiesOfClass(SlagDevourerEntity.class, new AABB(pos).inflate(NetherBossEntity.ARENA), SlagDevourerEntity::isAlive)) {
            if (boss.rig() != null && boss.rig().owns(pos)) {
                return boss.platesLeft() == 0 ? "useless" : boss.rig().start(pos);
            }
        }
        return "idle";
    }
}
