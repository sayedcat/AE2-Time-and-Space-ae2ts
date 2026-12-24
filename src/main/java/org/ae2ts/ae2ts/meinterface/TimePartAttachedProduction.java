package org.ae2ts.ae2ts.meinterface;

import appeng.api.config.Actionable;
import appeng.api.parts.IPartHost;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.GenericStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.server.level.ServerLevel;
import java.util.*;
import java.util.function.Function;
import org.ae2ts.ae2ts.crystal.SpatialCrystalRegistration;
import org.ae2ts.ae2ts.motherrock.*;
import org.ae2ts.ae2ts.substance.TimeKey;
import Item.ModItem;

public final class TimePartAttachedProduction {
    public static final long CONDENSER_COST_MB = 150_000L;
    private static final Map<ServerLevel,Set<String>> LOOT_FAILURES = new WeakHashMap<>();
    private record Lease(SpawnerBlockEntity spawner, long until, boolean infinity) {}
    private final TimeTechInterfacePart host;
    private final Map<BlockPos, Lease> leases = new HashMap<>();
    private long last = Long.MIN_VALUE;
    private final TimeInterfaceReturnInventory production;
    private boolean payingMother;
    public TimePartAttachedProduction(TimeTechInterfacePart host) {
        this.host = host;
        production=new TimeInterfaceReturnInventory(host::saveChanges,27);
    }
    public void save(CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries){production.writeToChildTag(tag,"SpawnerProduction",registries);}
    public void load(CompoundTag tag,net.minecraft.core.HolderLookup.Provider registries){production.readFromChildTag(tag,"SpawnerProduction",registries);}
    public boolean hasPending(){return !production.isEmpty();}
    public void clearContents(){production.clear();clear();}
    private void drainProduction(){
        production.returnToNetwork(new appeng.api.storage.MEStorage(){
            public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Spawner production");}
            public long insert(appeng.api.stacks.AEKey key,long amount,Actionable action,appeng.api.networking.security.IActionSource source){
                return action==Actionable.MODULATE?host.getReturnInventory().receive(key,amount,n->n):0;
            }
        },host.timeLogic().source());
    }
    public void clear() { leases.clear(); last = Long.MIN_VALUE; host.cropProduction().clear(); }
    public void modeChanged() { leases.clear(); host.cropProduction().modeChanged(); }
    public boolean hasTarget() {
        var level = level();
        if (!enabled() || level == null) return false;
        var pos = attachedTarget();
        return level.hasChunkAt(pos) && (level.getBlockEntity(pos) instanceof SpawnerBlockEntity
                || level.getBlockEntity(pos) instanceof appeng.blockentity.misc.CondenserBlockEntity
                || TimeCropProduction.crop(level.getBlockState(pos))
                || motherProduct(level, level.getBlockState(pos)) != null
                || InterfaceProductionRecipes.find(host,"mother",level.getBlockState(pos)) != null);
    }

    private BlockPos attachedTarget() {
        var p = host.adjacentPort();
        return p.target();
    }
    private boolean enabled() { return TimeInterfaceProductionRate.forHost(host) != null; }
    private ServerLevel level() { return host.getLevel() instanceof ServerLevel s ? s : null; }

