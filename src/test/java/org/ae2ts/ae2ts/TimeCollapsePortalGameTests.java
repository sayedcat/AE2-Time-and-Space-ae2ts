package org.ae2ts.ae2ts;

import java.util.concurrent.atomic.AtomicReference;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.ae2ts.ae2ts.dimension.TimeCollapseDimension;
import org.ae2ts.ae2ts.dimension.portal.*;
import org.ae2ts.ae2ts.equipment.gravity.*;

@GameTestHolder("ae2ts_time_portal_tests")
@PrefixGameTestTemplate(false)
public final class TimeCollapsePortalGameTests {
    @GameTest(template="empty",timeoutTicks=220)
    public static void entangledSingularityClosesOnceBeforeTeleportAndKeepsRealm(GameTestHelper h) {
        var level=h.getLevel();var center=h.absolutePos(new BlockPos(300,120,0));build(h,center);
        level.setBlockAndUpdate(center,TimeCollapsePortalRegistration.BLOCK.get().defaultBlockState());
        var portal=(TimeCollapsePortalBlockEntity)level.getBlockEntity(center);
        var destination=level.getServer().getLevel(TimeCollapseDimension.KEY);
        var kept=new BlockPos(12,5,12);destination.getChunkAt(kept);destination.setBlockAndUpdate(kept,Blocks.DIAMOND_BLOCK.defaultBlockState());
        h.runAfterDelay(170,()->{
            h.assertTrue(portal.isFormed(),"Actual 160-tick formation completed");
            var normal=drop(level,Vec3.atCenterOf(center),appeng.core.definitions.AEItems.SINGULARITY.stack());
            var outside=drop(level,Vec3.atCenterOf(center).add(3.3,3.3,0),appeng.core.definitions.AEItems.QUANTUM_ENTANGLED_SINGULARITY.stack());
            TimeCollapsePortalBlockEntity.tick(level,center,portal.getBlockState(),portal);
            h.assertTrue(!portal.isRemoved()&&normal.isAlive()&&outside.isAlive(),"Ordinary singularity and AABB corner outside sphere do not close");
            var stack=appeng.core.definitions.AEItems.QUANTUM_ENTANGLED_SINGULARITY.stack(4);
            var marker=new CompoundTag();marker.putString("pair","retained");stack.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(marker));
            var item=drop(level,Vec3.atCenterOf(center).add(3.4,0,0),stack);
            var extra=drop(level,Vec3.atCenterOf(center),appeng.core.definitions.AEItems.QUANTUM_ENTANGLED_SINGULARITY.stack(2));
            var player=GameTestPlayers.create(h);player.teleportTo(center.getX()+.5,center.getY(),center.getZ()+.5);
            portal.setExcited(true);
            TimeCollapsePortalBlockEntity.tick(level,center,portal.getBlockState(),portal);
            h.assertTrue(level.isEmptyBlock(center)&&portal.isRemoved(),"Sphere surface accepts closure and removes actual portal anchor");
            h.assertTrue(item.getItem().getCount()+extra.getItem().getCount()==5,"Exactly one singularity consumed across all dropped stacks");
            h.assertTrue(item.getItem().get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag().getString("pair").equals("retained"),"Remaining entanglement data retained");
            h.assertTrue(player.level()==level,"Closure happens before same-tick player teleport");
            h.assertTrue(destination.getBlockState(kept).is(Blocks.DIAMOND_BLOCK),"Internal realm blocks retained");
            normal.discard();outside.discard();item.discard();extra.discard();destination.removeBlock(kept,false);level.getServer().getPlayerList().remove(player);h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void formingClosureSurvivesReloadAndOnlyRemovesEntrance(GameTestHelper h) {
        var level=h.getLevel();var center=h.absolutePos(new BlockPos(340,120,0));build(h,center);
        level.setBlockAndUpdate(center,TimeCollapsePortalRegistration.BLOCK.get().defaultBlockState());
        h.runAfterDelay(40,()->{
            var old=(TimeCollapsePortalBlockEntity)level.getBlockEntity(center);var saved=old.saveWithoutMetadata(level.registryAccess());
            var portal=new TimeCollapsePortalBlockEntity(center,old.getBlockState());portal.loadWithComponents(saved,level.registryAccess());old.setRemoved();level.setBlockEntity(portal);
            var remaining=new java.util.HashMap<BlockPos,net.minecraft.world.level.block.state.BlockState>();
            for(var p:TimeCollapsePortalStructure.OFFSETS)if(!p.equals(BlockPos.ZERO))remaining.put(center.offset(p),level.getBlockState(center.offset(p)));
            var outside=drop(level,Vec3.atCenterOf(center).add(3,0,0),appeng.core.definitions.AEItems.QUANTUM_ENTANGLED_SINGULARITY.stack());
            TimeCollapsePortalBlockEntity.tick(level,center,portal.getBlockState(),portal);
            h.assertFalse(portal.isRemoved(),"Unformed field uses current radius instead of final sphere");outside.discard();
            // Record after the preceding natural growth tick.
            remaining.replaceAll((p,s)->level.getBlockState(p));
            var item=drop(level,Vec3.atCenterOf(center),appeng.core.definitions.AEItems.QUANTUM_ENTANGLED_SINGULARITY.stack());
            TimeCollapsePortalBlockEntity.tick(level,center,portal.getBlockState(),portal);
            h.assertTrue(level.isEmptyBlock(center)&&!item.isAlive(),"One dropped entangled singularity closes during formation after reload");
            remaining.forEach((p,s)->h.assertTrue(level.getBlockState(p).equals(s),"Unconsumed structure unchanged and consumed blocks stay absent"));
            for(var p:TimeCollapsePortalStructure.OFFSETS)level.removeBlock(center.offset(p),false);
            build(h,center);h.assertTrue(TimeCollapsePortalStructure.matches(level,center),"Original exact blueprint can be rebuilt after closure");
            for(var p:TimeCollapsePortalStructure.OFFSETS)level.removeBlock(center.offset(p),false);h.succeed();
        });
    }
    @GameTest(template="empty")
    public static void jeiMaterialsMatchExactActivationBlueprint(GameTestHelper h) {
        var materials=TimeCollapsePortalStructure.materials();
        h.assertTrue(materials.size()==2&&materials.get(org.ae2ts.ae2ts.block.LuxCrystalBlockRegistration.BLOCK.get())==1
                &&materials.get(Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK.get())==42,"JEI counts exact 43 activation blocks");
        h.assertTrue(TimeCollapsePortalStructure.OFFSETS.stream().distinct().count()==43
                &&TimeCollapsePortalStructure.OFFSETS.get(TimeCollapsePortalStructure.CENTER_INDEX).equals(BlockPos.ZERO),"Preview positions unique and central core consistent");h.succeed();
    }
    private static net.minecraft.world.entity.item.ItemEntity drop(net.minecraft.server.level.ServerLevel level,Vec3 pos,net.minecraft.world.item.ItemStack stack) {
        var item=new net.minecraft.world.entity.item.ItemEntity(level,pos.x,pos.y,pos.z,stack);item.setNoGravity(true);item.setDeltaMovement(Vec3.ZERO);level.addFreshEntity(item);return item;
    }
    private static void build(GameTestHelper h, BlockPos center) {
        var chunk=new net.minecraft.world.level.ChunkPos(center);
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)h.getLevel().setChunkForced(chunk.x+x,chunk.z+z,true);
        for (BlockPos p : TimeCollapsePortalStructure.OFFSETS) {
            h.getLevel().getChunkAt(center.offset(p));
            h.getLevel().setBlockAndUpdate(center.offset(p), TimeCollapsePortalStructure.expected(p));
        }
    }
    @GameTest(template = "empty", timeoutTicks = 260)
    public static void blackHoleImpactActivatesExactSavedBuildConsumesGraduallyPersistsAndTransfers(GameTestHelper h) {
        var level=h.getLevel();
        BlockPos center=h.absolutePos(new BlockPos(0,200,0));
        build(h,center);
        var extra=center.offset(2,1,1);
        level.setBlockAndUpdate(extra,Blocks.DIAMOND_BLOCK.defaultBlockState());
        var player=GameTestPlayers.create(h);
        player.setGameMode(GameType.CREATIVE);
        player.teleportTo(center.getX()+10,center.getY()+8,center.getZ()+10);
        h.assertTrue(TimeCollapsePortalStructure.matches(level, center), "Saved structure matches before core impact");
        var shot=impact(h,player,center);
        h.assertTrue(shot.isRemoved(),"Core impact consumes the shot without destructive bloom; position="
                + shot.position() + ", core=" + center + ", bloom=" + shot.bloomTicks());
        h.assertTrue(!net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.containsKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ae2ts","time_collapse_portal")),"Field has no entity type registration");
        h.assertTrue(TimeCollapsePortalRegistration.BLOCK.get().asItem()==net.minecraft.world.item.Items.AIR,"No field item exists");
        h.assertTrue(level.getBlockEntity(center) instanceof TimeCollapsePortalBlockEntity,"Field uses a block anchor");
        AtomicReference<TimeCollapsePortalBlockEntity> current=new AtomicReference<>((TimeCollapsePortalBlockEntity)level.getBlockEntity(center));
        h.assertTrue(!TimeCollapsePortalStructure.activateFromImpact(shot,center),"Consumed shot cannot activate again");
        h.assertTrue(current.get().consumedCount()==1,"Only central core consumed on activation");
        h.assertTrue(!current.get().isFormed(),"Field initially unformed");
        h.runAfterDelay(40,()->{
            var original=current.get();
            h.assertTrue(original.consumedCount()>0 && original.consumedCount()<43,"Only inner blocks consumed during expansion");
            h.assertTrue(!original.isFormed(),"Formation progresses gradually");
            CompoundTag tag=original.saveWithoutMetadata(level.registryAccess());
            var restored=new TimeCollapsePortalBlockEntity(center,original.getBlockState());restored.loadWithComponents(tag,level.registryAccess());
            h.assertTrue(restored.formationTicks()==original.formationTicks() && restored.consumedCount()==original.consumedCount(),"Progress and consumed mask survive NBT reload");
            original.setRemoved();level.setBlockEntity(restored);current.set(restored);
        });
        h.runAfterDelay(180,()->{
            var portal=current.get();
            h.assertTrue(portal.isFormed() && portal.consumedCount()==43,"All and only 43 structure blocks consumed");
            h.assertTrue(portal.bounds().getXsize()==7 && portal.bounds().getYsize()==7 && portal.bounds().getZsize()==7,"Portal size exactly 7x7x7");
            for(BlockPos p:TimeCollapsePortalStructure.OFFSETS) h.assertTrue(p.equals(BlockPos.ZERO) ? level.getBlockState(center).is(TimeCollapsePortalRegistration.BLOCK.get()) : level.isEmptyBlock(center.offset(p)),"Template consumed, only non-entity field anchor remains");
            h.assertTrue(level.getBlockState(extra).is(Blocks.DIAMOND_BLOCK),"Unrelated block inside volume survives");
            player.teleportTo(center.getX()+.5,center.getY(),center.getZ()+.5);
        });
        h.runAfterDelay(185,()->{
            h.assertTrue(player.level().dimension().equals(TimeCollapseDimension.KEY),"Touch transfers through actual server tick");
            h.assertTrue(player.position().distanceTo(Vec3.ZERO)<1,"First arrival at realm origin");
            h.assertTrue(player.serverLevel().getBlockState(TimeCollapseDimension.FOUNDATION).is(org.ae2ts.ae2ts.block.FieldFoundationRegistration.FIELD_SHELL.get()),"Foundation generated");
            level.removeBlock(center,false);level.removeBlock(extra,false);
            level.getServer().getPlayerList().remove(player);h.succeed();
        });
    }
    private static GravityBlackHole impact(GameTestHelper h,net.minecraft.server.level.ServerPlayer player,BlockPos center) {
        var shot=GravitySlingshotRegistration.BLACK_HOLE.get().create(h.getLevel());
        // Start inside the shell: the extra preservation-test block must not graze the diagonal ray.
        shot.setOwner(player);shot.setPos(Vec3.atCenterOf(center).add(1,1,1));
        shot.setDeltaMovement(new Vec3(-2,-2,-2));h.getLevel().addFreshEntity(shot);shot.tick();return shot;
    }
    @GameTest(template = "empty")
    public static void incompleteStructureAndOuterImpactNeverActivate(GameTestHelper h) {
        var level=h.getLevel();BlockPos center=h.absolutePos(new BlockPos(64,200,0));build(h,center);
        var player=GameTestPlayers.create(h);player.setGameMode(GameType.CREATIVE);
        player.teleportTo(center.getX()+12,center.getY()+8,center.getZ()+12);
        level.removeBlock(center.offset(TimeCollapsePortalStructure.OFFSETS.getFirst()),false);
        var shot=impact(h,player,center);
        h.assertTrue(level.getBlockState(center).is(org.ae2ts.ae2ts.block.LuxCrystalBlockRegistration.BLOCK.get())
                && shot.bloomTicks()==0,"Missing outer member prevents activation and retains normal impact");shot.discard();
        build(h,center);
        shot=GravitySlingshotRegistration.BLACK_HOLE.get().create(level);shot.setOwner(player);
        // The knot leaves the centerline open. Aim at its front strand.
        shot.setPos(Vec3.atCenterOf(center).add(-1,0,8));shot.setDeltaMovement(0,0,-8);
        level.addFreshEntity(shot);shot.tick();
        h.assertTrue(shot.bloomTicks()==0 && !(level.getBlockEntity(center) instanceof TimeCollapsePortalBlockEntity),"Outer member impact does not activate");shot.discard();
        var remote=GravitySlingshotRegistration.BLACK_HOLE.get().create(level);remote.setOwner(player);remote.setPos(Vec3.atCenterOf(center).add(8,8,8));
        h.assertTrue(!TimeCollapsePortalStructure.activateFromImpact(remote,center),"A shot away from the core cannot activate");
        for(BlockPos p:TimeCollapsePortalStructure.OFFSETS) level.removeBlock(center.offset(p),false);
        level.getServer().getPlayerList().remove(player);h.succeed();
    }
    @GameTest(template="empty",batch="legacy_portal_mask")
    public static void unfinishedLegacyFieldRetainsOriginalConsumptionOrder(GameTestHelper h) {
        var level=h.getLevel();
        var center=h.absolutePos(new BlockPos(1,100,1));
        var anchor=TimeCollapsePortalRegistration.BLOCK.get().defaultBlockState();
        level.setBlock(center,anchor,3);
        var field=(TimeCollapsePortalBlockEntity)level.getBlockEntity(center);
        var legacy=new CompoundTag();
        legacy.putInt("FormationTicks",159);
        legacy.putLongArray("Consumed",new long[]{((1L<<43)-1) & ~(1L<<20) & ~(1L<<22)});
        field.loadWithComponents(legacy,level.registryAccess());
        var material=Ae2ts.TIME_INJECTED_CRYSTAL_BLOCK.get().defaultBlockState();
        for(int side:new int[]{-1,1}) {
            level.setBlock(center.offset(0,0,3*side),material,2);
            level.setBlock(center.offset(0,-2*side,3*side),material,2);
        }
        TimeCollapsePortalBlockEntity.tick(level,center,anchor,field);
        h.assertTrue(field.isFormed()&&field.consumedCount()==43,"Old mask completes after reload");
        for(int side:new int[]{-1,1}) {
            h.assertTrue(level.isEmptyBlock(center.offset(0,0,3*side)),"Consume original axis block");
            h.assertTrue(level.getBlockState(center.offset(0,-2*side,3*side)).equals(material),"Leave knot-only position untouched");
            level.removeBlock(center.offset(0,-2*side,3*side),false);
        }
        level.removeBlock(center,false);
        h.succeed();
    }
    @GameTest(template="empty")
    public static void rippleBoundsSurfaceDistanceSpeedAndRemovedTool(GameTestHelper h) {
        var origin=new BlockPos(0,20,0);
        h.assertTrue(TimeCollapseGroundRipples.eligible(origin,origin.offset(3,-4,3),3.5),"7x7 corner is eligible");
        h.assertTrue(!TimeCollapseGroundRipples.eligible(origin,origin.offset(4,-4,0),3.5),"Eighth column excluded");
        h.assertTrue(!TimeCollapseGroundRipples.eligible(origin,origin.offset(0,-9,0),3.5),"Block more than four from sphere surface excluded");
        h.assertTrue(TimeCollapseGroundRipples.eligible(origin,origin.offset(0,-8,0),3.5),"Block exactly four from sphere surface included");
        h.assertTrue(TimeCollapseGroundRipples.strength(3.51,-3.5,0,3.5,2)==0,"No wave outside footprint");
        h.assertTrue(TimeCollapseGroundRipples.strength(0,-7.51,0,3.5,2)==0,"No wave beyond four from surface");
        double near=TimeCollapseGroundRipples.strength(.7,-3.5,0,3.5,1);
        double far=TimeCollapseGroundRipples.strength(1.3,-3.5,0,3.5,2);
        h.assertTrue(near>.2 && far>.2,"Slow wave advances about .6 block per second");
        h.assertTrue(Math.abs(near-TimeCollapseGroundRipples.strength(.7,-3.5,0,3.5,7))<.00001,"Continuous six-second cycle");
        h.assertTrue(!net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("ae2ts","entropy_fitter")),"Removed tool is not registered");
        h.succeed();
    }
    @GameTest(template = "empty",timeoutTicks=100)
    public static void changedTemplateAbortsWithoutDestroyingReplacement(GameTestHelper h) {
        var level=h.getLevel();BlockPos center=h.absolutePos(new BlockPos(128,200,0));build(h,center);
        level.setBlockAndUpdate(center,TimeCollapsePortalRegistration.BLOCK.get().defaultBlockState());
        var portal=(TimeCollapsePortalBlockEntity)level.getBlockEntity(center);
        level.setBlockAndUpdate(center,Blocks.DIAMOND_BLOCK.defaultBlockState());
        h.runAfterDelay(40,()->{
            h.assertTrue(portal.isRemoved(),"Changed template aborts formation");
            h.assertTrue(level.getBlockState(center).is(Blocks.DIAMOND_BLOCK),"Replacement is never swallowed");
            for(BlockPos p:TimeCollapsePortalStructure.OFFSETS) level.removeBlock(center.offset(p),false);
            h.succeed();
        });
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void savedLegacyPortalMigratesWithoutSpawningEntity(GameTestHelper h) {
        var level=h.getLevel();var center=h.absolutePos(new BlockPos(4,30,4));build(h,center);
        var tag=new CompoundTag();tag.putString("id","ae2ts:time_collapse_portal");
        var positions=new net.minecraft.nbt.ListTag();
        positions.add(net.minecraft.nbt.DoubleTag.valueOf(center.getX()+.5));
        positions.add(net.minecraft.nbt.DoubleTag.valueOf(center.getY()+.5));
        positions.add(net.minecraft.nbt.DoubleTag.valueOf(center.getZ()+.5));tag.put("Pos",positions);
        tag.putInt("FormationTicks",40);tag.putLongArray("Consumed",new long[]{0});
        h.assertTrue(net.minecraft.world.entity.EntityType.create(tag,level).isEmpty(),"Old NBT never creates an entity");
        h.runAfterDelay(2,()->{
            h.assertTrue(level.getBlockEntity(center) instanceof TimeCollapsePortalBlockEntity,"Old saved portal converted to field block state");
            var field=(TimeCollapsePortalBlockEntity)level.getBlockEntity(center);
            h.assertTrue(field.formationTicks()>=40,"Saved formation progress retained");
            h.assertTrue(field.isConsumed(TimeCollapsePortalStructure.CENTER_INDEX),"Core now represented by field anchor");
            for(var offset:TimeCollapsePortalStructure.OFFSETS)level.removeBlock(center.offset(offset),false);
            h.succeed();
        });
    }
}
