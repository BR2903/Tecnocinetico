package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.entity.custom.SingularityEntity;
import com.bryanamaya.tecnocinetico.item.custom.WeaponModule;
import com.bryanamaya.tecnocinetico.particle.ModParticles;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Rifle de Singularidad (tier 4): lanza una {@link SingularityEntity esfera} que se abre al chocar o con otro clic mientras vuela.
 * Un tiro por carga. Sin receta hasta que exista su dimensión (llevará la Pieza de Singularidad del Supresor).
 */
public class SingularityRifleItem extends LongGunItem {

    public SingularityRifleItem(Stats stats, Properties properties) {
        super(WeaponModule.Family.HEAVY, Action.SEMI, stats, properties);               // sin módulos propios por ahora
    }

    @Override
    protected boolean canReloadNow(ItemStack gun) {
        return getAmmo(gun) <= 0;
    }

    @Override
    protected int boxRefill(Player player, ItemStack gun) {
        return player.getAbilities().instabuild || getAmmo(gun) <= 0 && take(player) ? capacity(gun) - getAmmo(gun) : 0;
    }

    /** Con una esfera en vuelo, el clic la abre (ni dispara, ni gasta, ni interrumpe la recarga). */
    @Override
    public void tryFire(ServerPlayer player, boolean aiming, float charge) {
        if (player.getMainHandItem().getItem() == this) {
            for (SingularityEntity s : player.serverLevel().getEntities(ModEntities.SINGULARITY.get(),
                    e -> e.state() == SingularityEntity.FLYING && e.getOwner() == player)) {
                if (s.open()) {
                    return;
                }
            }
        }
        super.tryFire(player, aiming, charge);
    }

    @Override
    protected void shoot(Level level, ServerPlayer player, ItemStack gun, boolean aiming, float charge) {
        ServerLevel server = (ServerLevel) level;
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle(), end = eye.add(look.scale(range(gun)));
        end = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        var hit = ProjectileUtil.getEntityHitResult(level, player, eye, end, new AABB(eye, end).inflate(1.0D),
                e -> e instanceof LivingEntity && !(e instanceof Player) && e.isPickable() && !player.isPassengerOfSameVehicle(e), 0.3F);
        if (hit != null) {
            end = hit.getEntity().getBoundingBox().getCenter();
        }
        // sale de la boca hacia donde se mira; pegado a una pared, desde los ojos
        Vec3 from = WeaponEffects.muzzle(player, gun, aiming);
        if (end.distanceTo(eye) < 4 || level.clip(new ClipContext(eye, from, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) {
            from = eye;
        }
        Vec3 dir = end.subtract(from);
        server.addFreshEntity(new SingularityEntity(server, player, from, dir.lengthSqr() < 1.0E-3 ? look : dir, damage(gun)));
        server.sendParticles(ModParticles.GRAVITY_RING.get(), from.x, from.y, from.z, 0, look.x, look.y, look.z, 0.25);
    }
}