    public void tick() {
        if (payingMother) return;
        ServerLevel level = level();
        if (!enabled() || level == null || !host.getMainNode().isActive()) { leases.clear(); host.cropProduction().modeChanged(); return; }
        long now = level.getGameTime();
        if (last == now) return;
        last = now;
        host.cropProduction().tick();
        drainProduction();
        leases.entrySet().removeIf(e -> e.getValue().until() <= now || !level.hasChunkAt(e.getKey())
                || level.getBlockEntity(e.getKey()) != e.getValue().spawner());
        BlockPos pos = attachedTarget();
        if (!level.hasChunkAt(pos)) return;
        BlockState state = level.getBlockState(pos);
        if (level.getBlockEntity(pos) instanceof appeng.blockentity.misc.CondenserBlockEntity condenser) {
            var recipe=InterfaceProductionRecipes.find(host,"condenser",state);
            if (InterfaceProductionRecipes.due(recipe,now)) {
                var product = condenserProduct(condenser);
                if (product != null) {
                    var products=recipe.products(List.of(product));
                    if(host.infinityMode())host.infinityProduction().replenish(products);
                    else payAndBuffer(products, recipe.timeMb(), recipe.amount());
                }
            }
            return;
        }
        // A paid lease suppresses spawning for this production interval only.
        if (level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
            var recipe=InterfaceProductionRecipes.find(host,"spawner",state);
            if (InterfaceProductionRecipes.due(recipe,now)) produceSpawner(level, pos, spawner,recipe);
            return;
        }
        var recipe=InterfaceProductionRecipes.find(host,"mother",state);
        if (!InterfaceProductionRecipes.due(recipe,now)) return;
        var fallback=motherProduct(level,state);
        var products=recipe.products(fallback==null?List.of():List.of(fallback));
        if(products.isEmpty())return;
        if(host.infinityMode())host.infinityProduction().replenish(products);
        else if(recipe.markerPerItem()>0)produceMarkedMother(products,recipe);
        else payAndBuffer(products,recipe.timeMb(),recipe.amount());
    }

    private boolean payAndBuffer(List<AEItemKey> products, long cost, long yield) {
        return payAndBuffer(products.stream().map(key -> new GenericStack(key, yield)).toList(), cost);
    }

    private boolean payAndBuffer(List<GenericStack> products, long cost) {
        var buffer=products.size()>TimeInterfaceReturnInventory.SLOTS?production:host.getReturnInventory();
        if (products.isEmpty() || !buffer.canReceiveBatch(products)) return false;
        var grid = host.timeLogic().grid();
        if (grid == null) return false;
        var inv = grid.getStorageService().getInventory();
        var source = host.timeLogic().source();
        if (inv.extract(TimeKey.INSTANCE, cost, Actionable.SIMULATE, source) != cost) return false;
        long paid = inv.extract(TimeKey.INSTANCE, cost, Actionable.MODULATE, source);
        if (paid != cost) {
            if (paid > 0) {
                long returned = inv.insert(TimeKey.INSTANCE, paid, Actionable.MODULATE, source);
                host.getReturnInventory().receive(TimeKey.INSTANCE, paid - returned, n -> n);
            }
            return false;
        }
        for (var product : products) buffer.receive(product.what(), product.amount(), n -> n);
        drainProduction();
        return true;
    }

    public long condenserYield() {
        return host.timeLogic().units() <= 2048 ? 10_000 : host.timeLogic().units() <= 4096 ? 1_000_000 : 100_000_000;
    }

    public static AEItemKey condenserProduct(appeng.blockentity.misc.CondenserBlockEntity condenser) {
        return switch (condenser.getConfigManager().getSetting(appeng.api.config.Settings.CONDENSER_OUTPUT)) {
            case MATTER_BALLS -> AEItemKey.of(appeng.core.definitions.AEItems.MATTER_BALL);
            case SINGULARITY -> AEItemKey.of(appeng.core.definitions.AEItems.SINGULARITY);
            default -> null;
        };
    }

    public static boolean requiresMarker(BlockState state) {
        var id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return id.getNamespace().equals("ae2_gvt") && Set.of("black_hole","white_hole",
                "almost_flawless_budding_paradox","flawed_budding_paradox",
                "chipped_budding_paradox","damaged_budding_paradox").contains(id.getPath());
    }

