package com.bryanamaya.tecnocinetico.nether;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.MapColor;

/** Tubería de refrigerante de la Fundición del Abismo: va del tanque a cada válvula. Parte de la arena, sin objeto. */
public class CoolantPipeBlock extends PipeBlock {

    public CoolantPipeBlock() {
        super(0.1875F, BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).noLootTable().noOcclusion()
                .sound(SoundType.METAL));
        BlockState s = stateDefinition.any();
        for (var p : PROPERTY_BY_DIRECTION.values()) {
            s = s.setValue(p, false);
        }
        registerDefaultState(s);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }
}
