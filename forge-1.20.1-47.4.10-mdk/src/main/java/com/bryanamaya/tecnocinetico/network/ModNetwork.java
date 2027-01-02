package com.bryanamaya.tecnocinetico.network;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.item.custom.KineticPistolItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;
import java.util.function.Supplier;

/** Canal de red del mod: el cliente avisa al servidor de acciones con teclas (p. ej. recargar). */
public final class ModNetwork {

    private static final String VERSION = "3";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, "main"),
            () -> VERSION, VERSION::equals, VERSION::equals);

    private ModNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(15, WeaponEffectPacket.class, WeaponEffectPacket::encode, WeaponEffectPacket::decode,
                WeaponEffectPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(0, ReloadPistolPacket.class,
                ReloadPistolPacket::encode, ReloadPistolPacket::decode, ReloadPistolPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(2, FirePistolPacket.class,
                FirePistolPacket::encode, FirePistolPacket::decode, FirePistolPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(3, FillMagazinePacket.class,
                FillMagazinePacket::encode, FillMagazinePacket::decode, FillMagazinePacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(4, OpenGearPacket.class, (m, b) -> {}, b -> new OpenGearPacket(), OpenGearPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(5, ToggleVisorPacket.class, (m, b) -> {}, b -> new ToggleVisorPacket(), ToggleVisorPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(6, JetpackPacket.class, (m, b) -> b.writeBoolean(m.on()), b -> new JetpackPacket(b.readBoolean()),
                JetpackPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(28, ExoAbilityPacket.class, (m, b) -> b.writeVarInt(m.which()), b -> new ExoAbilityPacket(b.readVarInt()),
                ExoAbilityPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(29, ScanResultPacket.class, ScanResultPacket::encode, ScanResultPacket::decode,
                ScanResultPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(30, StealthStatePacket.class, (m, b) -> b.writeBoolean(m.on()), b -> new StealthStatePacket(b.readBoolean()),
                StealthStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(31, ArmorAbilityPacket.class, (m, b) -> {}, b -> new ArmorAbilityPacket(), ArmorAbilityPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(32, ArmorAbilityStatePacket.class, (m, b) -> { b.writeVarInt(m.active()); b.writeVarInt(m.ready()); },
                b -> new ArmorAbilityStatePacket(b.readVarInt(), b.readVarInt()), ArmorAbilityStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(7, SyncGearPacket.class, (m, b) -> b.writeNbt(m.tag()), b -> new SyncGearPacket(b.readNbt()),
                SyncGearPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(8, WornGadgetsPacket.class, WornGadgetsPacket::encode, WornGadgetsPacket::decode,
                WornGadgetsPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(9, ExoLeapPacket.class, (m, b) -> {}, b -> new ExoLeapPacket(), ExoLeapPacket::handle,
                java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(10, FireChargedPacket.class, (m, b) -> { b.writeBoolean(m.aiming()); b.writeFloat(m.charge()); },
                b -> new FireChargedPacket(b.readBoolean(), b.readFloat()), FireChargedPacket::handle,
                java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(11, ShipControlPacket.class, (m, b) -> { b.writeBoolean(m.guns()); b.writeBoolean(m.missile()); },
                b -> new ShipControlPacket(b.readBoolean(), b.readBoolean()), ShipControlPacket::handle,
                java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(12, ShipJumpPacket.class, (m, b) -> b.writeUtf(m.dimension()),
                b -> new ShipJumpPacket(b.readUtf(256)), ShipJumpPacket::handle,
                java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(14, RailChargePacket.class, (m, b) -> {}, b -> new RailChargePacket(), RailChargePacket::handle,
                java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(16, DrillActivityPacket.class, (m, b) -> b.writeVarInt(m.entityId()),
                b -> new DrillActivityPacket(b.readVarInt()), DrillActivityPacket::handle,
                java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(17, HazardPacket.class, (m, b) -> { b.writeByte(m.heat()); b.writeByte(m.ash()); },
                b -> new HazardPacket(b.readUnsignedByte(), b.readUnsignedByte()), HazardPacket::handle,
                java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(18, ToggleGadgetPacket.class, (m, b) -> b.writeVarInt(m.slot()), b -> new ToggleGadgetPacket(b.readVarInt()),
                ToggleGadgetPacket::handle, java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(21, ParticleShapePacket.class, ParticleShapePacket::encode, ParticleShapePacket::decode, ParticleShapePacket::handle,
                java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(27, HackPacket.class, (m, b) -> {}, b -> new HackPacket(), HackPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(23, ElytraThrustPacket.class, (m, b) -> b.writeBoolean(m.on()), b -> new ElytraThrustPacket(b.readBoolean()),
                ElytraThrustPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(24, com.bryanamaya.tecnocinetico.map.MapPackets.Sync.class, com.bryanamaya.tecnocinetico.map.MapPackets.Sync::encode,
                com.bryanamaya.tecnocinetico.map.MapPackets.Sync::decode, com.bryanamaya.tecnocinetico.map.MapPackets.Sync::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(25, com.bryanamaya.tecnocinetico.map.MapPackets.Action.class, com.bryanamaya.tecnocinetico.map.MapPackets.Action::encode,
                com.bryanamaya.tecnocinetico.map.MapPackets.Action::decode, com.bryanamaya.tecnocinetico.map.MapPackets.Action::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(26, com.bryanamaya.tecnocinetico.map.MapPackets.LocateResult.class,
                com.bryanamaya.tecnocinetico.map.MapPackets.LocateResult::encode, com.bryanamaya.tecnocinetico.map.MapPackets.LocateResult::decode,
                com.bryanamaya.tecnocinetico.map.MapPackets.LocateResult::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(22, MobVariantPacket.class, MobVariantPacket::encode, MobVariantPacket::decode, MobVariantPacket::handle,
                java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(20, EndQuakePacket.class, EndQuakePacket::encode, EndQuakePacket::decode, EndQuakePacket::handle,
                java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(19, LanceFirePacket.class, (m, b) -> b.writeBoolean(m.on()), b -> new LanceFirePacket(b.readBoolean()),
                LanceFirePacket::handle, java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(33, BioScanPacket.class, (m, b) -> b.writeCollection(m.entries(), (o, e) -> e.encode(o)),
                b -> new BioScanPacket(b.readList(com.bryanamaya.tecnocinetico.gear.BioScan.Entry::decode)), BioScanPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(34, BioPartnersPacket.class, (m, b) -> {}, b -> new BioPartnersPacket(), BioPartnersPacket::handle,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(35, ExoAbilityStatePacket.class, (m, b) -> { b.writeVarInt(m.active()); b.writeVarInt(m.ready()); b.writeVarInt(m.streak()); },
                b -> new ExoAbilityStatePacket(b.readVarInt(), b.readVarInt(), b.readVarInt()), ExoAbilityStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(13, DashPacket.class, (m, b) -> { b.writeFloat(m.dx()); b.writeFloat(m.dz()); },
                b -> new DashPacket(b.readFloat(), b.readFloat()), DashPacket::handle,
                java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER));
    }

    /**
     * Clic izquierdo con la pistola: "dispara" (o recarga si está vacía). El servidor lo comprueba todo.
     * aiming: si el jugador apunta con la mira (el disparo sale del centro y no de la cadera).
     */
    public record FirePistolPacket(boolean aiming) {

        public static void encode(FirePistolPacket msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.aiming);
        }

        public static FirePistolPacket decode(FriendlyByteBuf buf) {
            return new FirePistolPacket(buf.readBoolean());
        }

        public static void handle(FirePistolPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player != null) {
                    if (player.getMainHandItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.LongGunItem gun) {
                        // Las armas de carga (Rifle de Riel) solo disparan por FireChargedPacket, que mide la carga en
                        // el servidor. Por aquí solo se acepta la petición de recarga cuando está vacía.
                        if (gun.action() == com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.Action.CHARGE
                                && (player.getAbilities().instabuild
                                || com.bryanamaya.tecnocinetico.item.weapon.LongGunItem.getAmmo(player.getMainHandItem()) > 0)
                                && com.bryanamaya.tecnocinetico.item.weapon.WeaponTiers.canUse(player, gun)) {
                            return;
                        }
                        gun.tryFire(player, msg.aiming());
                    } else {
                        KineticPistolItem.tryFire(player, msg.aiming());
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** "Quiero recargar la pistola que tengo en la mano". No lleva datos: el servidor lo comprueba todo. */
    public record ReloadPistolPacket() {

        public static void encode(ReloadPistolPacket msg, FriendlyByteBuf buf) {}

        public static ReloadPistolPacket decode(FriendlyByteBuf buf) {
            return new ReloadPistolPacket();
        }

        public static void handle(ReloadPistolPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) {
                    return;
                }
                if (player.getMainHandItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem) {
                    com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem.service(player, player.getMainHandItem());   // plasma
                    return;
                }
                if (player.getMainHandItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.custom.ChainsawItem) {
                    com.bryanamaya.tecnocinetico.item.custom.ChainsawItem.startRefuel(player, player.getMainHandItem());   // gasolina
                    return;
                }
                if (player.getMainHandItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.custom.CombustionDrillItem) {
                    com.bryanamaya.tecnocinetico.item.custom.CombustionDrillItem.startRefuel(player, player.getMainHandItem());   // gasolina
                    return;
                }
                for (InteractionHand hand : InteractionHand.values()) {
                    ItemStack stack = player.getItemInHand(hand);
                    // Con dos pistolas, recarga la primera que lo necesite
                    if (hand == InteractionHand.MAIN_HAND && stack.getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.LongGunItem gun) {
                        gun.startReload(player, stack);
                        return;
                    }
                    if (stack.getItem() instanceof KineticPistolItem && KineticPistolItem.canReload(stack)) {
                        KineticPistolItem.startReload(player, stack);
                        return;
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Tecla R con un cargador en la mano: llenarlo con Bala Cinética (o Munición Guiada si guided). */
    public record FillMagazinePacket(boolean guided) {

        public static void encode(FillMagazinePacket msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.guided);
        }

        public static FillMagazinePacket decode(FriendlyByteBuf buf) {
            return new FillMagazinePacket(buf.readBoolean());
        }

        public static void handle(FillMagazinePacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer player = ctx.get().getSender();
                if (player == null) {
                    return;
                }
                for (InteractionHand hand : InteractionHand.values()) {
                    ItemStack stack = player.getItemInHand(hand);
                    if (stack.getItem() instanceof com.bryanamaya.tecnocinetico.item.custom.MagazineItem) {
                        com.bryanamaya.tecnocinetico.item.custom.MagazineItem.fillFromInventory(player, stack, msg.guided);
                        return;
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    // ------------------------------------------------------------------ Equipo Táctico

    /** Pestaña o tecla J: abrir el Equipo Táctico. */
    public record OpenGearPacket() {
        public static void handle(OpenGearPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p == null) {
                    return;
                }
                com.bryanamaya.tecnocinetico.gear.TacticalGear.of(p).ifPresent(g -> net.minecraftforge.network.NetworkHooks.openScreen(p,
                        new net.minecraft.world.SimpleMenuProvider((id, inv, pl) ->
                                new com.bryanamaya.tecnocinetico.menu.TacticalMenu(id, inv, g.items()),
                                net.minecraft.network.chat.Component.translatable("gui.tecnocinetico.gear.title"))));
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Tecla N: encender/apagar el Visor de Visión Nocturna. */
    /** Cliente -> servidor: saltó agachado con el exoesqueleto completo (el servidor gasta carga e impulsa). */
    public record ExoLeapPacket() {
        public static void handle(ExoLeapPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p != null) {
                    com.bryanamaya.tecnocinetico.item.armor.Tier2ArmorEvents.leap(p);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    private static final String RAIL_START = "tecnocinetico_rail_start";

    /** Cliente -> servidor: empieza a cargar el Rifle de Riel (el servidor apunta el tick). */
    public record RailChargePacket() {
        public static void handle(RailChargePacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p != null) {
                    p.getPersistentData().putLong(RAIL_START, p.level().getGameTime());
                    if (p.getMainHandItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.LongGunItem g) {
                        g.chargeStarted(p, p.getMainHandItem());
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /**
     * Cliente -> servidor: suelta el disparo cargado (Rifle de Riel). La carga que manda el cliente nunca puede pasar
     * de la que da el tiempo real desde que empezó a cargar (medido aquí; +3 ticks de margen por el lag).
     */
    public record FireChargedPacket(boolean aiming, float charge) {
        public static void handle(FireChargedPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p != null && p.getMainHandItem().getItem() instanceof com.bryanamaya.tecnocinetico.item.weapon.LongGunItem g) {
                    var data = p.getPersistentData();
                    if (!data.contains(RAIL_START)) {
                        return;                                                // no empezó a cargar
                    }
                    long held = p.level().getGameTime() - data.getLong(RAIL_START);
                    data.remove(RAIL_START);
                    int full = g.fullCharge(p.getMainHandItem());
                    float allowed = (held + Math.max(3, full / 8)) / (float) full;
                    float charge = Math.max(0.0F, Math.min(Math.min(1.0F, msg.charge()), allowed));
                    if (charge >= g.minCharge()) {
                        g.tryFire(p, msg.aiming(), charge);
                    } else {
                        g.chargeCancelled(p);
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Cliente -> servidor: quien va en el Caza pulsa/suelta los cañones (piloto) o el misil (artillero, o piloto si va solo). */
    public record ShipControlPacket(boolean guns, boolean missile) {
        public static void handle(ShipControlPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p != null && p.getVehicle() instanceof com.bryanamaya.tecnocinetico.entity.ship.CoreFighterEntity ship) {
                    ship.control(p, msg.guns(), msg.missile());
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Cliente -> servidor: el piloto elige destino en el menú del motor de salto. */
    public record ShipJumpPacket(String dimension) {
        public static void handle(ShipJumpPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                var key = com.bryanamaya.tecnocinetico.entity.ship.CoreFighterEntity.dimensionKey(msg.dimension());
                if (p != null && key != null && p.server.getLevel(key) != null
                        && p.getVehicle() instanceof com.bryanamaya.tecnocinetico.entity.ship.CoreFighterEntity ship
                        && ship.getControllingPassenger() == p) {
                    if (!ship.canJumpTo(key)) {
                        p.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                                        com.bryanamaya.tecnocinetico.entity.ship.CoreFighterEntity.lockReason(key))
                                .withStyle(net.minecraft.ChatFormatting.RED), true);
                        return;
                    }
                    ship.startJump(key);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Servidor -> cliente: este jugador está taladrando (para el sonido de su motor en los demás clientes). */
    public record DrillActivityPacket(int entityId) {
        public static void handle(DrillActivityPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.bryanamaya.tecnocinetico.client.DrillSounds.remoteActivity(msg.entityId())));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Servidor -> cliente: calor y ceniza del Nether de este jugador (0-100), para su barra. */
    public record HazardPacket(int heat, int ash) {
        public static void handle(HazardPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> com.bryanamaya.tecnocinetico.nether.ClientHazardData.set(msg.heat(), msg.ash()));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Cliente -> servidor: encender/apagar el gadget de una ranura del Equipo Táctico (botón junto a la ranura). */
    public record ToggleGadgetPacket(int slot) {
        public static void handle(ToggleGadgetPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                int slot = msg.slot();
                if (p == null || slot < com.bryanamaya.tecnocinetico.gear.TacticalGear.FACE || slot > com.bryanamaya.tecnocinetico.gear.TacticalGear.LAST_GADGET) {
                    return;
                }
                com.bryanamaya.tecnocinetico.gear.TacticalGear.of(p).ifPresent(g -> {
                    g.setEnabled(slot, !g.enabled(slot));
                    if (!g.enabled(slot) && slot == com.bryanamaya.tecnocinetico.gear.TacticalGear.BACK) {
                        com.bryanamaya.tecnocinetico.gear.GearEvents.THRUSTING.remove(p.getUUID());
                    }
                    p.level().playSound(null, p.getX(), p.getY(), p.getZ(), net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(),
                            net.minecraft.sounds.SoundSource.PLAYERS, 0.4F, g.enabled(slot) ? 1.4F : 0.9F);
                });
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Cliente -> servidor: aprieta/mantiene (true) o suelta (false) el gatillo de la Lanza Térmica. */
    public record LanceFirePacket(boolean on) {
        public static void handle(LanceFirePacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p != null) {
                    com.bryanamaya.tecnocinetico.item.weapon.ThermalLanceItem.trigger(p, msg.on());
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Cliente -> servidor: el jugador usó el Impulsor de Esquiva (el impulso ya lo aplicó su cliente). */
    public record DashPacket(float dx, float dz) {
        public static void handle(DashPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p != null) {
                    com.bryanamaya.tecnocinetico.gear.DashEvents.serverDash(p, msg.dx, msg.dz);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Servidor -> cliente: actitud y efectos de lo que hay alrededor (Bioescáner). */
    public record BioScanPacket(java.util.List<com.bryanamaya.tecnocinetico.gear.BioScan.Entry> entries) {
        public static void handle(BioScanPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.bryanamaya.tecnocinetico.client.BioScanClient.accept(msg.entries)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Cliente -> servidor: ver o no el estado de los compañeros con el Bioescáner. */
    public record BioPartnersPacket() {
        public static void handle(BioPartnersPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p != null) {
                    Boolean on = com.bryanamaya.tecnocinetico.gear.BioScan.togglePartners(p);
                    p.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.tecnocinetico."
                            + (on == null ? "no_bio_scanner" : on ? "bio_partners_on" : "bio_partners_off")), true);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    public record ToggleVisorPacket() {
        public static void handle(ToggleVisorPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p == null) {
                    return;
                }
                com.bryanamaya.tecnocinetico.gear.TacticalGear.of(p).ifPresent(g -> {
                    if (!g.get(com.bryanamaya.tecnocinetico.gear.TacticalGear.FACE).is(com.bryanamaya.tecnocinetico.item.ModItems.NIGHT_VISION_VISOR.get())) {
                        p.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.tecnocinetico.no_visor"), true);
                        return;
                    }
                    g.setVisorOn(!g.visorOn());
                    p.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                            g.visorOn() ? "message.tecnocinetico.visor_on" : "message.tecnocinetico.visor_off"), true);
                    p.level().playSound(null, p.getX(), p.getY(), p.getZ(), net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(),
                            net.minecraft.sounds.SoundSource.PLAYERS, 0.4F, g.visorOn() ? 1.4F : 0.9F);
                });
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Cliente -> servidor: hackear la máquina a la que se mira (Intrusor de Red). */
    public record HackPacket() {
        public static void handle(HackPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p != null) {
                    com.bryanamaya.tecnocinetico.end.NetworkHack.activate(p);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** El cliente empieza/deja de empujar con los Élitros de Propulsión. */
    public record ElytraThrustPacket(boolean on) {
        public static void handle(ElytraThrustPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p != null) {
                    if (msg.on) {
                        com.bryanamaya.tecnocinetico.gear.ThrusterElytraItem.THRUSTING.add(p.getUUID());
                    } else {
                        com.bryanamaya.tecnocinetico.gear.ThrusterElytraItem.THRUSTING.remove(p.getUUID());
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** El cliente empieza/deja de empujar con el jetpack. */
    public record JetpackPacket(boolean on) {
        public static void handle(JetpackPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p != null) {
                    if (msg.on) {
                        com.bryanamaya.tecnocinetico.gear.GearEvents.THRUSTING.add(p.getUUID());
                    } else {
                        com.bryanamaya.tecnocinetico.gear.GearEvents.THRUSTING.remove(p.getUUID());
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Copia del Equipo Táctico para el cliente (jetpack, pestaña). */
    /** Cliente -> servidor: tecla de habilidad del exoesqueleto (0 = habilidad de clase, 1 = sigilo). */
    public record ExoAbilityPacket(int which) {
        public static void handle(ExoAbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p != null && p.isAlive()) {
                    if (msg.which() == 1) {
                        com.bryanamaya.tecnocinetico.gear.ExoModuleEvents.toggleStealth(p);
                    } else {
                        com.bryanamaya.tecnocinetico.gear.ExoModuleEvents.ability(p);
                    }
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Servidor -> cliente: menas y contenedores encontrados por el Escáner de Terreno. */
    public record ScanResultPacket(java.util.List<net.minecraft.core.BlockPos> ores, java.util.List<net.minecraft.core.BlockPos> boxes) {
        public static void encode(ScanResultPacket m, FriendlyByteBuf b) {
            b.writeCollection(m.ores, FriendlyByteBuf::writeBlockPos);
            b.writeCollection(m.boxes, FriendlyByteBuf::writeBlockPos);
        }

        public static ScanResultPacket decode(FriendlyByteBuf b) {
            return new ScanResultPacket(b.readList(FriendlyByteBuf::readBlockPos), b.readList(FriendlyByteBuf::readBlockPos));
        }

        public static void handle(ScanResultPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.bryanamaya.tecnocinetico.client.ExoModuleClient.onScan(msg.ores, msg.boxes)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Servidor -> cliente: el Campo de Sigilo del propio jugador se encendió o apagó (indicador en pantalla). */
    public record StealthStatePacket(boolean on) {
        public static void handle(StealthStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.bryanamaya.tecnocinetico.client.ExoModuleClient.setStealth(msg.on)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Cliente -> servidor: tecla de habilidad de la armadura (Z). */
    public record ArmorAbilityPacket() {
        public static void handle(ArmorAbilityPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p != null) {
                    com.bryanamaya.tecnocinetico.item.armor.ArmorAbilities.activate(p);
                }
            });
            ctx.get().setPacketHandled(true);
        }
    }

    /** Servidor -> cliente: ticks que quedan de la habilidad de armadura y hasta poder repetirla (indicador). */
    public record ArmorAbilityStatePacket(int active, int ready) {
        public static void handle(ArmorAbilityStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.bryanamaya.tecnocinetico.client.ArmorAbilityHud.set(msg.active, msg.ready)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Servidor -> cliente: habilidad activa del exoesqueleto (ticks que dura y que faltan) y golpes de la Racha. */
    public record ExoAbilityStatePacket(int active, int ready, int streak) {
        public static void handle(ExoAbilityStatePacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.bryanamaya.tecnocinetico.client.ExoAbilityHud.set(msg.active, msg.ready, msg.streak)));
            ctx.get().setPacketHandled(true);
        }
    }

    public record SyncGearPacket(net.minecraft.nbt.CompoundTag tag) {
        public static void handle(SyncGearPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                    net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.bryanamaya.tecnocinetico.client.ClientGearHandler.apply(msg.tag)));
            ctx.get().setPacketHandled(true);
        }
    }

    /** Gadgets que lleva puestos un jugador (cara, espalda, pies), para que los demás los vean. */
    public record WornGadgetsPacket(int entityId, ItemStack face, ItemStack back, ItemStack feet, ItemStack wrist, ItemStack wristRight,
                                    ItemStack frame) {
        public static void encode(WornGadgetsPacket m, FriendlyByteBuf b) {
            b.writeVarInt(m.entityId);
            b.writeItem(m.face);
            b.writeItem(m.back);
            b.writeItem(m.feet);
            b.writeItem(m.wrist);
            b.writeItem(m.wristRight);
            b.writeItem(m.frame);
        }

        public static WornGadgetsPacket decode(FriendlyByteBuf b) {
            return new WornGadgetsPacket(b.readVarInt(), b.readItem(), b.readItem(), b.readItem(), b.readItem(), b.readItem(), b.readItem());
        }

        public static void handle(WornGadgetsPacket msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(
                    net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> com.bryanamaya.tecnocinetico.client.ClientGearHandler.applyWorn(msg.entityId, msg.face, msg.back, msg.feet, msg.wrist, msg.wristRight, msg.frame)));
            ctx.get().setPacketHandled(true);
        }
    }
}
