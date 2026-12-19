package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.bryanamaya.tecnocinetico.item.custom.KineticRounds;
import com.bryanamaya.tecnocinetico.item.custom.MagazineItem;
import com.bryanamaya.tecnocinetico.item.custom.MagazineLoadingRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Munición normal / cinética / perseguidora (2026-12-19). */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class AmmoVariantGameTests {

    private static final AbstractContainerMenu DUMMY = new AbstractContainerMenu(null, -1) {
        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
    };

    @GameTest(template = "empty")
    public static void everyPhysicalAmmoHasKinetic(GameTestHelper h) {
        h.assertTrue(KineticRounds.kineticOf(ModItems.GRENADE.get()) == ModItems.KINETIC_GRENADE.get(), "Granada sin cinética");
        h.assertTrue(KineticRounds.kineticOf(ModItems.GUIDED_ROCKET.get()) == ModItems.KINETIC_ROCKET.get(), "Cohete sin cinético");
        h.assertTrue(KineticRounds.kineticOf(ModItems.FUEL_CANISTER.get()) == ModItems.KINETIC_FUEL_CANISTER.get(), "Combustible sin cinético");
        h.assertTrue(KineticRounds.seekerOf(ModItems.STANDARD_ROUND.get()) == ModItems.GUIDED_ROUND.get(), "Pistola sin perseguidora");
        h.assertTrue(KineticRounds.seekerOf(ModItems.RIFLE_ROUND.get()) == ModItems.SEEKER_RIFLE_ROUND.get(), "Rifle sin perseguidora");
        h.assertTrue(KineticRounds.seekerOf(ModItems.GUIDED_ROCKET.get()) == ModItems.SEEKER_ROCKET.get(), "Cohete sin perseguidor");
        h.assertTrue(((com.bryanamaya.tecnocinetico.item.weapon.LongGunItem) ModItems.GRENADE_LAUNCHER.get()).kineticCapable(),
                "El lanzagranadas no distingue granada normal y cinética");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void stripperClipTakesSeekerRifleRounds(GameTestHelper h) {
        var recipe = new MagazineLoadingRecipe(ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "test"), CraftingBookCategory.EQUIPMENT);
        var grid = new TransientCraftingContainer(DUMMY, 3, 3);
        grid.setItem(0, new ItemStack(ModItems.STRIPPER_CLIP.get()));
        grid.setItem(1, new ItemStack(ModItems.SEEKER_RIFLE_ROUND.get()));
        h.assertTrue(recipe.matches(grid, h.getLevel()), "El peine no admite balas de rifle perseguidoras");
        ItemStack out = recipe.assemble(grid, h.getLevel().registryAccess());
        h.assertTrue(MagazineItem.getRounds(out) == 5 && MagazineItem.getGuided(out) == 5, "Esperaba 5 perseguidoras en el peine");
        grid.setItem(0, new ItemStack(ModItems.RIFLE_MAGAZINE.get()));
        h.assertTrue(!recipe.matches(grid, h.getLevel()), "El cargador de fusil no debería admitir perseguidoras (solo el francotirador)");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void seekerPicksHostileInSights(GameTestHelper h) {
        BlockPos base = h.absolutePos(new BlockPos(1, 1, 1));
        int y = h.getLevel().getHeight(Heightmap.Types.MOTION_BLOCKING, base.getX(), base.getZ());
        Vec3 eye = new Vec3(base.getX() + 0.5, y + 1.6, base.getZ() + 0.5);
        var zombie = EntityType.ZOMBIE.create(h.getLevel());
        var pig = EntityType.PIG.create(h.getLevel());
        zombie.moveTo(eye.x + 0.5, y, eye.z + 5);
        pig.moveTo(eye.x - 0.3, y, eye.z + 3);
        zombie.setNoAi(true);
        pig.setNoAi(true);
        h.getLevel().addFreshEntity(zombie);
        h.getLevel().addFreshEntity(pig);
        Player p = net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(h.getLevel());
        p.moveTo(eye.x, y, eye.z);
        var t = KineticRounds.seekTarget(h.getLevel(), p, eye, new Vec3(0, -0.2, 1).normalize(), 30, 20);
        var none = KineticRounds.seekTarget(h.getLevel(), p, eye, new Vec3(0, 0, -1), 30, 20);
        zombie.discard();
        pig.discard();
        h.assertTrue(t == zombie, "La perseguidora no eligió al zombi (eligió " + t + ")");
        h.assertTrue(none == null, "Encontró objetivo mirando al otro lado");
        h.succeed();
    }
}
