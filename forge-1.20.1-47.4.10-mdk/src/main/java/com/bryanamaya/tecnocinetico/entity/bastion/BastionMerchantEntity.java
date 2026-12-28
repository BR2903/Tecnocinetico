package com.bryanamaya.tecnocinetico.entity.bastion;

import com.bryanamaya.tecnocinetico.Tecnocinetico;
import com.bryanamaya.tecnocinetico.lore.BastionReputation;
import com.bryanamaya.tecnocinetico.lore.BastionReputation.Rank;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Comerciante del Bastión (armero, ingeniero, médico, cartógrafo). Sus ofertas se arman cada vez que un jugador abre el
 * comercio, según SU rango ({@link BastionTrades}): lo que no alcanza no aparece, y el precio sube o baja con su
 * reputación. Las existencias (usos) son de la tienda, no del jugador, y se reponen cada día.
 */
public class BastionMerchantEntity extends AbstractVillager implements BastionMember {

    public enum Role {
        ARMORER("armorer"), ENGINEER("engineer"), MEDIC("medic"), CARTOGRAPHER("cartographer");

        public final String id;

        Role(String id) {
            this.id = id;
        }

        public static Role byId(int i) {
            return values()[Math.floorMod(i, values().length)];
        }
    }

    /** Mapas del cartógrafo: estructura (etiqueta), rango mínimo y precio. */
    private record MapDeal(String tag, Rank min, int emeralds) {}

    /** Los dos últimos llevan ("network_nodes" en el Overworld, "nether_nodes" en el Nether) al nodo vivo más cercano de la red del Capataz: lo vende a cualquiera (el precio sí depende del rango). */
    private static final MapDeal[] MAPS = {new MapDeal("on_raider_maps", Rank.REPUDIATED, 6), new MapDeal("on_corral_maps", Rank.ALLY, 8),
            new MapDeal("network_nodes", Rank.REPUDIATED, 12), new MapDeal("nether_nodes", Rank.REPUDIATED, 16)};
    /** Nodo al que apunta cada mapa de nodos guardado (si cae, se hace otro). */
    private final String[] nodeMapKey = new String[MAPS.length];
    private static final EntityDataAccessor<Integer> ROLE = SynchedEntityData.defineId(BastionMerchantEntity.class, EntityDataSerializers.INT);

    private int[] uses = new int[0];
    /** Índice de entrada (o -1 - mapa) de cada oferta mostrada ahora mismo. */
    private final List<Integer> shown = new ArrayList<>();
    private final ItemStack[] maps = new ItemStack[MAPS.length];
    private long lastRestockDay = -1;
    @Nullable
    private BlockPos home;

