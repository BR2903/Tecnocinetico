package com.bryanamaya.tecnocinetico.block.custom;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Compuerta de la Mina de Contención (3×3, enterrada). Desde fuera la abre quien lleve encima un objeto de la etiqueta
 * {@link #KEYS} (o en creativo); desde dentro, cualquiera. Se cierra sola a los {@link #OPEN_TICKS} si no hay nadie en el
 * hueco. Abierta se puede trepar, para salir desde la escalera.
 */
public class ContainmentHatchBlock extends Block {

    public static final TagKey<Item> KEYS = ItemTags.create(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "containment_keys"));
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final int OPEN_TICKS = 200;

    public ContainmentHatchBlock() {
        super(Properties.of().mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()
                .sound(SoundType.NETHERITE_BLOCK).pushReaction(PushReaction.BLOCK));
        registerDefaultState(stateDefinition.any().setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
    }

    private List<BlockPos> leaves(BlockGetter level, BlockPos pos) {
        List<BlockPos> out = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, 0, -2), pos.offset(2, 0, 2))) {
            if (level.getBlockState(p).is(this)) {
                out.add(p.immutable());
            }
        }
        return out;
    }

    public static boolean mayOpen(Player player, BlockPos pos) {
        return player.isCreative() || player.getY() < pos.getY() || player.getInventory().contains(KEYS);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(OPEN)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            if (mayOpen(player, pos)) {
                set(server, pos, true);
                server.scheduleTick(pos, this, OPEN_TICKS);
            } else {
                player.displayClientMessage(Component.translatable("message.tecnocinetico.hatch_sealed").withStyle(ChatFormatting.RED), true);
                level.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1.0F, 0.5F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void set(ServerLevel level, BlockPos pos, boolean open) {
        for (BlockPos p : leaves(level, pos)) {
            level.setBlock(p, defaultBlockState().setValue(OPEN, open), 2);
        }
        level.playSound(null, pos, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 2.5F, 0.5F);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(OPEN)) {
            return;
        }
        if (level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(2, 0.5, 2)).isEmpty()) {
            set(level, pos, false);
        } else {
            level.scheduleTick(pos, this, 20);
        }
    }
}
