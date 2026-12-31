package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.gear.BioScan;
import com.bryanamaya.tecnocinetico.gear.TacticalGear;
import com.bryanamaya.tecnocinetico.item.ModItems;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Bioescáner: actitud y efectos de cada criatura, y el estado del compañero solo si está encendido. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class BioScanGameTests {

    private static FakePlayer player(GameTestHelper h, BlockPos at, String name) {
        FakePlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), "[" + name + "]"));
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        h.getLevel().addNewPlayer(p);
        return p;
    }

    private static <T extends Mob> T mob(GameTestHelper h, List<Entity> all, EntityType<T> type, BlockPos at) {
        T m = type.create(h.getLevel());
        m.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        m.setNoAi(true);
        m.setNoGravity(true);
        h.getLevel().addFreshEntity(m);
        all.add(m);
        return m;
    }

    @GameTest(template = "empty", batch = "bio_scan")
    public static void bioScannerReadsMoodAndEffects(GameTestHelper h) {
        BlockPos c = h.absolutePos(BlockPos.ZERO).above(90);
        List<Entity> all = new ArrayList<>();
        FakePlayer me = player(h, c, "bio_yo"), friend = player(h, c.east(3), "bio_amigo");
        all.add(me);
        all.add(friend);
        try {
            Mob cow = mob(h, all, EntityType.COW, c.north(3)), zombie = mob(h, all, EntityType.ZOMBIE, c.south(3));
            Mob golem = mob(h, all, EntityType.IRON_GOLEM, c.west(4)), llama = mob(h, all, EntityType.LLAMA, c.north(6));
            Wolf wolf = mob(h, all, EntityType.WOLF, c.south(6));
            mood(h, me, cow, BioScan.Mood.PASSIVE);
            mood(h, me, zombie, BioScan.Mood.HOSTILE);
            mood(h, me, golem, BioScan.Mood.NEUTRAL);
            mood(h, me, llama, BioScan.Mood.NEUTRAL);
            mood(h, me, wolf, BioScan.Mood.NEUTRAL);
            wolf.tame(me);
            mood(h, me, wolf, BioScan.Mood.YOURS);
            mood(h, friend, wolf, BioScan.Mood.TAMED);
            zombie.setTarget(me);
            mood(h, me, zombie, BioScan.Mood.ATTACKS_YOU);
            mood(h, friend, zombie, BioScan.Mood.ATTACKS_OTHER);

            // efectos: llegan enteros después de pasar por la red, también el que no se acaba
            zombie.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 1));
            zombie.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, -1, 0));
            zombie.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100));
            BioScan.Entry e = BioScan.read(me, zombie);
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            e.encode(buf);
            BioScan.Entry back = BioScan.Entry.decode(buf);
            h.assertTrue(back.equals(e) && buf.readableBytes() == 0, "La red cambia la lectura: " + e + " -> " + back);
            h.assertTrue(e.target() == me.getId() && e.damage() > 0 && e.effects().stream().anyMatch(x -> x.effect() == MobEffects.DAMAGE_BOOST && x.ticks() == -1)
                    && e.effects().stream().anyMatch(x -> x.effect() == MobEffects.MOVEMENT_SLOWDOWN && x.level() == 1 && x.ticks() == 100), "Lectura: " + e);

            // compañero: solo si está encendido
            friend.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200));
            h.assertTrue(BioScan.scan(me, true).stream().anyMatch(x -> x.id() == friend.getId() && x.mood() == BioScan.Mood.PARTNER
                    && x.food() == 20 && x.effects().size() == 1), "No lee al compañero");
            List<BioScan.Entry> off = BioScan.scan(me, false);
            h.assertTrue(off.stream().noneMatch(x -> x.id() == friend.getId()) && off.size() >= 5, "Apagado sigue leyendo al compañero, o deja de leer criaturas");
            friend.setInvisible(true);
            h.assertTrue(BioScan.scan(me, true).stream().noneMatch(x -> x.id() == friend.getId()), "Delata a un compañero invisible");
        } finally {
            all.forEach(Entity::discard);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "bio_scan_toggle")
    public static void bioScannerPartnerToggle(GameTestHelper h) {
        FakePlayer p = player(h, h.absolutePos(BlockPos.ZERO).above(90), "bio_tecla");
        try {
            TacticalGear g = ExoGameTests.framed(TacticalGear.of(p).orElseThrow());
            g.items().setStackInSlot(TacticalGear.WRIST, ItemStack.EMPTY);
            g.items().setStackInSlot(TacticalGear.WRIST_RIGHT, ItemStack.EMPTY);
            h.assertTrue(BioScan.togglePartners(p) == null && !BioScan.active(p), "Funciona sin llevar el gadget");
            g.items().setStackInSlot(TacticalGear.WRIST, new ItemStack(ModItems.BIO_SCANNER.get()));
            h.assertTrue(BioScan.active(p) && g.scanPartners(), "No empieza encendido");
            h.assertTrue(Boolean.FALSE.equals(BioScan.togglePartners(p)), "No se apaga");
            TacticalGear copy = new TacticalGear();
            copy.load(g.save());
            h.assertTrue(!copy.scanPartners() && Boolean.TRUE.equals(BioScan.togglePartners(p)), "No se guarda o no vuelve a encender");
        } finally {
            p.discard();
        }
        h.succeed();
    }

    private static void mood(GameTestHelper h, net.minecraft.world.entity.player.Player viewer, Mob m, BioScan.Mood want) {
        BioScan.Mood got = BioScan.read(viewer, m).mood();
        h.assertTrue(got == want, m.getType().toShortString() + " sale como " + got + " y es " + want);
    }
}
