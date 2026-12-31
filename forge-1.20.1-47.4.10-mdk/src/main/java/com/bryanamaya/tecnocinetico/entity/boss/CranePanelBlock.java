package com.bryanamaya.tecnocinetico.entity.boss;

import com.bryanamaya.tecnocinetico.nether.ArenaControl;
import com.bryanamaya.tecnocinetico.nether.NetherBossEntity;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Locale;

/** Mando de la grúa de la Mina de Contención: su palanca suelta la carga o la vuelve a subir ({@link ContainmentRig}). */
public class CranePanelBlock extends HorizontalDirectionalBlock implements ArenaControl {

    /** READY: la carga está arriba; MOVING: cayendo o subiendo; DOWN: en el suelo. */
    public enum Lamp implements StringRepresentable {
        READY, MOVING, DOWN;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Lamp> LAMP = EnumProperty.create("lamp", Lamp.class);
    private static final VoxelShape NORTH = box(1, 1, 9, 15, 15, 16), SOUTH = box(1, 1, 0, 15, 15, 7),
            WEST = box(9, 1, 1, 16, 15, 15), EAST = box(0, 1, 1, 7, 15, 15);

    public CranePanelBlock() {
        super(Properties.of().mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()
                .sound(SoundType.METAL).pushReaction(PushReaction.BLOCK).lightLevel(s -> s.getValue(LAMP) == Lamp.DOWN ? 0 : 7));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LAMP, Lamp.READY));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LAMP);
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

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide) {
            String problem = "idle";
            for (SuppressorEntity boss : level.getEntitiesOfClass(SuppressorEntity.class, new AABB(pos).inflate(NetherBossEntity.ARENA), SuppressorEntity::isAlive)) {
                if (boss.rig() != null && boss.rig().owns(pos)) {
                    problem = boss.rig().pull();
                }
            }
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1.0F, problem == null ? 0.9F : 0.6F);
            if (problem != null) {
                player.displayClientMessage(Component.translatable("message.tecnocinetico.crane." + problem).withStyle(ChatFormatting.GRAY), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
