package com.bryanamaya.tecnocinetico.machine;

import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

/**
 * Horno Eléctrico: las recetas del horno normal, con energía. Dos huecos de mejora de hasta {@link #MAX_LEVEL} piezas:
 * Bobinas (más rápido, mismo gasto por objeto) y Aislante (menos energía por objeto).
 */
public class ElectricFurnaceBlockEntity extends ElectricMachineBlockEntity {

    public static final int COIL_SLOT = 1, INSULATION_SLOT = 2, MAX_LEVEL = 3;
    private static final int[] TICKS = {160, 110, 70, 40}, ENERGY = {6_400, 4_800, 3_200, 1_920};
    private final RecipeManager.CachedCheck<Container, SmeltingRecipe> recipes = RecipeManager.createCheck(RecipeType.SMELTING);
    /** Experiencia de lo cocinado: la cobra quien vacía la salida a mano. */
    private float experience;

    public ElectricFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(MachineBlockEntities.ELECTRIC_FURNACE.get(), MachineKind.ELECTRIC_FURNACE, pos, state);
    }

    /** Ticks por objeto con ese número de bobinas. */
    public static int ticks(int coils) {
        return TICKS[Mth.clamp(coils, 0, MAX_LEVEL)];
    }

    /** FE por tick con esas mejoras. */
    public static int perTick(int coils, int insulation) {
        return Mth.positiveCeilDiv(ENERGY[Mth.clamp(insulation, 0, MAX_LEVEL)], ticks(coils));
    }

    private Optional<SmeltingRecipe> recipe(ItemStack stack) {
        return level == null || stack.isEmpty() ? Optional.empty() : recipes.getRecipeFor(new SimpleContainer(stack), level);
    }

    @Override
    protected boolean accepts(int slot, ItemStack stack) {
        return switch (slot) {
            case COIL_SLOT -> stack.is(ModItems.FURNACE_COIL.get());
            case INSULATION_SLOT -> stack.is(ModItems.FURNACE_INSULATION.get());
            default -> recipe(stack).isPresent();
        };
    }

    @Override
    protected int slotLimit(int slot) {
        return slot == COIL_SLOT || slot == INSULATION_SLOT ? MAX_LEVEL : super.slotLimit(slot);
    }

    @Override
    protected boolean work() {
        var r = recipe(input(0)).orElse(null);
        if (r == null) {
            return false;
        }
        ItemStack out = r.assemble(new SimpleContainer(input(0)), level.registryAccess());
        if (out.isEmpty() || !fits(0, out)) {
            return false;
        }
        int coils = input(COIL_SLOT).getCount();
        if (advance(ticks(coils), perTick(coils, input(INSULATION_SLOT).getCount()))) {
            items.extractItem(0, 1, false);
            output(0, out);
            experience += r.getExperience();
        }
        return true;
    }

    @Override
    public void onOutputTaken(Player player) {
        if (experience > 0 && level instanceof ServerLevel server) {
            int xp = Mth.floor(experience);
            if (server.random.nextFloat() < experience - xp) {
                xp++;
            }
            experience = 0;
            setChanged();
            if (xp > 0) {
                ExperienceOrb.award(server, player.position(), xp);
            }
        }
    }

    @Override
    protected void effects(ServerLevel level, long time) {
        loop(SoundEvents.FURNACE_FIRE_CRACKLE, time, 30);
        if (time % 8 == 0) {
            var p = worldPosition.getCenter();
            level.sendParticles(ParticleTypes.SMOKE, p.x, p.y + 0.6, p.z, 1, 0.15, 0.02, 0.15, 0.005);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putFloat("experience", experience);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        experience = tag.getFloat("experience");
    }
}