    public BastionMerchantEntity(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.5D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Monster.class, 8.0F, 0.55D, 0.7D));
        goalSelector.addGoal(1, new PanicGoal(this, 0.7D));
        goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.45D));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.35D));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ROLE, 0);
    }

    public Role getRole() {
        return Role.byId(entityData.get(ROLE));
    }

    public void setup(Role role, BlockPos stall) {
        entityData.set(ROLE, role.ordinal());
        home = stall.immutable();
        restrictTo(home, 3);
        uses = new int[0];
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        if (home == null) {
            setup(Role.byId(random.nextInt(Role.values().length)), blockPosition());
        }
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("entity." + Tecnocinetico.MOD_ID + ".bastion_merchant." + getRole().id);
    }

    // ------------------------------------------------------------------ comercio por rango

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isAlive() && !isTrading()) {
            if (!level().isClientSide) {
                Rank rank = BastionReputation.rank(player);
                int locked = offersFor(player);
                setTradingPlayer(player);
                openTradingScreen(player, getDisplayName().copy().append(" · ").append(rank.title()), 1);
                if (locked > 0) {
                    Rank next = nextRank(rank);
                    player.displayClientMessage(Component.translatable("message.tecnocinetico.merchant.locked", locked, next.title())
                            .withStyle(ChatFormatting.GRAY), true);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    private static Rank nextRank(Rank r) {
        Rank[] all = Rank.values();
        return all[Math.min(all.length - 1, Math.max(r.ordinal() + 1, Rank.ALLY.ordinal()))];
    }

    /** Rehace las ofertas para este jugador. Devuelve cuántas quedan bloqueadas por rango. */
    public int offersFor(Player player) {
        saveUses();
        int rep = BastionReputation.get(player);
        Rank rank = Rank.of(rep);
        float factor = BastionReputation.priceFactor(rep);
        List<BastionTrades.Entry> entries = BastionTrades.forRole(getRole());
        int total = entries.size() + (getRole() == Role.CARTOGRAPHER ? MAPS.length : 0);
        if (uses.length != total) {
            uses = new int[total];
        }
        MerchantOffers offers = new MerchantOffers();
        shown.clear();
        int locked = 0;
        for (int i = 0; i < entries.size(); i++) {
            if (!rank.atLeast(entries.get(i).min())) {
                locked++;
                continue;
            }
            add(offers, entries.get(i).offer().get(), i, factor);
        }
        if (getRole() == Role.CARTOGRAPHER) {
            for (int m = 0; m < MAPS.length; m++) {
                if (!rank.atLeast(MAPS[m].min())) {
                    locked++;
                    continue;
                }
                ItemStack map = map(m);
                if (!map.isEmpty()) {
                    add(offers, new MerchantOffer(new ItemStack(Items.EMERALD, MAPS[m].emeralds()), new ItemStack(Items.COMPASS),
                            map.copy(), 1, 8, 0.0F), entries.size() + m, factor);
                }
            }
        }
        this.offers = offers;
        return locked;
    }

    private void add(MerchantOffers offers, MerchantOffer o, int index, float factor) {
        for (int k = 0; k < uses[index]; k++) {
            o.increaseUses();
        }
        o.setSpecialPriceDiff(Math.round(o.getBaseCostA().getCount() * factor));
        offers.add(o);
        shown.add(index);
    }

    /** Copia los usos de las ofertas mostradas a las existencias de la tienda. */
    private void saveUses() {
        if (offers == null) {
            return;
        }
        for (int k = 0; k < shown.size() && k < offers.size(); k++) {
            int i = shown.get(k);
            if (i >= 0 && i < uses.length) {
                uses[i] = offers.get(k).getUses();
            }
        }
    }

    /** Mapa de su dimensión con una X en el nodo. */
    public static ItemStack nodeMap(ServerLevel level, com.bryanamaya.tecnocinetico.lore.CapatazNetwork.Node n) {
        BlockPos pos = n.center();
        ItemStack map = MapItem.create(level, pos.getX(), pos.getZ(), (byte) 3, true, true);
        MapItem.renderBiomePreviewMap(level, map);
        MapItemSavedData.addTargetDecoration(map, pos, "+", MapDecoration.Type.RED_X);
        return map;
    }

    private ItemStack map(int m) {
        boolean nether = MAPS[m].tag().equals("nether_nodes");
        if ((nether || MAPS[m].tag().equals("network_nodes")) && level() instanceof ServerLevel sl) {
            var nodes = com.bryanamaya.tecnocinetico.lore.CapatazNetwork.nodes(sl.getServer());
            boolean stale = maps[m] == null || nodes.stream().anyMatch(n -> n.destroyed() && n.key().equals(nodeMapKey[m]));
            if (stale) {
                var dim = nether ? net.minecraft.world.level.Level.NETHER : net.minecraft.world.level.Level.OVERWORLD;
                ServerLevel target = sl.getServer().getLevel(dim);
                BlockPos from = nether ? new BlockPos(getBlockX() / 8, 64, getBlockZ() / 8) : blockPosition();      // por dónde saldría el portal
                var n = sl.dimension() == net.minecraft.world.level.Level.OVERWORLD && target != null
                        ? com.bryanamaya.tecnocinetico.lore.CapatazNetwork.nearestAlive(sl.getServer(), dim, from) : null;
                if (n == null) {
                    maps[m] = ItemStack.EMPTY;
                } else {
                    ItemStack map = nodeMap(target, n);
                    map.setHoverName(Component.translatable("item.tecnocinetico.map." + MAPS[m].tag(),
                            Component.translatable("network.tecnocinetico.type." + n.type().id)));
                    maps[m] = map;
                    nodeMapKey[m] = n.key();
                }
            }
            return maps[m];
        }
        if (maps[m] == null && level() instanceof ServerLevel sl) {
            TagKey<Structure> tag = TagKey.create(Registries.STRUCTURE, ResourceLocation.fromNamespaceAndPath(Tecnocinetico.MOD_ID, MAPS[m].tag()));
            BlockPos pos = sl.findNearestMapStructure(tag, blockPosition(), 100, false);
            if (pos == null) {
                maps[m] = ItemStack.EMPTY;
            } else {
                ItemStack map = MapItem.create(sl, pos.getX(), pos.getZ(), (byte) 2, true, true);
                MapItem.renderBiomePreviewMap(sl, map);
                MapItemSavedData.addTargetDecoration(map, pos, "+", MapDecoration.Type.RED_X);
                map.setHoverName(Component.translatable("item.tecnocinetico.map." + MAPS[m].tag()));
                maps[m] = map;
            }
        }
        return maps[m] == null ? ItemStack.EMPTY : maps[m];
    }

    @Override
    public void setTradingPlayer(@Nullable Player player) {
        if (player == null) {
            saveUses();
        }
        super.setTradingPlayer(player);
    }

    @Override
    protected void updateTrades() {
        // se arman al abrir el comercio (dependen del jugador)
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (offer.shouldRewardExp()) {
            level().addFreshEntity(new net.minecraft.world.entity.ExperienceOrb(level(), getX(), getY() + 0.5D, getZ(), 2 + random.nextInt(3)));
        }
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        long day = level().getDayTime() / 24000L;
        if (day != lastRestockDay) {
            lastRestockDay = day;
            java.util.Arrays.fill(uses, 0);
            if (offers != null) {
                offers.forEach(MerchantOffer::resetUses);
            }
        }
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return SoundEvents.VILLAGER_TRADE;
    }

    @Override
    protected SoundEvent getTradeUpdatedSound(boolean success) {
        return success ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_NO;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isTrading() ? SoundEvents.VILLAGER_TRADE : SoundEvents.VILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VILLAGER_DEATH;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        saveUses();
        super.addAdditionalSaveData(tag);
        tag.putInt("Role", getRole().ordinal());
        tag.putIntArray("StockUses", uses);
        tag.putLong("LastRestock", lastRestockDay);
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(ROLE, tag.getInt("Role"));
        uses = tag.getIntArray("StockUses");
        lastRestockDay = tag.getLong("LastRestock");
        if (tag.contains("Home")) {
            home = NbtUtils.readBlockPos(tag.getCompound("Home"));
            restrictTo(home, 3);
        }
    }
}
