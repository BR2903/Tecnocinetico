package com.bryanamaya.tecnocinetico.compat.jei;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.block.ModBlocks;
import com.bryanamaya.tecnocinetico.fluid.ModFluids;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.machine.FissionReactorBlockEntity;
import com.bryanamaya.tecnocinetico.machine.FuelGeneratorBlockEntity;
import com.bryanamaya.tecnocinetico.machine.OilPumpBlockEntity;
import com.bryanamaya.tecnocinetico.machine.RefineryBlockEntity;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.fluids.FluidStack;

import java.util.List;

/**
 * Categorías de JEI de las máquinas de líquidos y energía (Bomba de Extracción, Refinería, Generador de Combustible y
 * Reactor de Fisión): tanque y objeto de entrada, tanque y objeto de salida, y dos líneas de texto.
 */
public class FluidMachineRecipeCategory implements IRecipeCategory<FluidMachineRecipeCategory.Entry> {

    public record Entry(FluidStack inFluid, ItemStack in, ItemStack out, FluidStack outFluid, Component line1, Component line2) {}

    public static final RecipeType<Entry> OIL_PUMP = type("oil_pump");
    public static final RecipeType<Entry> REFINERY = type("refinery");
    public static final RecipeType<Entry> GENERATOR = type("fuel_generator");
    public static final RecipeType<Entry> REACTOR = type("fission_reactor");
    public static final List<RecipeType<Entry>> ALL = List.of(OIL_PUMP, REFINERY, GENERATOR, REACTOR);

    private static final int TANK_CAP = 1000;

    private final RecipeType<Entry> type;
    private final Component title;
    private final IDrawable icon, slot, arrow;

    public FluidMachineRecipeCategory(IGuiHelper gui, RecipeType<Entry> type) {
        ItemStack block = new ItemStack(block(type));
        this.type = type;
        this.title = block.getHoverName();
        this.icon = gui.createDrawableItemStack(block);
        this.slot = gui.getSlotDrawable();
        this.arrow = gui.getRecipeArrow();
    }

    private static RecipeType<Entry> type(String id) {
        return RecipeType.create(Tecnocinetico.MOD_ID, id, Entry.class);
    }

    public static ItemLike block(RecipeType<Entry> t) {
        return t == OIL_PUMP ? ModBlocks.OIL_PUMP.get() : t == REFINERY ? ModBlocks.REFINERY.get()
                : t == GENERATOR ? ModBlocks.FUEL_GENERATOR.get() : ModItems.FISSION_REACTOR_KIT.get();
    }

    public static List<Entry> recipes(RecipeType<Entry> t) {
        ItemStack none = ItemStack.EMPTY;
        FluidStack dry = FluidStack.EMPTY;
        if (t == OIL_PUMP) {
            return List.of(new Entry(dry, none, none, new FluidStack(ModFluids.CRUDE_OIL.get(), 1000),
                    MachineRecipeCategory.time(OilPumpBlockEntity.TICKS, OilPumpBlockEntity.PER_TICK), text("pump_pocket")));
        }
        if (t == REFINERY) {
            int c = RefineryBlockEntity.CYCLES_PER_TAR;
            return List.of(
                    new Entry(new FluidStack(ModFluids.CRUDE_OIL.get(), RefineryBlockEntity.CRUDE_PER_CYCLE * c), none, new ItemStack(ModItems.TAR.get()),
                            new FluidStack(ModFluids.GASOLINE.get(), RefineryBlockEntity.GASOLINE_PER_CYCLE * c),
                            MachineRecipeCategory.time(RefineryBlockEntity.TICKS * c, RefineryBlockEntity.PER_TICK), Component.empty()),
                    new Entry(new FluidStack(ModFluids.GASOLINE.get(), RefineryBlockEntity.CANISTER_MB), new ItemStack(Items.IRON_INGOT),
                            new ItemStack(ModItems.FUEL_CANISTER.get()), dry, text("canning"), Component.empty()),
                    new Entry(new FluidStack(ModFluids.GASOLINE.get(), RefineryBlockEntity.CANISTER_MB), new ItemStack(ModItems.EMPTY_FUEL_CANISTER.get()),
                            new ItemStack(ModItems.FUEL_CANISTER.get()), dry, text("canning"), Component.empty()));
        }
        if (t == GENERATOR) {
            return List.of(
                    burn(new FluidStack(ModFluids.GASOLINE.get(), 1000), none, 1000, FuelGeneratorBlockEntity.GASOLINE_FE),
                    burn(new FluidStack(ModFluids.KINETIC_FUEL.get(), 1000), none, 1000, FuelGeneratorBlockEntity.KINETIC_FE),
                    burn(dry, new ItemStack(ModItems.FUEL_CANISTER.get()), FuelGeneratorBlockEntity.CANISTER_MB, FuelGeneratorBlockEntity.GASOLINE_FE),
                    burn(dry, new ItemStack(ModItems.KINETIC_FUEL_CELL.get()), FuelGeneratorBlockEntity.CELL_MB, FuelGeneratorBlockEntity.KINETIC_FE));
        }
        return List.of(new Entry(dry, new ItemStack(ModItems.URANIUM_FUEL_ROD.get()), new ItemStack(ModItems.DEPLETED_FUEL_ROD.get()), dry,
                text("reactor_power", FissionReactorBlockEntity.MAX_FE_PER_TICK), text("reactor_cooling")));
    }

