package com.bryanamaya.tecnocinetico.block.custom;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;

import java.util.Locale;

/**
 * Conducto de la Mina de Contención, encastrado en el suelo: lleva la energía de cada ancla al centro. Rojo si alimenta el
 * escudo, rojo latiendo el del ancla activa, celeste (cinetrita) si está desviado. Lo cambia la instalación durante la
 * pelea; irrompible y sin objeto.
 */
public class ContainmentConduitBlock extends Block {

    public enum Flow implements StringRepresentable {
        OFF, RED, PULSE, CYAN;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Shape implements StringRepresentable {
        X, Z, NODE;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<Flow> FLOW = EnumProperty.create("flow", Flow.class);
    public static final EnumProperty<Shape> SHAPE = EnumProperty.create("shape", Shape.class);

    public ContainmentConduitBlock() {
        super(Properties.of().mapColor(MapColor.METAL).strength(-1.0F, 3600000.0F).noLootTable().sound(SoundType.METAL)
                .lightLevel(s -> s.getValue(FLOW) == Flow.OFF ? 0 : 7));
        registerDefaultState(stateDefinition.any().setValue(FLOW, Flow.OFF).setValue(SHAPE, Shape.NODE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FLOW, SHAPE);
    }
}
