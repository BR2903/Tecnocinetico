package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.item.custom.KineticPistolItem;
import com.bryanamaya.tecnocinetico.item.weapon.LongGunItem;
import com.bryanamaya.tecnocinetico.skill.ClientSkillData;
import com.bryanamaya.tecnocinetico.skill.Skill;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Estadísticas de un arma con sus módulos (para el panel del Banco de Armas). Solo lee el objeto: es de cliente. */
public final class WeaponStats {

    /** Una fila: clave de texto, valor numérico (para comparar), texto ya formateado y si más es mejor. */
    public record Row(String key, double value, String text, boolean higherIsBetter) {}

    private WeaponStats() {}

    static String num(double v) {
        String s = String.format("%.1f", v);
        return s.endsWith("0") && s.length() > 2 && !Character.isDigit(s.charAt(s.length() - 2)) ? s.substring(0, s.length() - 2) : s;
    }

    public static List<Row> of(ItemStack s) {
        List<Row> rows = new ArrayList<>();
        if (s.getItem() instanceof KineticPistolItem) {
            float dmg = KineticPistolItem.getShotDamage(s);
            float cd = KineticPistolItem.shotCooldownTicks();
            int level = Skill.WEAPON_HANDLING.levelForXp(ClientSkillData.getXp(Skill.WEAPON_HANDLING));
            int mag = KineticPistolItem.getMagSize(s);
            rows.add(new Row("damage", dmg, num(dmg), true));
            rows.add(new Row("rate", 20.0 / cd, num(20.0 / cd), true));
            rows.add(new Row("dps", dmg * 20.0 / cd, num(dmg * 20.0 / cd), true));
            rows.add(new Row("range", KineticPistolItem.getRange(s), num(KineticPistolItem.getRange(s)), true));
            rows.add(new Row("mag", mag, mag > 0 ? String.valueOf(mag) : "—", true));
            double reload = KineticPistolItem.getReloadTicks(s, level) / 20.0;
            rows.add(new Row("reload", reload, num(reload) + " s", false));
        } else if (s.getItem() instanceof LongGunItem g) {
            var st = g.stats();
            float dmg = g.damage(s);
            int pellets = st.pellets();
            int cd = g.cooldown(s);
            double total = dmg * pellets;
            if (dmg <= 0) {
                rows.add(new Row("damage", 0, "%explosion", true));
            } else {
                rows.add(new Row("damage", total, pellets > 1 ? pellets + " × " + num(dmg) : num(dmg), true));
            }
            rows.add(new Row("rate", 20.0 / cd, num(20.0 / cd), true));
            if (dmg > 0) {
                rows.add(new Row("dps", total * 20.0 / cd, num(total * 20.0 / cd), true));
                rows.add(new Row("range", g.range(s), num(g.range(s)), true));
            }
            rows.add(new Row("mag", g.capacity(s), String.valueOf(g.capacity(s)), true));
            double reload = g.loadTicks(s) / 20.0;
            rows.add(new Row(g.action().boxReload() ? "reload" : "reload_each", reload, num(reload) + " s", false));
            if (dmg > 0) {
                float spread = g.spread(s, false);
                rows.add(new Row("spread", spread, num(spread) + "°", false));
            }
        } else if (s.getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.CompoundBowItem) {
            // flecha normal (2 de base) a tensado completo: velocidad 3 -> daño = ceil(3 * base)
            double full = Math.ceil(3.0 * (2.0 + com.bryanamaya.tecnocinetico.item.weapon.CompoundBowItem.damageBonus(s, true)));
            double draw = com.bryanamaya.tecnocinetico.item.weapon.CompoundBowItem.fullDraw(s) / 20.0;
            float inacc = com.bryanamaya.tecnocinetico.item.weapon.CompoundBowItem.inaccuracy(s);
            rows.add(new Row("damage_full", full, num(full), true));
            rows.add(new Row("draw", draw, num(draw) + " s", false));
            rows.add(new Row("dps", full / (draw + 0.25), num(full / (draw + 0.25)), true));
            rows.add(new Row("accuracy", -inacc, inacc < 0.5F ? "★★★" : "★", true));
        }
        return rows;
    }

    /** ¿La munición de esta arma sigue la regla normal/cinética? (la línea de ayuda del panel) */
    public static boolean usesBullets(ItemStack s) {
        return s.getItem() instanceof KineticPistolItem || s.getItem() instanceof LongGunItem g && g.kineticCapable();
    }
}
