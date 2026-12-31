package com.bryanamaya.tecnocinetico.gametest;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.boss.ContainmentAnchorEntity;
import com.bryanamaya.tecnocinetico.entity.boss.SuppressorEntity;
import com.bryanamaya.tecnocinetico.entity.boss.SuppressorPose;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.UUID;

/** El Supresor sobre una losa de piedra en el aire: escudo y anclas, a quién pega cada ataque, furia y muerte. */
@GameTestHolder(Tecnocinetico.MOD_ID)
@PrefixGameTestTemplate(false)
public class SuppressorGameTests {

    private static final int R = 24;

    /** Losa de piedra (el suelo queda en c.y) con el hueco de encima vacío. */
    private static BlockPos slab(GameTestHelper h, boolean on) {
        BlockPos c = h.absolutePos(BlockPos.ZERO).atY(h.getLevel().getMaxBuildHeight() - 40);
        for (BlockPos b : BlockPos.betweenClosed(c.offset(-R, -1, -R), c.offset(R, on ? -1 : 9, R))) {
            h.getLevel().setBlock(b, (on ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
        }
        return c;
    }

    private static void clear(GameTestHelper h, BlockPos c) {
        h.getLevel().getEntitiesOfClass(Entity.class, new AABB(c).inflate(R + 2, 14, R + 2), e -> !(e instanceof Player) || e instanceof FakePlayer).forEach(Entity::discard);
        slab(h, false);
    }

    private static SuppressorEntity boss(GameTestHelper h, BlockPos c, double dz) {
        SuppressorEntity b = ModEntities.SUPPRESSOR.get().create(h.getLevel());
        b.moveTo(c.getX() + 0.5, c.getY(), c.getZ() + 0.5 + dz, 0, 0);                       // mira a +Z
        h.getLevel().addFreshEntity(b);
        return b;
    }

    private static LivingEntity dummy(ServerLevel level, BlockPos c, double dx, double dy, double dz) {
        var z = EntityType.HUSK.create(level);
        z.setNoAi(true);
        z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        z.setHealth(500);
        z.moveTo(c.getX() + 0.5 + dx, c.getY() + dy, c.getZ() + 0.5 + dz, 180, 0);
        level.addFreshEntity(z);
        return z;
    }

    /** Avanza solo al jefe y sus anclas: cada ataque se mide entero y siempre igual. */
    private static void run(SuppressorEntity b, int ticks) {
        for (int i = 0; i < ticks; i++) {
            b.tickCount++;
            b.tick();
            for (int a = 0; a < 4; a++) {
                if (b.anchor(a) != null && !b.anchor(a).isRemoved()) {
                    b.anchor(a).tickCount++;
                    b.anchor(a).tick();
                }
            }
        }
    }

    private static int lights(SuppressorEntity b) {
        int n = 0;
        for (int i = 0; i < 4; i++) {
            n += b.lightOn(i) ? 1 : 0;
        }
        return n;
    }

    private static void link(SuppressorEntity b, Player p) {
        ContainmentAnchorEntity a = b.anchor(b.activeAnchor());
        for (int i = 0; i < ContainmentAnchorEntity.TURNS; i++) {
            a.tickCount += ContainmentAnchorEntity.TURN_TICKS;
            a.interact(p, InteractionHand.MAIN_HAND);
        }
    }

    @GameTest(template = "empty", batch = "supresor_1")
    public static void suppressorShieldFallsWithThreeAnchors(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = slab(h, true);
        SuppressorEntity b = boss(h, c, 0);
        FakePlayer p = new FakePlayer(level, new GameProfile(UUID.nameUUIDFromBytes("supresor".getBytes()), "[supresor]")) {
            @Override
            public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) {
                return false;
            }
        };
        p.setGameMode(GameType.SURVIVAL);
        p.moveTo(c.getX() + 20.5, c.getY(), c.getZ() + 20.5, 0, 0);                            // sin añadirlo al mundo: el jefe no lo persigue
        run(b, 3);
        long placed = Arrays.stream(new int[]{0, 1, 2, 3}).filter(i -> b.anchor(i) != null && b.anchor(i).getY() == c.getY()
                && Math.abs(Math.sqrt(b.anchor(i).distanceToSqr(b)) - 11) < 1.5).count();
        boolean start = b.shielded() && lights(b) == 4 && !b.exposed();
        var src = p.damageSources().playerAttack(p);
        float full = b.getHealth();
        b.hurt(src, 100);
        float shielded = full - b.getHealth();
        // un ancla que no late: no cuenta
        ContainmentAnchorEntity wrong = b.anchor((b.activeAnchor() + 1) % 4);
        wrong.tickCount += 20;
        wrong.interact(p, InteractionHand.MAIN_HAND);
        boolean ignored = lights(b) == 4 && wrong.turns() == 0;
        link(b, p);
        boolean one = lights(b) == 3 && b.shielded();
        // guardar y cargar a media secuencia
        CompoundTag tag = new CompoundTag();
        b.saveWithoutId(tag);
        SuppressorEntity copy = ModEntities.SUPPRESSOR.get().create(level);
        copy.load(tag);
        boolean saved = copy.shielded() && lights(copy) == 3 && copy.activeAnchor() == b.activeAnchor();
        // se acaba el tiempo
        b.testSequenceLeft(1);
        run(b, 1);
        boolean expired = lights(b) == 4 && b.shielded();
        for (int i = 0; i < SuppressorEntity.NEEDED; i++) {
            link(b, p);
        }
        boolean open = b.exposed() && !b.shielded();
        b.invulnerableTime = 0;
        float before = b.getHealth();
        b.hurt(src, 100);
        float exposed = before - b.getHealth();
        run(b, SuppressorEntity.EXPOSED_TICKS + SuppressorPose.HIT[SuppressorPose.RESEAL] + 2);
        boolean back = b.shielded() && !b.exposed() && lights(b) == 4;
        ContainmentAnchorEntity last = b.anchor(0);
        b.invulnerableTime = 0;
        b.kill();
        boolean gone = last.isRemoved() && b.isDeadOrDying();
        run(b, SuppressorEntity.DEATH_TICKS + 1);
        gone &= b.isRemoved();
        clear(h, c);
        h.assertTrue(placed == 4 && start, "Anclas bien puestas: " + placed + ", empieza con escudo: " + start);
        h.assertTrue(shielded > 0 && exposed > shielded * 8, "El escudo no protege bastante: " + shielded + " con él, " + exposed + " expuesto");
        h.assertTrue(ignored && one, "Secuencia: ancla equivocada " + ignored + ", primera " + one);
        h.assertTrue(saved, "No guarda la secuencia a medias");
        h.assertTrue(expired, "No se reinicia al acabarse el tiempo");
        h.assertTrue(open && back, "Expuesto: " + open + ", vuelve el escudo: " + back);
        h.assertTrue(gone, "Al morir no se van las anclas o el cuerpo");
        h.succeed();
    }

    /** Lanza un ataque hacia `front` y devuelve el daño a cada uno. */
    private static float[] attack(ServerLevel level, SuppressorEntity b, int attack, LivingEntity front, LivingEntity... all) {
        for (LivingEntity e : all) {
            e.setHealth(500);
            e.invulnerableTime = 0;
        }
        b.begin(level, attack, front);
        run(b, SuppressorPose.DURATION[attack] + 1);
        float[] out = new float[all.length];
        for (int i = 0; i < all.length; i++) {
            out[i] = 500 - all[i].getHealth();
        }
        return out;
    }

    @GameTest(template = "empty", batch = "supresor_2")
    public static void suppressorAttacksHitWhoTheyShould(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos c = slab(h, true);
        SuppressorEntity b = boss(h, c, 0);
        run(b, 2);
        LivingEntity near = dummy(level, c, 0, 0, 3.8), behind = dummy(level, c, 0, 0, -3.8);
        float[] drill = attack(level, b, SuppressorPose.DRILL, near, near, behind);
        float[] claw = attack(level, b, SuppressorPose.CLAW, near, near, behind);
        near.discard();
        behind.discard();
        level.setBlock(c.offset(0, 0, -10), Blocks.STONE.defaultBlockState(), 2);
        LivingEntity ground = dummy(level, c, 0, 0, 10), high = dummy(level, c, 0, 1, -10);
        float[] echo = attack(level, b, SuppressorPose.ECHO, ground, ground, high);
        run(b, 25);                                                                  // que la onda llegue al final
        echo[0] = 500 - ground.getHealth();
        echo[1] = 500 - high.getHealth();
        ground.discard();
        high.discard();
        // rugido: con un muro por medio
        for (BlockPos w : BlockPos.betweenClosed(c.offset(-3, 0, 7), c.offset(3, 7, 7))) {
            level.setBlock(w.immutable(), Blocks.STONE.defaultBlockState(), 2);
        }
        LivingEntity hidden = dummy(level, c, 0, 0, 14), aside = dummy(level, c, 7, 0, 10);
        float[] roar = attack(level, b, SuppressorPose.ROAR, hidden, hidden, aside);
        for (BlockPos w : BlockPos.betweenClosed(c.offset(-3, 0, 7), c.offset(3, 7, 7))) {
            level.setBlock(w.immutable(), Blocks.AIR.defaultBlockState(), 2);
        }
        hidden.discard();
        aside.discard();
        LivingEntity runner = dummy(level, c, 0, 0, 9), safe = dummy(level, c, 7, 0, 9);
        double z = b.getZ();
        float[] charge = attack(level, b, SuppressorPose.CHARGE, runner, runner, safe);
        double moved = b.getZ() - z;
        // furia: encadena la embestida con el pulso
        b.setHealth(b.getMaxHealth() * 0.4F);
        b.moveTo(c.getX() + 0.5, c.getY(), c.getZ() - 14.5, 0, 0);
        run(b, 2);
        b.begin(level, SuppressorPose.CHARGE, runner);
        run(b, (int) (SuppressorPose.DURATION[SuppressorPose.CHARGE] / 1.25F) + 2);
        boolean chained = b.enraged() && b.attack() == SuppressorPose.ECHO;
        clear(h, c);
        h.assertTrue(drill[0] > 20 && drill[1] == 0, "Taladro: " + drill[0] + " delante, " + drill[1] + " detrás");
        h.assertTrue(claw[0] > 15 && claw[1] == 0, "Zarpazo: " + claw[0] + " delante, " + claw[1] + " detrás");
        h.assertTrue(echo[0] > 15 && echo[1] == 0, "Pulso: " + echo[0] + " en el suelo, " + echo[1] + " subido a un bloque");
        h.assertTrue(roar[0] > 10 && roar[1] == 0, "Rugido: " + roar[0] + " tras el muro, " + roar[1] + " al lado");
        h.assertTrue(charge[0] > 20 && charge[1] == 0 && moved > 10, "Embestida: " + charge[0] + " delante, " + charge[1] + " al lado, avanza " + moved);
        h.assertTrue(chained, "En furia no encadena el pulso: " + b.enraged() + " " + b.attack());
        h.succeed();
    }
}