    private void produceMarkedMother(List<AEItemKey> products,InterfaceProductionRecipe recipe) {
        if(payingMother)return;
        var grid=host.timeLogic().grid();
        if(grid==null||!host.getReturnInventory().canReceiveBatch(products,recipe.amount()))return;
        long required=Math.multiplyExact(recipe.amount(),recipe.markerPerItem());
        var storage=grid.getStorageService().getInventory();var source=host.timeLogic().source();
        payingMother=true;
        try {
            if(storage.extract(TimeKey.INSTANCE,recipe.timeMb(),Actionable.SIMULATE,source)!=recipe.timeMb())return;
            var seen=new HashSet<AEItemKey>();
            for(int slot=0;slot<host.timeLogic().getConfig().size();slot++) {
                if(!(host.timeLogic().getConfig().getKey(slot) instanceof AEItemKey marker)||!seen.add(marker))continue;
                // Reserve enough private persisted space even if extraction is short and refunds are refused.
                var refunds=new ArrayList<GenericStack>();refunds.add(new GenericStack(marker,required));
                if(recipe.timeMb()>0)refunds.add(new GenericStack(TimeKey.INSTANCE,recipe.timeMb()));
                if(!production.canReceiveBatch(refunds))continue;
                if(storage.extract(marker,required,Actionable.SIMULATE,source)!=required)continue;
                long taken=storage.extract(marker,required,Actionable.MODULATE,source);
                if(taken!=required){refundMother(marker,taken,storage,source);return;}
                long paid=storage.extract(TimeKey.INSTANCE,recipe.timeMb(),Actionable.MODULATE,source);
                if(paid!=recipe.timeMb()) {
                    refundMother(marker,taken,storage,source);refundMother(TimeKey.INSTANCE,paid,storage,source);return;
                }
                for(var product:products)host.getReturnInventory().receive(product,recipe.amount(),n->n);
                return;
            }
        } finally {payingMother=false;}
    }

    private void refundMother(appeng.api.stacks.AEKey key,long amount,appeng.api.storage.MEStorage storage,
            appeng.api.networking.security.IActionSource source) {
        if(amount<=0)return;
        long returned=storage.insert(key,amount,Actionable.MODULATE,source);
        production.receive(key,amount-returned,n->n);
    }

    private void produceSpawner(ServerLevel level, BlockPos pos, SpawnerBlockEntity be,InterfaceProductionRecipe recipe) {
        var products = recipe.products(spawnerProducts(level, pos, be));
        boolean produced;
        if (host.infinityMode()) {
            // The existing infinity feature keeps its threshold and replenishment rules.
            // FAA extras remain a finite, explicitly paid batch even in this mode.
            produced = host.infinityProduction().replenish(products);
            var extras = org.ae2ts.ae2ts.compat.faa.ForbiddenSpawnerProducts.batch(host.timeLogic().units());
            var rate = TimeInterfaceProductionRate.forHost(host);
            if (rate != null && host.infinityProduction().eligible() && !extras.isEmpty())
                produced |= payAndBuffer(extras, recipe.timeMb());
        } else {
            var rate = TimeInterfaceProductionRate.forHost(host);
            if (rate == null) return;
            var batch = new ArrayList<GenericStack>();
            for (var key : products) batch.add(new GenericStack(key, recipe.amount()));
            batch.addAll(org.ae2ts.ae2ts.compat.faa.ForbiddenSpawnerProducts.batch(host.timeLogic().units()));
            produced = payAndBuffer(batch, recipe.timeMb());
        }
        if (produced) leases.put(pos.immutable(), new Lease(be, level.getGameTime() + recipe.interval(), host.infinityMode()));
    }

    /** The target product is deliberately explicit: a mother rock never returns itself. */
    public static AEItemKey motherProduct(ServerLevel level, BlockState state) {
        Block b = state.getBlock();
        var custom = TimeMotherRockProducts.product(b);
        if (custom != null) return custom;
        if (b == Blocks.BUDDING_AMETHYST) return AEItemKey.of(Items.AMETHYST_SHARD);
        if (b instanceof appeng.decorative.solid.BuddingCertusQuartzBlock) return AEItemKey.of(appeng.core.definitions.AEItems.CERTUS_QUARTZ_CRYSTAL);
        if (b == TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_DAMAGED.get()
                || b == TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_CRACKED.get()
                || b == TimeCrystalMotherRockRegistration.ENTROPY_REDUCED_FLAWED.get()
                || b == TimeCrystalMotherRockRegistration.ENTROPY_INCREASED_FLAWLESS.get()) return AEItemKey.of(ModItem.Time_Crystal);
        for (var e : LuxMotherRockRegistration.ALL) if (b == e.block().get()) return AEItemKey.of(ModItem.LUX_CRYSTAL);
        if (b == SpatialCrystalRegistration.MOTHER_ROCK.get()) return AEItemKey.of(SpatialCrystalRegistration.CRYSTAL.get());
        return null;
    }

