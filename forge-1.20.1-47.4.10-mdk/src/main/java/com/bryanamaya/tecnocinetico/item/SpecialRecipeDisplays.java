package com.bryanamaya.tecnocinetico.item;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.gear.GadgetItem;
import com.bryanamaya.tecnocinetico.gear.GearRecipes;
import com.bryanamaya.tecnocinetico.gear.JetpackItem;
import com.bryanamaya.tecnocinetico.gear.NetherGadgetItem;
import com.bryanamaya.tecnocinetico.gear.RechargeItem;
import com.bryanamaya.tecnocinetico.item.custom.AmmoPackItem;
import com.bryanamaya.tecnocinetico.item.custom.KineticRounds;
import com.bryanamaya.tecnocinetico.item.custom.MagazineItem;
import com.bryanamaya.tecnocinetico.item.custom.MagazineLoadingRecipe;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Ejemplos de las recetas especiales de la mesa (las que conservan datos del objeto: mejorar y recargar gadgets, llenar
 * cargadores). Minecraft y JEI no saben enseñarlas solas. El resultado lo calcula la propia receta, así que lo que se
 * enseña es siempre lo que sale (lo comprueba {@code RecipeDisplayGameTests}).
 */
public final class SpecialRecipeDisplays {

    public record Display(String id, List<ItemStack> inputs, ItemStack output) {}

    private SpecialRecipeDisplays() {}

    public static List<Display> all() {
        List<Display> out = new ArrayList<>();
        CustomRecipe jet = new GearRecipes.JetpackUpgrade(id("jetpack_upgrade"), CraftingBookCategory.EQUIPMENT);
        CustomRecipe nether = new GearRecipes.NetherGadgetUpgrade(id("nether_gadget_upgrade"), CraftingBookCategory.EQUIPMENT);
        CustomRecipe recharge = new GearRecipes.Recharge(id("gadget_recharge"), CraftingBookCategory.EQUIPMENT);
        CustomRecipe load = new MagazineLoadingRecipe(id("magazine_loading"), CraftingBookCategory.EQUIPMENT);

        for (int level = 1; level < JetpackItem.MAX_LEVEL; level++) {
            ItemStack pack = new ItemStack(ModItems.JETPACK.get());
            JetpackItem.setLevel(pack, level);
            add(out, jet, "jetpack_mk" + (level + 1), List.of(pack, new ItemStack((level == 1 ? ModItems.JETPACK_KIT_2 : ModItems.JETPACK_KIT_3).get())));
        }
        CustomRecipe uranium = new GearRecipes.UraniumCell(id("uranium_cell_install"), CraftingBookCategory.EQUIPMENT);
        for (var gadget : List.of(ModItems.NIGHT_VISION_VISOR, ModItems.BIO_SCANNER, ModItems.AQUA_PROPULSOR)) {
            add(out, uranium, "uranium_cell_" + gadget.getId().getPath(), List.of(new ItemStack(gadget.get()), new ItemStack(ModItems.URANIUM_CELL.get())));
        }
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            String name = ForgeRegistries.ITEMS.getKey(item).getPath();
            if (item instanceof NetherGadgetItem) {
                for (int level = 1; level < NetherGadgetItem.MAX_LEVEL; level++) {
                    ItemStack gadget = new ItemStack(item);
                    NetherGadgetItem.setLevel(gadget, level);
                    add(out, nether, name + "_mk" + (level + 1), List.of(gadget,
                            new ItemStack((level == 1 ? ModItems.ABYSSAL_COMPONENT : ModItems.DATA_CORE).get())));
                }
            }
            if (item instanceof RechargeItem r && !isLegacy(item) && r.gadget() instanceof GadgetItem) {
                ItemStack empty = new ItemStack(r.gadget());
                empty.setDamageValue(empty.getMaxDamage() - 1);
                add(out, recharge, "recharge_" + name, List.of(empty, new ItemStack(item)));
            }
            if (item instanceof MagazineItem mag) {
                magazine(out, load, mag, name, mag.ammo());
                magazine(out, load, mag, name, KineticRounds.kineticOf(mag.ammo()));
                magazine(out, load, mag, name, mag.guidedPack());
            }
        }
        return out;
    }

    /** Objetos antiguos que aún funcionan pero ya no se pueden conseguir (los sustituyó el combustible). */
    public static boolean isLegacy(Item item) {
        return item == ModItems.JETPACK_FUEL.get() || item == ModItems.PROPULSOR_CELL.get();
    }

    /** Cargador vacío + los paquetes que caben (hasta 8, los huecos de la mesa). */
    private static void magazine(List<Display> out, CustomRecipe recipe, MagazineItem mag, String name, @javax.annotation.Nullable Item pack) {
        if (pack == null) {
            return;
        }
        int packs = Math.min(8, mag.capacity() / AmmoPackItem.size(pack));
        List<ItemStack> in = new ArrayList<>();
        in.add(new ItemStack(mag));
        for (int i = 0; i < packs; i++) {
            in.add(new ItemStack(pack));
        }
        add(out, recipe, name + "_with_" + ForgeRegistries.ITEMS.getKey(pack).getPath(), in);
    }

    private static void add(List<Display> out, CustomRecipe recipe, String id, List<ItemStack> inputs) {
        ItemStack result = recipe.assemble(grid(inputs), RegistryAccess.EMPTY);
        out.add(new Display(id, inputs, result));
    }

    /** Mesa de 3×3 con esos objetos. */
    public static CraftingContainer grid(List<ItemStack> inputs) {
        CraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player player, int index) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return false;
            }
        }, 3, 3);
        for (int i = 0; i < inputs.size(); i++) {
            grid.setItem(i, inputs.get(i).copy());
        }
        return grid;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, path);
    }
}