    private static Entry burn(FluidStack fluid, ItemStack item, int mb, int fePerTick) {
        int ticks = mb * FuelGeneratorBlockEntity.TICKS_PER_MB;
        var empty = com.bryanamaya.tecnocinetico.item.custom.FuelContainers.emptyOf(item.getItem());
        return new Entry(fluid, item, empty == null ? ItemStack.EMPTY : new ItemStack(empty), FluidStack.EMPTY,
                text("generates", fePerTick, ticks / 20), text("generates_total", String.format("%,d", (long) ticks * fePerTick)));
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("jei.tecnocinetico." + key, args);
    }

    @Override
    public RecipeType<Entry> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return title;
    }

    @Override
    public int getWidth() {
        return 176;
    }

    @Override
    public int getHeight() {
        return 66;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder b, Entry e, IFocusGroup focuses) {
        fluid(b, RecipeIngredientRole.INPUT, 5, e.inFluid());
        if (!e.in().isEmpty()) {
            b.addSlot(RecipeIngredientRole.INPUT, 33, 14).addItemStack(e.in());
        }
        if (!e.out().isEmpty()) {
            b.addSlot(RecipeIngredientRole.OUTPUT, 97, 14).addItemStack(e.out());
        }
        fluid(b, RecipeIngredientRole.OUTPUT, 125, e.outFluid());
    }

    /** Tanque; el cubo del líquido va oculto para que también salga al buscar sus recetas o usos. */
    static void fluid(IRecipeLayoutBuilder b, RecipeIngredientRole role, int x, FluidStack f) {
        if (!f.isEmpty()) {
            b.addSlot(role, x, 5).addFluidStack(f.getFluid(), f.getAmount()).setFluidRenderer(TANK_CAP, false, 16, 34);
            bucket(b, role, f.getFluid());
        }
    }

    static void bucket(IRecipeLayoutBuilder b, RecipeIngredientRole role, net.minecraft.world.level.material.Fluid fluid) {
        if (fluid.getBucket() != Items.AIR) {
            b.addInvisibleIngredients(role).addItemStack(new ItemStack(fluid.getBucket()));
        }
    }

    @Override
    public void draw(Entry e, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        if (!e.inFluid().isEmpty()) {
            g.fill(4, 4, 22, 40, 0xFF373737);
        }
        if (!e.in().isEmpty()) {
            slot.draw(g, 32, 13);
        }
        arrow.draw(g, 62, 13);
        if (!e.out().isEmpty()) {
            slot.draw(g, 96, 13);
        }
        if (!e.outFluid().isEmpty()) {
            g.fill(124, 4, 142, 40, 0xFF373737);
        }
        var font = Minecraft.getInstance().font;
        g.drawString(font, e.line1(), 4, 45, 0x404040, false);
        g.drawString(font, e.line2(), 4, 56, 0x808080, false);
    }
}