    public static List<AEItemKey> spawnerProducts(ServerLevel level, BlockPos pos, SpawnerBlockEntity be) {
        try {
            CompoundTag saved = be.getSpawner().save(new CompoundTag());
            if (!saved.contains("SpawnData")) {
                // Initialize vanilla's own current spawn choice, never a random substitute.
                be.getSpawner().getOrCreateDisplayEntity(level, pos);
                saved = be.getSpawner().save(new CompoundTag());
            }
            CompoundTag data = saved.getCompound("SpawnData").getCompound("entity");
            if (!data.contains("id")) data = saved.getCompound("SpawnData");
            data = data.copy();
            data.remove("Passengers");
            Entity loaded = EntityType.loadEntityRecursive(data, level, Function.identity());
            if (!(loaded instanceof LivingEntity entity)) return List.of();
            ResourceKey<LootTable> key = entity.getLootTable();
            LootTable table = TimeCropProduction.expandedEntityTable(level, key);
            entity.moveTo(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 0, 0);
            var params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, entity)
                    .withParameter(LootContextParams.ORIGIN, entity.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
                    .create(LootContextParamSets.ENTITY);
            var result = new LinkedHashSet<AEItemKey>();
            table.getRandomItemsRaw(params, stack -> { if (!stack.isEmpty() && !equipment(stack)) result.add(AEItemKey.of(stack)); });
            return List.copyOf(result);
        } catch (RuntimeException unsupported) {
            var failures=LOOT_FAILURES.computeIfAbsent(level,ignored->new HashSet<>());
            String signature=unsupported.getClass().getName()+":"+unsupported.getMessage();
            if(failures.size()<32&&failures.add(signature))
                com.mojang.logging.LogUtils.getLogger().warn("Cannot enumerate spawner loot at {} in {}; SpawnData={}",
                        pos,level.dimension().location(),be.getSpawner().save(new CompoundTag()).getCompound("SpawnData"),unsupported);
            return List.of();
        }
    }

    public static boolean equipment(ItemStack stack) {
        Item item = stack.getItem();
        // Some packs make this crafting material wearable/enchantable through armor tags.
        // It remains the shulker's actual loot-table product, not equipped mob armor.
        if (item == Items.SHULKER_SHELL) return false;
        return item instanceof ArmorItem || item instanceof SwordItem || item instanceof ProjectileWeaponItem
                || item instanceof TridentItem || item instanceof MaceItem || stack.is(net.minecraft.tags.ItemTags.SWORDS)
                || stack.is(net.minecraft.tags.ItemTags.AXES) || stack.is(net.minecraft.tags.ItemTags.ARMOR_ENCHANTABLE)
                || stack.is(net.minecraft.tags.ItemTags.HEAD_ARMOR) || stack.is(net.minecraft.tags.ItemTags.CHEST_ARMOR)
                || stack.is(net.minecraft.tags.ItemTags.LEG_ARMOR) || stack.is(net.minecraft.tags.ItemTags.FOOT_ARMOR);
    }

    public static boolean frozen(Level level, BlockPos pos) {
        if (level.isClientSide() || !level.hasChunkAt(pos)) return false;
        if (!(level.getBlockEntity(pos) instanceof SpawnerBlockEntity target)) return false;
        for (Direction d : Direction.values()) {
            BlockPos source = pos.relative(d);
            if (!level.hasChunkAt(source)) continue;
            var be = level.getBlockEntity(source);
            if (be instanceof IPartHost ph && ph.getPart(d.getOpposite()) instanceof TimeTechInterfacePart part
                    && part.adjacentPort().target().equals(pos) && part.getMainNode().isActive()) {
                // Renew before the native tick too: grid and block-entity tick order must not
                // allow an unfrozen tick at every ten-tick boundary. tick() deduplicates payment.
                part.attachedProduction().tick();
                var lease = part.attachedProduction().leases.get(pos);
                if (part.attachedProduction().enabled() && lease != null && lease.until() > level.getGameTime()
                        && InterfaceProductionRecipes.find(part,"spawner",level.getBlockState(pos)) != null
                        && target == lease.spawner() && lease.infinity() == part.infinityMode()
                        && (!lease.infinity() || part.infinityProduction().eligible())) return true;
            }
        }
        return false;
    }
}
