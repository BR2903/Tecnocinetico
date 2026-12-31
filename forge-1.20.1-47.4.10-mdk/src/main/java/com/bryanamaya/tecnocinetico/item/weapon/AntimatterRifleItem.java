package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.bryanamaya.tecnocinetico.network.WeaponEffectPacket;
import com.bryanamaya.tecnocinetico.rules.FriendlyFire;
import com.bryanamaya.tecnocinetico.rules.WaterBallistics;
import com.bryanamaya.tecnocinetico.sound.ModSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Rifle de Antimateria (tier 4): francotirador de un solo tiro con Ampollas de Antimateria. Su daño no lo reduce ninguna
 * armadura ni encantamiento de protección ({@link WeaponDamage#ANTIMATTER}), pero se aniquila en lo primero que toca: no
 * atraviesa a nadie ni rompe bloques. Sin receta hasta que exista su dimensión.
 */
public class AntimatterRifleItem extends LongGunItem {

    public AntimatterRifleItem(Stats stats, Properties properties) {
        super(WeaponModule.Family.HEAVY, Action.BOLT, stats, properties);               // sin módulos propios por ahora
    }

    @Override
    protected boolean integratedScope() {
        return true;
    }

    @Override
    protected void shoot(Level level, ServerPlayer player, ItemStack gun, boolean aiming, float charge) {
        Vec3 eye = player.getEyePosition(), dir = spread(player.getLookAngle(), spread(gun, aiming), player.getRandom());
        Vec3 end = eye.add(dir.scale(range(gun)));
        var block = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        boolean touched = block.getType() != HitResult.Type.MISS;
        if (touched) {
            end = block.getLocation();
        }
        WaterBallistics.Loss loss = waterLoss(gun);
        Vec3 wet = WaterBallistics.stop(level, eye, end, loss);
        touched &= wet == end;
        end = wet;
        var hit = ProjectileUtil.getEntityHitResult(level, player, eye, end, new AABB(eye, end).inflate(1.0D),
                e -> !e.isSpectator() && e.isPickable() && !player.isPassengerOfSameVehicle(e) && !e.hasPassenger(player) && !FriendlyFire.blocks(player, e), 0.0F);
        if (hit != null) {
            Entity t = hit.getEntity();
            end = t.getBoundingBox().clip(eye, end).orElse(t.getBoundingBox().getCenter());
            touched = true;
            t.invulnerableTime = 0;
            if (t.hurt(WeaponDamage.antimatter(level, player), damage(gun) * WaterBallistics.factor(level, eye, end, loss))) {
                player.playNotifySound(ModSounds.PISTOL_HIT.get(), SoundSource.PLAYERS, 0.7F, 0.5F);
            }
        }
        if (touched) {
            level.playSound(null, end.x, end.y, end.z, ModSounds.ANNIHILATION.get(), SoundSource.PLAYERS, 2.0F, 0.95F + level.random.nextFloat() * 0.1F);
        }
        WeaponEffects.send(player, gun, aiming, WeaponEffectPacket.ANTIMATTER, end, touched);         // aquí flash = se aniquila en "end"
        player.setDeltaMovement(player.getDeltaMovement().add(dir.x * -0.45, 0.06, dir.z * -0.45));
        player.hurtMarked = true;
    }
}
