package com.bryanamaya.tecnocinetico.item.weapon;

import com.bryanamaya.tecnocinetico.entity.custom.ScrapArrowEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Flecha de Chatarra: punta de metal recortado, más daño que la de pedernal ({@link ScrapArrowEntity#BASE_DAMAGE}). */
public class ScrapArrowItem extends ArrowItem {

    public ScrapArrowItem(Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack stack, LivingEntity shooter) {
        return new ScrapArrowEntity(level, shooter);
    }
}
