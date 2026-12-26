package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.MEStorage;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.hollow.*;
import org.ae2ts.ae2ts.provider.*;


import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.*;
import org.ae2ts.ae2ts.hollow.*;
import org.ae2ts.ae2ts.provider.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HollowGameTests {
    private static List<HollowStructure.Cell> legacyAdditions(){
        return HollowBlueprint.legacy().cells().subList(3198,4080);
    }
    private static HollowBlockEntity build(GameTestHelper h,Direction facing){
        return build(h, facing, HollowBlueprint.legacy());
    }
    private static HollowBlockEntity build(GameTestHelper h,Direction facing,HollowBlueprint plan){
        var pos=h.absolutePos(new BlockPos(56,3,56));var level=h.getLevel();
        for(var cell:plan.cells())level.setBlock(cell.at(pos,facing),cell.block().defaultBlockState(),3);
        level.setBlock(pos,GeometricDeconstructionCubeRegistration.BLOCK.get().defaultBlockState().setValue(HollowBlock.FACING,facing),3);
        for(int side:new int[]{-1,1})level.setBlock(pos.relative(facing.getCounterClockWise(),side),ConjugatePatternProviderRegistration.BLOCK.get().defaultBlockState(),3);
        var be=(HollowBlockEntity)level.getBlockEntity(pos);be.invalidate();return be;
    }
    @GameTest(template="hollow_empty",batch="hollow_unified",timeoutTicks=200)
    public static void unifiedStructureRequiresAllMaterialsAndRejectsOldUpgradeButton(GameTestHelper h)throws Exception{
        var be=build(h,Direction.NORTH);var level=h.getLevel();var player=GameTestPlayers.create(h);
        try{
            // The login handler grants a brain interface. Start the inventory fixture empty.
            player.getInventory().clearContent();
            player.setPos(be.getBlockPos().getCenter());player.getAbilities().instabuild=false;
            var menu=new HollowMenu(15,player.getInventory(),be);
            h.assertTrue(HollowBlueprint.legacy().cells().size()==4080&&be.formed()&&be.legacy(),"Legacy 4080-cell blueprint");
            h.assertTrue(HollowBlueprint.legacy().materials().get(DomeAssemblyUnitRegistration.BLOCK.get())==202&&HollowBlueprint.legacy().materials().get(ConstraintCubeRegistration.SPACE.get())==1326,"Former second-tier materials counted exactly once");
            h.assertTrue(be.formed()&&menu.value(0)==1&&menu.value(5)==0,"Single full structure, obsolete menu slot stays zero");
            h.assertFalse(menu.clickMenuButton(player,1),"Old upgrade button packet rejected");
            h.assertFalse(be.getUpdateTag(level.registryAccess()).contains("Second"),"No second-tier flag in real update packet");
            var saved=be.saveWithFullMetadata(level.registryAccess());var restored=new HollowBlockEntity(be.getBlockPos(),be.getBlockState());restored.setLevel(level);restored.loadWithComponents(saved,level.registryAccess());
            h.assertTrue(restored.formed()&&restored.visualStart()==be.visualStart(),"Existing complete structure reload preserves phase");
            for(var cell:legacyAdditions())level.setBlock(cell.at(be.getBlockPos(),be.facing()),Blocks.AIR.defaultBlockState(),3);
            h.assertFalse(be.formed()||restored.formed(),"Former first tier alone no longer forms");
            h.assertFalse(HollowScheduler.build(player,be),"Survival missing added materials cannot place free blocks");
            h.assertTrue(legacyAdditions().stream().allMatch(c->level.getBlockState(c.at(be.getBlockPos(),be.facing())).isAir()),"Missing inventory changes no former additions");
            for(var cell:legacyAdditions()){
                int first=cell.block()==DomeAssemblyUnitRegistration.BLOCK.get()?0:4;
                for(int i=first;i<first+(first==0?4:11);i++){
                    var stack=player.getInventory().getItem(i);
                    if(stack.isEmpty()){player.getInventory().setItem(i,new ItemStack(cell.block()));break;}
                    if(stack.getCount()<64){stack.grow(1);break;}
                }
            }
            h.assertTrue(player.getInventory().items.stream().mapToInt(ItemStack::getCount).sum()==882,"Exactly 882 formerly second-tier materials supplied");
            var obstruction=legacyAdditions().getFirst().at(be.getBlockPos(),be.facing());level.setBlock(obstruction,Blocks.STONE.defaultBlockState(),3);
            h.assertFalse(HollowScheduler.build(player,be),"Added geometry obstruction rejects whole construction");
            h.assertTrue(player.getInventory().items.stream().mapToInt(ItemStack::getCount).sum()==882,"Obstruction consumes nothing");
            level.setBlock(obstruction,Blocks.AIR.defaultBlockState(),3);
            h.assertTrue(HollowScheduler.build(player,be)&&be.formed()&&player.getInventory().isEmpty(),"Same scheduler completes former first tier with exact 680 space / 202 dome materials");
            h.assertTrue(HollowScheduler.build(player,be)&&player.getInventory().isEmpty(),"Repeated complete construction consumes nothing");
            for(var cell:java.util.List.of(HollowBlueprint.legacy().pieces().get(1).getFirst(),legacyAdditions().stream().filter(c->c.block()==ConstraintCubeRegistration.SPACE.get()).findFirst().orElseThrow())){
                var pos=cell.at(be.getBlockPos(),be.facing());level.destroyBlock(pos,false);h.assertFalse(be.formed(),"Missing cage or rod invalidates whole structure");
                player.getInventory().setItem(0,new ItemStack(cell.block()));h.assertTrue(HollowScheduler.build(player,be)&&be.formed()&&player.getInventory().isEmpty(),"One missing member repaired via same scheduler");
            }
            h.succeed();
        }finally{level.getServer().getPlayerList().remove(player);}
    }
    @GameTest(template="hollow_empty",batch="hollow_unified_creative",timeoutTicks=160)
    public static void creativeUnifiedBuildsAllGeometryAndNeverConsumesInventory(GameTestHelper h){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(56,3,29));level.setBlock(pos,GeometricDeconstructionCubeRegistration.BLOCK.get().defaultBlockState(),3);
        var be=(HollowBlockEntity)level.getBlockEntity(pos);var player=GameTestPlayers.create(h);
        try{
            player.setPos(pos.getCenter());player.getAbilities().instabuild=true;
            player.getInventory().setItem(0,new ItemStack(DomeAssemblyUnitRegistration.ITEM.get(),5));
            player.getInventory().setItem(1,new ItemStack(ConstraintCubeRegistration.SPACE_ITEM.get(),7));
            h.assertTrue(HollowScheduler.build(player,be)&&be.formed()&&!be.legacy(),"Creative one-step build uses the open cube");
            h.assertTrue(player.getInventory().getItem(0).getCount()==5&&player.getInventory().getItem(1).getCount()==7,"Creative never shrinks existing stacks");
            for(var c:HollowStructure.buildCells(be.blueprint(),level,pos,be.facing()))h.assertTrue(level.getBlockState(c.at(pos,be.facing())).is(c.block()),"Every actual required cell placed");
            h.succeed();
        }finally{level.getServer().getPlayerList().remove(player);}
    }
    @GameTest(template="hollow_empty",batch="hollow_unified_motion",timeoutTicks=160)
    public static void unifiedGeometryOrientationsAndAnchoredMotion(GameTestHelper h){
        var matrix=new org.joml.Matrix4f();var transform=new org.joml.Matrix4f();var seen=new HashSet<BlockPos>();
        for(var c:HollowBlueprint.legacy().cells())h.assertTrue(seen.add(new BlockPos(c.x(),c.y(),c.depth())),"No duplicate merged position");
        h.assertTrue(seen.size()==4080&&HollowBlueprint.legacy().pieces().getFirst().size()==56&&HollowBlueprint.legacy().pieces().get(1).size()==202&&HollowBlueprint.legacy().links().size()==24,"Original complete geometry unchanged");
        for(int i=0;i<=720;i++){
            HollowMotion.inner(i/12.0,matrix);
            for(var link:HollowBlueprint.legacy().links()){
                HollowMotion.link(link,matrix,transform);
                h.assertTrue(transform.transformPosition(new org.joml.Vector3f(link.start())).distance(link.start())<0.0001,"Outer corner anchored");
                h.assertTrue(transform.transformPosition(new org.joml.Vector3f(link.end())).distance(matrix.transformPosition(new org.joml.Vector3f(link.end())))<0.0001,"Rod follows octahedron vertex");
            }
        }
        for(var facing:Direction.Plane.HORIZONTAL){
            var be=build(h,facing);h.assertTrue(be.formed(),"Complete unified structure forms in "+facing);
            for(var c:HollowBlueprint.legacy().cells())h.getLevel().setBlock(c.at(be.getBlockPos(),facing),Blocks.AIR.defaultBlockState(),3);
        }
        h.succeed();
    }
    @GameTest(template="hollow_empty",batch="hollow_structure",timeoutTicks=160)
    public static void fourOrientationsProvidersBreakRestoreAndMenu(GameTestHelper h){
        h.assertTrue(HollowBlueprint.legacy().cells().size()==4080&&HollowBlueprint.legacy().pieces().getFirst().size()==56,"Full bottom plate and original ring");
        h.assertTrue(HollowBlueprint.legacy().materials().get(ConstraintCubeRegistration.TIME.get())==2463,"2209 bottom time cubes added");
        h.assertTrue(HollowBlueprint.legacy().materials().get(Blocks.QUARTZ_BLOCK)==38&&HollowBlueprint.legacy().materials().get(ConstraintCubeRegistration.SPACE.get())==1326,"Shell replacement, central quartz retained");
        h.assertTrue(HollowBlueprint.legacy().materials().get(GeometricDeconstructionCubeRegistration.BLOCK.get())==1,"Exactly one front-bottom main controller");
        h.assertTrue(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(HollowBlueprint.legacy().expected(0,24,24)).toString().equals("ae2ts:spatial_crystal_block"),"Suspended centre is a spatial crystal block");
        var player=GameTestPlayers.create(h);
        try{for(var facing:Direction.Plane.HORIZONTAL){
            var be=build(h,facing);var level=h.getLevel();
            h.assertTrue(be.formed(),"Forms in "+facing);
            for(int side:new int[]{-1,1}){
                var provider=be.provider(side);h.assertTrue(HollowStructure.owner(provider)==be,"Both providers belong to controller");
                h.assertTrue(((ConjugatePatternProviderLogic)provider.getLogic()).refreshFactoryMode(),"Normal services suspended");
                h.assertTrue(provider.isVisibleInTerminal(),"Formed inlet remains available for terminal uploads");
            }
            player.setPos(be.getBlockPos().getX()+.5,be.getBlockPos().getY()+.5,be.getBlockPos().getZ()+.5);
            var menu=new HollowMenu(77,player.getInventory(),be);h.assertTrue(menu.stillValid(player)&&menu.value(0)==1,"Live status menu");
            for(int d=1;d<48;d++)for(int x=-23;x<24;x++)
                h.assertTrue(level.getBlockState(new HollowStructure.Cell(x,0,d,Blocks.AIR).at(be.getBlockPos(),facing)).is(ConstraintCubeRegistration.TIME.get()),"Complete 47x47 time floor in every orientation");
            var floor=new HollowStructure.Cell(0,0,24,Blocks.AIR).at(be.getBlockPos(),facing);
            level.destroyBlock(floor,false);
            h.assertFalse(be.formed(),"Missing floor block prevents formation");
            h.assertTrue(menu.value(0)==0&&!be.getUpdateTag(level.registryAccess()).getBoolean("Formed"),"Missing floor stops animation and updates menu");
            level.setBlock(floor,ConstraintCubeRegistration.SPACE.get().defaultBlockState(),3);
            h.assertFalse(be.formed(),"Space cube cannot replace time floor");
            level.setBlock(floor,ConstraintCubeRegistration.TIME.get().defaultBlockState(),3);
            h.assertTrue(be.formed(),"Repair floor restores formation");
            var gap=new HollowStructure.Cell(5,5,5,Blocks.AIR).at(be.getBlockPos(),facing);
            level.setBlock(gap,Blocks.STONE.defaultBlockState(),3);h.assertFalse(be.formed(),"Air cavity obstruction invalidates same tick");
            h.assertFalse(((ConjugatePatternProviderLogic)be.provider(-1).getLogic()).refreshFactoryMode(),"Provider restores when invalid");
            level.setBlock(gap,Blocks.AIR.defaultBlockState(),3);h.assertTrue(be.formed(),"Remove obstacle reforms");
            h.assertTrue(be.visualFormed()&&be.getUpdateTag(level.registryAccess()).getBoolean("Formed"),"Formation enables animation packet");
            long start=be.visualStart();h.assertTrue(start>=0,"Persistent animation origin");
            for(int side:new int[]{-1,1}){
                var absent=be.getBlockPos().relative(facing.getCounterClockWise(),side);
                level.setBlock(absent,Blocks.AIR.defaultBlockState(),3);
                h.assertFalse(be.formed(),"Missing inlet-side frame block prevents formation even with other provider");
                h.assertFalse(be.getUpdateTag(level.registryAccess()).getBoolean("Formed"),"Missing inlet-side block stops animation");
                h.assertTrue(menu.value(0)==0,"Live menu rejects inlet-side gap");
                level.setBlock(absent,ConstraintCubeRegistration.SPACE.get().defaultBlockState(),3);
                h.assertTrue(be.formed()&&HollowStructure.owner(be.provider(-side))==be,"Single inlet forms only with unused side filled");
                level.setBlock(be.getBlockPos().relative(facing.getCounterClockWise(),-side),ConstraintCubeRegistration.SPACE.get().defaultBlockState(),3);
                h.assertFalse(be.formed(),"Zero inlet fails");
                h.assertFalse(be.getUpdateTag(level.registryAccess()).getBoolean("Formed"),"Invalidation disables animation packet");
                for(int restore:new int[]{-1,1})level.setBlock(be.getBlockPos().relative(facing.getCounterClockWise(),restore),ConjugatePatternProviderRegistration.BLOCK.get().defaultBlockState(),3);
            }
            var providerPos=be.provider(-1).getBlockPos();level.setBlock(providerPos,ConjugatePatternProviderRegistration.EXTENDED_BLOCK.get().defaultBlockState(),3);
            h.assertTrue(be.formed(),"Extended supplier accepted");
            level.setBlock(providerPos,ConjugatePatternProviderRegistration.BLOCK.get().defaultBlockState(),3);h.assertTrue(be.formed(),"Ordinary supplier restores");
            for(var c:HollowBlueprint.legacy().cells())level.setBlock(c.at(be.getBlockPos(),facing),Blocks.AIR.defaultBlockState(),3);
            h.assertFalse(menu.stillValid(player),"Removed controller invalidates old UI");
        }}finally{h.getLevel().getServer().getPlayerList().remove(player);}
        h.succeed();
    }
    @GameTest(template="hollow_empty",batch="hollow_single_core",timeoutTicks=160)
    public static void centralCrystalRequiredAndOnlyOneControllerAllowed(GameTestHelper h){
        var be=build(h,Direction.NORTH);var level=h.getLevel();var center=be.getBlockPos().offset(0,24,24);
        var crystal=HollowBlueprint.legacy().expected(0,24,24);var player=GameTestPlayers.create(h);
        try{
            player.setPos(be.getBlockPos().getCenter());player.getAbilities().instabuild=false;
            h.assertTrue(be.formed()&&level.getBlockState(center).is(crystal)&&level.getBlockEntity(center)==null,"Real spatial crystal at centre, no extra controller BE");
            level.setBlock(center,GeometricDeconstructionCubeRegistration.BLOCK.get().defaultBlockState(),3);
            h.assertFalse(be.formed(),"Former second controller invalidates structure");
            player.getInventory().setItem(0,new ItemStack(crystal));
            h.assertFalse(HollowScheduler.build(player,be),"Scheduler does not overwrite old core or its contents");
            h.assertTrue(player.getInventory().getItem(0).getCount()==1&&level.getBlockState(center).is(GeometricDeconstructionCubeRegistration.BLOCK.get()),"Rejected conversion preserves inventory and old block");
            level.setBlock(center,Blocks.AIR.defaultBlockState(),3);
            h.assertTrue(HollowScheduler.build(player,be)&&be.formed()&&player.getInventory().isEmpty(),"One actual spatial crystal consumed to replace removed centre");
            var corner=new HollowStructure.Cell(5,5,5,Blocks.AIR).at(be.getBlockPos(),be.facing());
            level.setBlock(corner,GeometricDeconstructionCubeRegistration.BLOCK.get().defaultBlockState(),3);
            h.assertFalse(be.formed(),"Additional dimension cube elsewhere in cavity rejected");
            level.setBlock(corner,Blocks.AIR.defaultBlockState(),3);h.assertTrue(be.formed(),"Only one designated main core forms");
            var menu=new HollowMenu(19,player.getInventory(),be);h.assertTrue(menu.clickMenuButton(player,HollowMenu.DISMANTLE),"Dismantle updated structure");
            h.assertTrue(level.getBlockState(be.getBlockPos()).is(GeometricDeconstructionCubeRegistration.BLOCK.get())&&level.getBlockState(center).isAir(),"Only front core retained; central crystal dismantled");
            int drops=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(be.getBlockPos()).inflate(80)).stream().filter(e->e.getItem().is(crystal.asItem())).mapToInt(e->e.getItem().getCount()).sum();
            h.assertTrue(drops==1,"Exactly one spatial crystal returned");h.succeed();
        }finally{level.getServer().getPlayerList().remove(player);}
    }
    @GameTest(template="hollow_empty",batch="hollow_scheduler",timeoutTicks=160)
    public static void schedulerHighlightsObstacleAndBuildsWithExactMaterials(GameTestHelper h){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(56,3,29));
        level.setBlock(pos,GeometricDeconstructionCubeRegistration.BLOCK.get().defaultBlockState(),3);
        var be=(HollowBlockEntity)level.getBlockEntity(pos);var player=GameTestPlayers.create(h);
        try{
            // The login handler grants a brain interface. Start the inventory fixture empty.
            player.getInventory().clearContent();
            player.setPos(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5);player.getAbilities().instabuild=true;
            var obstacle=new HollowStructure.Cell(5,5,5,Blocks.AIR).at(pos,Direction.NORTH);level.setBlock(obstacle,Blocks.STONE.defaultBlockState(),3);
            h.assertFalse(HollowScheduler.build(player,be),"Cavity prevents build");
            var channel=(io.netty.channel.embedded.EmbeddedChannel)player.connection.getConnection().channel();channel.runPendingTasks();boolean marked=false;Object packet;
            while((packet=channel.readOutbound())!=null)if(packet instanceof net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket p&&p.payload() instanceof BuildObstructionNetwork.Update u&&u.expectedState()>=0){marked=true;h.assertTrue(u.pos().equals(obstacle),"Correct obstacle highlight");}
            h.assertTrue(marked&&level.getBlockState(obstacle).is(Blocks.STONE),"Real highlight without deleting obstacle");
            level.setBlock(obstacle,Blocks.AIR.defaultBlockState(),3);player.getAbilities().instabuild=false;
            h.assertFalse(HollowScheduler.build(player,be),"No free survival build");
            player.getAbilities().instabuild=true;
            var floorObstruction=new HollowStructure.Cell(0,0,24,Blocks.AIR).at(pos,Direction.NORTH);
            level.setBlock(floorObstruction,Blocks.STONE.defaultBlockState(),3);
            h.assertFalse(HollowScheduler.build(player,be),"Foreign floor block prevents build");
            h.assertTrue(level.getBlockState(floorObstruction).is(Blocks.STONE),"Scheduler never replaces foreign floor blocks");
            level.setBlock(floorObstruction,Blocks.AIR.defaultBlockState(),3);player.getAbilities().instabuild=false;
            // Prebuild everything but one stack of a single material to fit the player inventory.
            int missingCount=64;
            for(var cell:HollowStructure.cells()){
                if(missingCount>0&&cell.block()==ConstraintCubeRegistration.TIME.get()){missingCount--;continue;}
                level.setBlock(cell.at(pos,Direction.NORTH),cell.block().defaultBlockState(),3);
            }
            var missing=new HashMap<net.minecraft.world.level.block.Block,Integer>();
            for(var cell:HollowStructure.cells())if(!level.getBlockState(cell.at(pos,Direction.NORTH)).is(cell.block()))missing.merge(cell.block(),1,Integer::sum);
            for(var entry:missing.entrySet()){
                int n=entry.getValue();
                while(n>0){int take=Math.min(64,n);h.assertTrue(player.getInventory().add(new net.minecraft.world.item.ItemStack(entry.getKey(),take)),"Inventory fits remaining materials");n-=take;}
            }
            h.assertTrue(HollowScheduler.build(player,be)&&be.formed(),"Survival completes the open cube");
            h.assertTrue(player.getInventory().isEmpty(),"Only exact missing materials consumed");
            player.getAbilities().instabuild=true;h.assertTrue(HollowScheduler.build(player,be),"Idempotent rebuild");
            h.succeed();
        }finally{level.getServer().getPlayerList().remove(player);}
    }
    @GameTest(template="hollow_empty",batch="hollow_single_inlet",timeoutTicks=160)
    public static void schedulerPreservesEitherInletAndAnimationRequiresCompleteShell(GameTestHelper h){
        var level=h.getLevel();var pos=h.absolutePos(new BlockPos(56,3,29));var player=GameTestPlayers.create(h);
        try{
            player.setPos(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5);player.getAbilities().instabuild=true;
            for(int side:new int[]{-1,1}){
                level.setBlock(pos,GeometricDeconstructionCubeRegistration.BLOCK.get().defaultBlockState(),3);
                var inlet=pos.relative(Direction.NORTH.getCounterClockWise(),side);
                level.setBlock(inlet,ConjugatePatternProviderRegistration.BLOCK.get().defaultBlockState(),3);
                var be=(HollowBlockEntity)level.getBlockEntity(pos);
                h.assertTrue(HollowScheduler.build(player,be)&&be.formed(),"Scheduler respects existing inlet on either side");
                h.assertTrue(be.provider(side)!=null&&be.provider(-side)==null,"No compulsory second provider");
                h.assertTrue(level.getBlockState(pos.relative(Direction.NORTH.getCounterClockWise(),-side)).is(ConstraintCubeRegistration.SPACE.get()),"Unused inlet keeps frame continuous");
                var visual=be.getUpdateTag(level.registryAccess());h.assertTrue(visual.getBoolean("Formed")&&visual.getLong("VisualStart")>=0,"Animation sync starts on formation");
                var client=new HollowBlockEntity(pos,be.getBlockState());client.handleUpdateTag(visual,level.registryAccess());
                var frame=be.blueprint().pieces().get(1).getFirst();var corner=frame.at(pos,Direction.NORTH);
                level.setBlock(corner,Blocks.QUARTZ_BLOCK.defaultBlockState(),3);
                h.assertFalse(be.formed(),"Old quartz shell no longer valid");
                h.assertFalse(be.getUpdateTag(level.registryAccess()).getBoolean("Formed"),"No animation when shell invalid");
                level.setBlock(corner,frame.block().defaultBlockState(),3);
                h.assertTrue(be.formed(),"Repairing the outermost moving frame restores animation");
                for(var c:HollowStructure.cells())level.setBlock(c.at(pos,Direction.NORTH),Blocks.AIR.defaultBlockState(),3);
            }
            h.succeed();
        }finally{level.getServer().getPlayerList().remove(player);}
    }
    @GameTest(template="hollow_empty",batch="hollow_dismantle",timeoutTicks=160)
    public static void dismantleButtonDropsMembersAndProviderContentsOnly(GameTestHelper h){
        checkDismantle(h, HollowBlueprint.legacy());
    }
    @GameTest(template="hollow_empty",batch="open_cube_dismantle",timeoutTicks=200)
    public static void openCubeDropsBothProvidersAndTheirContentsOnce(GameTestHelper h){
        checkDismantle(h, HollowBlueprint.open());
    }
    private static void checkDismantle(GameTestHelper h, HollowBlueprint plan){
        var be=build(h,Direction.WEST,plan);var level=h.getLevel();var player=GameTestPlayers.create(h);
        try{
            player.getAbilities().instabuild=true;player.setPos(be.getBlockPos().getCenter());
            h.assertTrue(be.formed(),"Forms before dismantling");
            var logic=be.provider(-1).getLogic();
            var pattern=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.IRON_INGOT),1)),List.of(new GenericStack(AEItemKey.of(Items.GOLD_INGOT),1)));
            logic.getPatternInv().setItemDirect(0,pattern.copy());
            logic.getReturnInv().setStack(0,new GenericStack(AEItemKey.of(Items.DIAMOND),7));
            if (plan == HollowBlueprint.open()) {
                var second = be.provider(1).getLogic();
                second.getPatternInv().setItemDirect(0, pattern.copy());
                second.getReturnInv().setStack(0, new GenericStack(AEItemKey.of(Items.EMERALD), 11));
            }
            var foreign=new HollowStructure.Cell(5,5,5,Blocks.AIR).at(be.getBlockPos(),be.facing());
            level.setBlock(foreign,Blocks.STONE.defaultBlockState(),3);
            var menu=new HollowMenu(10,player.getInventory(),be);
            h.assertFalse(menu.clickMenuButton(player,99),"Unknown button rejected");
            h.assertTrue(menu.clickMenuButton(player,HollowMenu.DISMANTLE),"Button also dismantles incomplete structure, including in creative");
            for(var cell:plan.cells()){
                var state=level.getBlockState(cell.at(be.getBlockPos(),be.facing()));
                h.assertTrue(cell.block()==GeometricDeconstructionCubeRegistration.BLOCK.get()?state.is(cell.block()):state.isAir(),"Only dimension cubes retained");
            }
            h.assertTrue(level.getBlockState(foreign).is(Blocks.STONE),"Unrelated cavity block untouched");
            h.assertTrue(menu.stillValid(player)&&menu.value(0)==0&&!be.visualFormed(),"Controller/menu persist, animation stops");
            var bounds=new net.minecraft.world.phys.AABB(be.getBlockPos()).inflate(80);
            var totals=new HashMap<net.minecraft.world.item.Item,Integer>();
            for(var entity:level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,bounds))totals.merge(entity.getItem().getItem(),entity.getItem().getCount(),Integer::sum);
            var expected=new HashMap<>(plan.materials());
            expected.merge(ConstraintCubeRegistration.SPACE.get(),-1,Integer::sum);
            expected.merge(ConjugatePatternProviderRegistration.BLOCK.get(),1,Integer::sum);
            for(var entry:expected.entrySet())if(entry.getKey()!=GeometricDeconstructionCubeRegistration.BLOCK.get())
                h.assertTrue(totals.getOrDefault(entry.getKey().asItem(),0).equals(entry.getValue()),"Exact member drops for "+entry.getKey());
            int providersWithPatterns = plan == HollowBlueprint.open() ? 2 : 1;
            h.assertTrue(totals.getOrDefault(Items.DIAMOND,0)==7
                    &&totals.getOrDefault(pattern.getItem(),0)==providersWithPatterns,"Provider buffers and patterns drop once");
            if (providersWithPatterns == 2) h.assertTrue(totals.getOrDefault(Items.EMERALD,0)==11,"Second return buffer drops once");
            int total=totals.values().stream().mapToInt(Integer::intValue).sum();
            h.assertFalse(menu.clickMenuButton(player,HollowMenu.DISMANTLE),"Repeated click cannot duplicate materials");
            int after=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,bounds).stream().mapToInt(e->e.getItem().getCount()).sum();
            h.assertTrue(total==after,"No duplicate drops");h.succeed();
        }finally{level.getServer().getPlayerList().remove(player);}
    }
    @GameTest(template="hollow_empty",batch="hollow_dismantle_access",timeoutTicks=160)
    public static void dismantleButtonChecksDistanceAndBuildPermission(GameTestHelper h){
        var be=build(h,Direction.SOUTH);var player=GameTestPlayers.create(h);
        try{
            var menu=new HollowMenu(11,player.getInventory(),be);
            player.setPos(be.getBlockPos().getCenter().add(20,0,0));
            h.assertFalse(menu.clickMenuButton(player,HollowMenu.DISMANTLE),"Remote request denied");
            player.setPos(be.getBlockPos().getCenter());player.getAbilities().mayBuild=false;
            h.assertFalse(menu.clickMenuButton(player,HollowMenu.DISMANTLE),"No building permission denied");
            player.getAbilities().mayBuild=true;
            h.assertTrue(be.formed(),"Denied requests change nothing");
            h.assertTrue(menu.clickMenuButton(player,HollowMenu.DISMANTLE),"Survival request drops structure");
            h.assertFalse(be.formed(),"Survival dismantle invalidates");h.succeed();
        }finally{h.getLevel().getServer().getPlayerList().remove(player);}
    }
    @GameTest(template="hollow_empty",batch="hollow_live_updates",timeoutTicks=160)
    public static void realBlockEntityPacketStartsAndStopsAnimation(GameTestHelper h) throws Exception{
        var be=build(h,Direction.NORTH);var level=h.getLevel();
        h.assertTrue(be.formed(),"Server structure forms");
        var client=new HollowBlockEntity(be.getBlockPos(),be.getBlockState());
        var flag=HollowBlockEntity.class.getDeclaredField("clientFormed");flag.setAccessible(true);
        client.onDataPacket(null,be.getUpdatePacket(),level.registryAccess());
        h.assertTrue(flag.getBoolean(client)&&client.visualStart()==be.visualStart(),"Live data packet starts client animation, without chunk reload");
        var corner=new HollowStructure.Cell(24,48,48,Blocks.AIR).at(be.getBlockPos(),be.facing());
        h.assertTrue(level.destroyBlock(corner,false),"Destroy actual shell block");
        var player=GameTestPlayers.create(h);
        try{
            var menu=new HollowMenu(9,player.getInventory(),be);
            h.assertTrue(menu.value(0)==0,"Live menu reports broken structure immediately");
        }finally{level.getServer().getPlayerList().remove(player);}
        client.onDataPacket(null,be.getUpdatePacket(),level.registryAccess());
        h.assertFalse(flag.getBoolean(client),"Live invalidation packet stops animation");
        h.assertTrue(client.visualStart()==-1,"Invalidation clears animation origin");
        level.setBlock(corner,ConstraintCubeRegistration.SPACE.get().defaultBlockState(),3);
        h.assertTrue(be.formed(),"Repair re-forms");
        client.onDataPacket(null,be.getUpdatePacket(),level.registryAccess());
        h.assertTrue(flag.getBoolean(client)&&client.visualStart()>=0,"Repair restarts via same live packet path");
        h.succeed();
    }
    @GameTest(template="hollow_empty",batch="hollow_audit",timeoutTicks=160)
    public static void missedNotificationCannotKeepBrokenShellFormed(GameTestHelper h){
        var be=build(h,Direction.EAST);var level=h.getLevel();
        h.assertTrue(be.formed(),"Initial formation");
        var corner=new HollowStructure.Cell(24,48,48,Blocks.AIR).at(be.getBlockPos(),be.facing());
        // Suppress only our notification registry while making a genuine world edit.
        // No explicit invalidate call: the bounded tick audit must recover by itself.
        HollowInvalidation.remove(be);level.destroyBlock(corner,false);HollowInvalidation.register(be);
        h.runAtTickTime(20,()->{
            h.assertFalse(be.formed(),"Broken shell detected within one second even if mutation notification is missed");
            h.assertFalse(be.getUpdateTag(level.registryAccess()).getBoolean("Formed"),"Fallback also updates animation packet");
            level.setBlock(corner,ConstraintCubeRegistration.SPACE.get().defaultBlockState(),3);
            h.assertTrue(be.formed(),"Repair event restores structure");
            h.succeed();
        });
    }
}
