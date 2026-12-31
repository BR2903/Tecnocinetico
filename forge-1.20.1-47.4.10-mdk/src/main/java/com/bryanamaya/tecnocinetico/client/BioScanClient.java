package com.bryanamaya.tecnocinetico.client;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.entity.custom.PracticeDummyEntity;
import com.bryanamaya.tecnocinetico.gear.BioScan;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Lo que se ve con el Bioescáner: sobre cada criatura cercana, barra de vida, actitud e iconos de sus efectos; y a la
 * izquierda de la pantalla, la ficha completa de la que apuntas. Los datos llegan del servidor (ver {@link BioScan}).
 */
@Mod.EventBusSubscriber(modid = Tecnocinetico.MOD_ID, value = Dist.CLIENT)
public final class BioScanClient {

    private static final int EXPIRES = 25, ICONS = 6, PANEL_EFFECTS = 8, LIGHT = 0xF000F0;
    private static final Map<Integer, BioScan.Entry> ENTRIES = new HashMap<>();
    private static int age = EXPIRES;
    private static boolean active;
    private static int aimed = -1;

    private BioScanClient() {}

    public static void accept(List<BioScan.Entry> list) {
        ENTRIES.clear();
        list.forEach(e -> ENTRIES.put(e.id(), e));
        age = 0;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ENTRIES.clear();
        active = false;
        aimed = -1;
    }

