package com.bryanamaya.tecnocinetico.entity.custom;

import com.bryanamaya.tecnocinetico.entity.ModEntities;
import com.bryanamaya.tecnocinetico.item.ModItems;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Flecha de Chatarra en vuelo: como la normal, con más daño base, y al recogerla vuelve a ser de chatarra. */
public class ScrapArrowEntity extends AbstractArrow {

    public static final double BASE_DAMAGE = 2.5D;

    public ScrapArrowEntity(EntityType<? extends ScrapArrowEntity> type, Level level) {
        super(type, level);
        setBaseDamage(BASE_DAMAGE);
    }

    public ScrapArrowEntity(Level level, LivingEntity shooter) {
        super(ModEntities.SCRAP_ARROW.get(), shooter, level);
        setBaseDamage(BASE_DAMAGE);
    }

    @Override
    protected ItemStack getPickupItem() {
        return new ItemStack(ModItems.SCRAP_ARROW.get());
    }
}
