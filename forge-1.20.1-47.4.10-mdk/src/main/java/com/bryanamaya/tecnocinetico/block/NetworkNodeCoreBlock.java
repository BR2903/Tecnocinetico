package com.bryanamaya.tecnocinetico.block;

import com.bryanamaya.tecnocinetico.lore.CapatazNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Núcleo de la Red: el corazón de un Centro de Datos principal (nodo sin jefe de la red del Capataz). Romperlo
 * (a mano o con explosivos) destruye el nodo para siempre. Duro como la obsidiana y no suelta nada.
 */
public class NetworkNodeCoreBlock extends Block {

    public NetworkNodeCoreBlock(Properties props) {
        super(props);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        super.playerWillDestroy(level, pos, state, player);
        if (level instanceof ServerLevel sl && !player.isCreative()) {
            CapatazNetwork.destroyNear(sl, pos, CapatazNetwork.Type.DATA, player instanceof ServerPlayer sp ? sp : null);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        super.onRemove(state, level, pos, newState, moving);
        if (!newState.is(this) && !moving && level instanceof ServerLevel sl) {
            CapatazNetwork.destroyNear(sl, pos, CapatazNetwork.Type.DATA, null);   // explosiones y demás
        }
    }
}