    /** ¿Está ya en la ficha? (la Computadora de Tiro no repite entonces el nombre y la vida). */
    static boolean showing(int id) {
        return active && aimed == id;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        var mc = Minecraft.getInstance();
        Player p = mc.player;
        if (++age == EXPIRES) {
            ENTRIES.clear();
        }
        active = p != null && BioScan.active(p);
        aimed = -1;
        if (!active) {
            return;
        }
        Vec3 eye = p.getEyePosition(), look = p.getViewVector(1.0F);
        HitResult block = p.pick(BioScan.RANGE, 1.0F, false);
        double max = block.getType() == HitResult.Type.MISS ? BioScan.RANGE : block.getLocation().distanceTo(eye);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, eye, eye.add(look.scale(max)),
                p.getBoundingBox().expandTowards(look.scale(max)).inflate(1), e -> e instanceof LivingEntity l && visible(p, l), max * max);
        if (hit != null) {
            aimed = hit.getEntity().getId();
        }
    }

    /** De los jugadores solo hay ficha si el servidor la manda (compañeros encendidos). */
    private static boolean visible(Player viewer, LivingEntity e) {
        return BioScan.readable(viewer, e) && (!(e instanceof Player) || ENTRIES.containsKey(e.getId()));
    }

    // ------------------------------------------------------------------ sobre la cabeza

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        var mc = Minecraft.getInstance();
        LivingEntity e = event.getEntity();
        // el maniquí ya lleva su propio informe encima; y las criaturas dibujadas dentro de un menú no llevan barra
        if (!active || mc.player == null || e instanceof PracticeDummyEntity || mc.level == null || mc.level.getEntity(e.getId()) != e
                || !visible(mc.player, e)) {
            return;
        }
        BioScan.Entry info = ENTRIES.get(e.getId());
        PoseStack ps = event.getPoseStack();
        MultiBufferSource buffers = event.getMultiBufferSource();
        ps.pushPose();
        ps.translate(0, e.getBbHeight() + (e instanceof Player || e.hasCustomName() ? 0.9 : 0.55), 0);   // por encima del nombre
        ps.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        ps.scale(-0.025F, -0.025F, 0.025F);
        Matrix4f m = ps.last().pose();
        float f = Mth.clamp(e.getHealth() / Math.max(1, e.getMaxHealth()), 0, 1);
        int w = 20;
        VertexConsumer vc = buffers.getBuffer(RenderType.textBackgroundSeeThrough());
        quad(vc, m, -w - 1, -1, w + 1, 4, 0xC0101214);
        quad(vc, m, -w, 0, -w + Math.round(2 * w * f), 3, healthColor(f));
        if (info != null && !info.effects().isEmpty()) {
            int n = Math.min(ICONS, info.effects().size());
            float x = -n * 5F;
            for (int i = 0; i < n; i++, x += 10) {
                TextureAtlasSprite s = mc.getMobEffectTextures().get(info.effects().get(i).effect());
                icon(buffers.getBuffer(RenderType.textSeeThrough(s.atlasLocation())), m, x + 0.5F, -17, 9, s);
            }
        }
        Font font = mc.font;
        String hp = health(e), mood = info == null || info.mood() == BioScan.Mood.PARTNER ? "" : Component.translatable(shortKey(info.mood())).getString() + "  ";
        ps.scale(0.6F, 0.6F, 0.6F);
        float x = -font.width(mood + hp) / 2.0F;
        if (!mood.isEmpty()) {
            font.drawInBatch(mood, x, -11, 0xFF000000 | info.mood().color, false, ps.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, 0, LIGHT);
        }
        font.drawInBatch(hp, x + font.width(mood), -11, 0xFFFFFFFF, false, ps.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, 0, LIGHT);
        ps.popPose();
    }

    /** Encima de la cabeza no cabe a quién ataca: solo "Atacando". */
    private static String shortKey(BioScan.Mood mood) {
        return mood == BioScan.Mood.ATTACKS_OTHER ? "hud.tecnocinetico.bio.attacking" : mood.key();
    }

    private static int healthColor(float f) {
        return f > 0.5F ? 0xFF5BD46A : f > 0.25F ? 0xFFE8C547 : 0xFFE0563C;
    }

    private static String health(LivingEntity e) {
        float extra = e.getAbsorptionAmount();
        return Mth.ceil(e.getHealth()) + "/" + Math.round(e.getMaxHealth()) + (extra > 0 ? " +" + Mth.ceil(extra) : "");
    }

    private static void quad(VertexConsumer vc, Matrix4f m, float x0, float y0, float x1, float y1, int argb) {
        int a = argb >>> 24, r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
        vc.vertex(m, x0, y0, 0).color(r, g, b, a).uv2(LIGHT).endVertex();
        vc.vertex(m, x0, y1, 0).color(r, g, b, a).uv2(LIGHT).endVertex();
        vc.vertex(m, x1, y1, 0).color(r, g, b, a).uv2(LIGHT).endVertex();
        vc.vertex(m, x1, y0, 0).color(r, g, b, a).uv2(LIGHT).endVertex();
    }

    private static void icon(VertexConsumer vc, Matrix4f m, float x, float y, float size, TextureAtlasSprite s) {
        vc.vertex(m, x, y, 0).color(255, 255, 255, 255).uv(s.getU0(), s.getV0()).uv2(LIGHT).endVertex();
        vc.vertex(m, x, y + size, 0).color(255, 255, 255, 255).uv(s.getU0(), s.getV1()).uv2(LIGHT).endVertex();
        vc.vertex(m, x + size, y + size, 0).color(255, 255, 255, 255).uv(s.getU1(), s.getV1()).uv2(LIGHT).endVertex();
        vc.vertex(m, x + size, y, 0).color(255, 255, 255, 255).uv(s.getU1(), s.getV0()).uv2(LIGHT).endVertex();
    }

    // ------------------------------------------------------------------ ficha

    private record Line(Component text, int color, @Nullable TextureAtlasSprite icon) {}

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (event.getOverlay() != VanillaGuiOverlay.CROSSHAIR.type() || !active || aimed < 0 || mc.player == null || mc.level == null
                || mc.options.hideGui || mc.options.renderDebug || !(mc.level.getEntity(aimed) instanceof LivingEntity e) || !e.isAlive()) {
            return;
        }
        List<Line> lines = lines(mc, e, ENTRIES.get(aimed));
        Font font = mc.font;
        int w = font.width(e.getDisplayName());
        for (Line l : lines) {
            w = Math.max(w, font.width(l.text) + (l.icon == null ? 0 : 12));
        }
        w = Math.max(90, w);
        int h = 12 + 15 + lines.size() * 11, x = 8, y = Math.round(event.getWindow().getGuiScaledHeight() * 0.12F);   // alto: no tapa el escudo
        GuiGraphics g = event.getGuiGraphics();
        g.fill(x - 4, y - 4, x + w + 4, y + h, 0xB0101214);
        g.fill(x - 4, y - 4, x - 3, y + h, 0xFF7A7F86);
        g.drawString(font, e.getDisplayName(), x, y, 0xFFFFFFFF, true);
        float f = Mth.clamp(e.getHealth() / Math.max(1, e.getMaxHealth()), 0, 1);
        g.fill(x, y + 12, x + w, y + 23, 0xFF25282C);
        g.fill(x, y + 12, x + Math.round(w * f), y + 23, healthColor(f));
        String hp = health(e);
        g.drawString(font, hp, x + (w - font.width(hp)) / 2, y + 14, 0xFFFFFFFF, true);
        int ly = y + 27;
        for (Line l : lines) {
            if (l.icon != null) {
                g.blit(x, ly - 1, 0, 9, 9, l.icon);
            }
            g.drawString(font, l.text, x + (l.icon == null ? 0 : 12), ly, 0xFF000000 | l.color, true);
            ly += 11;
        }
    }

    private static List<Line> lines(Minecraft mc, LivingEntity e, @Nullable BioScan.Entry info) {
        List<Line> out = new ArrayList<>();
        if (info != null) {
            var target = info.target() < 0 ? null : mc.level.getEntity(info.target());
            out.add(new Line(info.mood() != BioScan.Mood.ATTACKS_OTHER ? Component.translatable(info.mood().key())
                    : target == null ? Component.translatable("hud.tecnocinetico.bio.attacking")
                    : Component.translatable(info.mood().key(), target.getDisplayName()), info.mood().color, null));
        }
        if (e.getArmorValue() > 0) {
            out.add(new Line(Component.translatable("hud.tecnocinetico.bio.armor", e.getArmorValue()), 0xC8CDD3, null));
        }
        if (info != null && info.damage() > 0) {
            out.add(new Line(Component.translatable("hud.tecnocinetico.bio.damage",
                    String.format(java.util.Locale.ROOT, info.damage() % 1 == 0 ? "%.0f" : "%.1f", info.damage())), 0xC8CDD3, null));
        }
        if (info != null && info.food() >= 0) {
            out.add(new Line(Component.translatable("hud.tecnocinetico.bio.food", info.food()), info.food() <= 6 ? 0xE8705C : 0xC8CDD3, null));
        }
        List<String> states = new ArrayList<>();
        state(states, e.isBaby(), "baby");
        state(states, e.isSleeping(), "sleeping");
        state(states, e.isOnFire(), "burning");
        state(states, e.isFullyFrozen(), "frozen");
        if (!states.isEmpty()) {
            out.add(new Line(Component.literal(String.join(", ", states)), 0xF0B27A, null));
        }
        if (info == null) {
            return out;
        }
        if (info.effects().isEmpty()) {
            out.add(new Line(Component.translatable("hud.tecnocinetico.bio.no_effects"), 0x8A9096, null));
        }
        for (int i = 0; i < Math.min(PANEL_EFFECTS, info.effects().size()); i++) {
            BioScan.Effect fx = info.effects().get(i);
            var text = Component.empty().append(fx.effect().getDisplayName());
            if (fx.level() > 1) {
                text.append(" ").append(fx.level() <= 10 ? Component.translatable("enchantment.level." + fx.level()) : Component.literal("" + fx.level()));
            }
            text.append(fx.ticks() < 0 ? "  ∞" : String.format("  %d:%02d", fx.ticks() / 1200, fx.ticks() / 20 % 60));
            MobEffectCategory c = fx.effect().getCategory();
            out.add(new Line(text, c == MobEffectCategory.BENEFICIAL ? 0x8FC7FF : c == MobEffectCategory.HARMFUL ? 0xFF8A7A : 0xE0E0E0,
                    mc.getMobEffectTextures().get(fx.effect())));
        }
        if (info.effects().size() > PANEL_EFFECTS) {
            out.add(new Line(Component.literal("+" + (info.effects().size() - PANEL_EFFECTS)), 0xE0E0E0, null));
        }
        return out;
    }

    private static void state(List<String> out, boolean on, String key) {
        if (on) {
            out.add(Component.translatable("hud.tecnocinetico.bio." + key).getString());
        }
    }
}
