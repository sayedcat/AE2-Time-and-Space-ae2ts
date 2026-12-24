package org.ae2ts.ae2ts;

import Item.ModItem;

import appeng.api.crafting.*;
import appeng.api.stacks.*;
import appeng.core.definitions.AEBlocks;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.faa.*;
import org.ae2ts.ae2ts.provider.ConjugatePatternProviderRegistration;
import java.util.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class TimeForgeGameTests {
    public static Block block(String id){return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("forbidden_arcanus:"+id));}
    public static TimeForgeHost altar(net.minecraft.server.level.ServerLevel level,BlockPos p,int tier){
        for(int cx=(p.getX()-5)>>4;cx<=(p.getX()+5)>>4;cx++)for(int cz=(p.getZ()-5)>>4;cz<=(p.getZ()+5)>>4;cz++)level.setChunkForced(cx,cz,true);
        level.setBlockAndUpdate(p,Blocks.AIR.defaultBlockState());
        String[] rows={"***PPP***","*PPPAPPP*","*PAPPPAP*","PPPPCPPPP","PAPCACPAP","PPPPCPPPP","*PAPPPAP*","*PPPAPPP*","***PPP***"};
        for(int z=0;z<9;z++)for(int x=0;x<9;x++){
            char c=rows[z].charAt(x);var pos=p.offset(x-4,-1,z-4);level.setBlockAndUpdate(pos,block(c=='A'?"gilded_chiseled_polished_darkstone":c=='C'?"chiseled_arcane_polished_darkstone":"polished_darkstone").defaultBlockState());
            level.setBlockAndUpdate(pos.above(),Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos.above(),c=='A'&&(x!=4||z!=4)?block("darkstone_pedestal").defaultBlockState():Blocks.AIR.defaultBlockState());
        }
        level.setBlockAndUpdate(p,block("hephaestus_forge_tier_"+tier).defaultBlockState());
        TimeForgeAccess.call(level.getBlockState(p).getBlock(),"updateState",level.getBlockState(p),level,p);
        for(var entity:level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(p).inflate(5)))entity.discard();
        return (TimeForgeHost)level.getBlockEntity(p);
    }
    public static ItemStack pattern(net.minecraft.world.level.Level level){
        var raw=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.DIAMOND),1),new GenericStack(AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("forbidden_arcanus:xpetrified_orb"))),3),new GenericStack(AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("forbidden_arcanus:stellarite_piece"))),1)),List.of(new GenericStack(AEItemKey.of(BuiltInRegistries.ITEM.get(ResourceLocation.parse("forbidden_arcanus:eternal_stella"))),1)));
        return TimeForgeAccess.completePattern(level,raw);
    }
    private record Fixture(TimeForgeHost host,IPatternDetails pattern,KeyCounter[] inputs){}
    private static Fixture setup(GameTestHelper h,int id,boolean extended){
        var p=new BlockPos(2000+id*32,120,2000);var host=altar(h.getLevel(),p,3);var player=GameTestPlayers.create(h);
        host.ae2ts$timeForge().infiltrated=true;
        try{host.ae2ts$timeForge().install((extended?ConjugatePatternProviderRegistration.EXTENDED_ITEM:ConjugatePatternProviderRegistration.ITEM).toStack(),player);}finally{player.connection.disconnect(net.minecraft.network.chat.Component.literal("done"));}
        var encoded=pattern(h.getLevel());host.getLogic().getPatternInv().setItemDirect(host.ae2ts$timeForge().capacity()-1,encoded);host.getLogic().updatePatterns();
        var pattern=PatternDetailsHelper.decodePattern(encoded,h.getLevel());h.getLevel().setBlockAndUpdate(p.above(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
        return new Fixture(host,pattern,org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pattern));
    }
    private static boolean present(GameTestHelper h){if(!net.neoforged.fml.ModList.get().isLoaded("forbidden_arcanus")){h.succeed();return false;}return true;}
    public static void compactPedestals(TimeForgeHost host){
        var level=host.getBlockEntity().getLevel();var center=host.getBlockEntity().getBlockPos();
        for(var p:TimeForgeAccess.pedestals(host))level.removeBlock(p.getBlockPos(),false);
        for(int z=-1;z<=1;z++)for(int x=-1;x<=1;x++)if(x!=0||z!=0)level.setBlockAndUpdate(center.offset(x,0,z),block("darkstone_pedestal").defaultBlockState());
    }
    public static long returned(TimeForgeHost host,AEKey key){long count=0;var inv=host.getLogic().getReturnInv();for(int i=0;i<inv.size();i++)if(key.equals(inv.getKey(i)))count+=inv.getAmount(i);return count;}
    @GameTest(template="empty",timeoutTicks=850) public static void nativeRitualActuallyCraftsAndReturns(GameTestHelper h){
        if(!present(h))return;var f=setup(h,1,false);
        h.runAtTickTime(100,()->{
            h.assertTrue(f.host.getActionableNode().isActive(),"Native forge hosts online AE provider");
            var plan=TimeForgeAccess.plan(f.host,f.pattern,f.inputs);h.assertTrue(plan.ready(),"Native ritual match: "+plan.status());
            h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"AE dispatch starts native ritual");
            h.assertTrue(TimeForgeAccess.active(f.host),"Real native magic circle task active");
            h.assertTrue(TimeForgeAccess.pedestals(f.host).stream().filter(p->(boolean)TimeForgeAccess.call(p,"hasStack")).count()==4,"Four actual pedestal ingredients");
            h.assertTrue(Arrays.stream(f.inputs).allMatch(KeyCounter::isEmpty),"Each actual item/essence consumed exactly once");
            h.succeedWhen(()->{h.assertTrue(!TimeForgeAccess.active(f.host)&&!f.host.ae2ts$timeForge().task,"Native ritual completes");h.assertTrue(returned(f.host,f.pattern.getPrimaryOutput().what())==1,"Exactly one native output in return buffer");h.assertTrue(TimeForgeAccess.main(f.host).isEmpty(),"Native main slot returned");});
        });
    }
    @GameTest(template="empty",timeoutTicks=220) public static void missingPedestalsWrongEssenceAndTierDoNotConsume(GameTestHelper h){
        if(!present(h))return;var f=setup(h,2,false);var l=h.getLevel();
        h.runAtTickTime(100,()->{
            for(var p:TimeForgeAccess.pedestals(f.host))l.removeBlock(p.getBlockPos(),false);
            var before=new KeyCounter();for(var c:f.inputs)before.addAll(c);
            h.assertTrue(TimeForgeAccess.plan(f.host,f.pattern,f.inputs).status().equals("missing"),"Missing pedestal diagnostic");
            h.assertTrue(!f.host.getLogic().pushPattern(f.pattern,f.inputs),"No dispatch into missing altar");
            var after=new KeyCounter();for(var c:f.inputs)after.addAll(c);h.assertTrue(before.size()==after.size(),"Rejected dispatch retains input types");for(var e:before)h.assertTrue(after.get(e.getKey())==e.getLongValue(),"Rejected dispatch retains exact input quantity");
            h.assertTrue(TimeForgeAccess.main(f.host).isEmpty()&&!TimeForgeAccess.active(f.host),"No partial machine injection");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=220) public static void fiveNativeTiersUpgradePersistAndDropProvider(GameTestHelper h){
        if(!present(h))return;var f=setup(h,3,true);var host=f.host;var l=h.getLevel();var pos=host.getBlockEntity().getBlockPos();
        h.runAtTickTime(100,()->{
            for(int tier=1;tier<=5;tier++){
                l.setBlockAndUpdate(pos,block("hephaestus_forge_tier_"+tier).withPropertiesOf(l.getBlockState(pos)));
                h.assertTrue(l.getBlockEntity(pos)==host,"Native upgrade retains identical BE tier "+tier);
                h.assertTrue(host.getLogic().getPatternInv().size()==72&&!host.getLogic().getPatternInv().getStackInSlot(71).isEmpty(),"Extended provider and patterns survive tier "+tier);
            }
            var tag=host.getBlockEntity().saveWithFullMetadata(l.registryAccess());
            var loaded=(TimeForgeHost)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(pos,l.getBlockState(pos),tag,l.registryAccess());
            h.assertTrue(loaded.ae2ts$timeForge().infiltrated&&loaded.ae2ts$timeForge().tier()==2,"Full original NBT restores modification");
            h.assertTrue(!loaded.getLogic().getPatternInv().getStackInSlot(71).isEmpty(),"NBT preserves extended last pattern");
            l.destroyBlock(pos,true);var drops=l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new net.minecraft.world.phys.AABB(pos).inflate(3));
            h.assertTrue(drops.stream().mapToInt(e->e.getItem().is(ConjugatePatternProviderRegistration.EXTENDED_ITEM.get())?e.getItem().getCount():0).sum()==1,"Exactly correct embedded provider drops");
            h.assertTrue(drops.stream().anyMatch(e->PatternDetailsHelper.isEncodedPattern(e.getItem())),"Physical encoded pattern drops");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=50) public static void encodingAddsOnlyActualNativeEssenceCosts(GameTestHelper h){
        if(!present(h))return;var encoded=pattern(h.getLevel());var p=PatternDetailsHelper.decodePattern(encoded,h.getLevel());var counts=new KeyCounter();for(var c:org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(p))counts.addAll(c);
        h.assertTrue(counts.get(EssenceKey.BLOOD)==1000&&counts.get(EssenceKey.SOULS)==1&&counts.get(EssenceKey.AUREAL)==82&&counts.get(EssenceKey.EXPERIENCE)==0,"Native recipe essence amounts encoded");
        h.assertTrue(TimeForgeAccess.completePattern(h.getLevel(),encoded).equals(encoded),"Encoding repeated does not double costs");h.succeed();
    }
    @SuppressWarnings({"rawtypes","unchecked"})
    @GameTest(template="empty",timeoutTicks=260) public static void nativeObeliskStillPassivelySuppliesAureal(GameTestHelper h){
        if(!present(h))return;var f=setup(h,4,false);var l=h.getLevel();var p=f.host.getBlockEntity().getBlockPos().offset(0,0,-3);
        l.removeBlock(p,false);
        l.setBlockAndUpdate(p.below(),block("gilded_chiseled_polished_darkstone").defaultBlockState());
        var state=block("arcane_crystal_obelisk").defaultBlockState();var part=(net.minecraft.world.level.block.state.properties.EnumProperty)state.getBlock().getStateDefinition().getProperty("part");
        var active=(net.minecraft.world.level.block.state.properties.BooleanProperty)state.getBlock().getStateDefinition().getProperty("active");
        for(int i=0;i<3;i++){String name=new String[]{"lower","middle","upper"}[i];for(Object v:part.getPossibleValues())if(((net.minecraft.util.StringRepresentable)v).getSerializedName().equals(name))l.setBlock(p.above(i),state.setValue(part,(Enum)v).setValue(active,true),2);}
        h.succeedWhen(()->h.assertTrue(TimeForgeAccess.essence(TimeForgeAccess.call(f.host,"getEssences"),EssenceKey.AUREAL)>0,"Native obelisk supplies the unchanged forge POI"));
    }
    @GameTest(template="empty",timeoutTicks=50) public static void optionalAbsenceAndOrdinaryCraftingStayUnchanged(GameTestHelper h){
        var raw=PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(AEItemKey.of(Items.OAK_LOG),1)),List.of(new GenericStack(AEItemKey.of(Items.OAK_PLANKS),4)));
        h.assertTrue(TimeForgeAccess.completePattern(h.getLevel(),raw)==raw,"Unrelated processing pattern unchanged, also safe without FAA");
        for(int tier=2;tier<=5;tier++){
            var key=ForgeUpgradeKey.of(tier);var stack=new GenericStack(key,1);
            h.assertTrue(GenericStack.readTag(h.getLevel().registryAccess(),GenericStack.writeTag(h.getLevel().registryAccess(),stack)).what()==key,"Upgrade operation NBT singleton "+tier);
            h.assertTrue(key.getPrimaryKey()==key.getPrimaryKey(),"Stable primary key identity for AE matching "+tier);
        }
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=850) public static void realAeCpuOrderCompletesOnlyAfterNativeRitual(GameTestHelper h){
        if(!present(h))return;var f=setup(h,5,false);var l=h.getLevel();var p=f.host.getBlockEntity().getBlockPos();l.setBlockAndUpdate(p.above(2),AEBlocks.CRAFTING_STORAGE_1K.block().defaultBlockState());
        h.runAtTickTime(100,()->{
            var grid=f.host.getActionableNode().getGrid();var stored=new KeyCounter();for(var c:f.inputs)stored.addAll(c);var original=new KeyCounter();original.addAll(stored);
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("Forge test storage");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
                public long extract(AEKey key,long amount,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource source){long take=Math.min(amount,stored.get(key));if(mode==appeng.api.config.Actionable.MODULATE)stored.remove(key,take);return take;}
                public long insert(AEKey key,long amount,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource source){if(mode==appeng.api.config.Actionable.MODULATE)stored.add(key,amount);return amount;}
            }));
            var service=grid.getCraftingService();var cpu=service.getCpus().stream().findFirst().orElseThrow();var output=f.pattern.getPrimaryOutput();
            h.assertTrue(service.getCraftingFor(output.what()).contains(f.pattern),"Forge publishes real AE pattern");
            var plan=new appeng.crafting.CraftingPlan(output,64,false,false,original,new KeyCounter(),new KeyCounter(),Map.of(f.pattern,1L));
            h.assertTrue(service.submitJob(plan,null,cpu,false,appeng.api.networking.security.IActionSource.empty()).successful(),"AE CPU accepts forge order");
            h.succeedWhen(()->{
                h.assertTrue(!cpu.isBusy()&&stored.get(output.what())==1,"AE order finishes only with real native output");
                for(var e:original)h.assertTrue(stored.get(e.getKey())==0,"AE order consumes exact native ingredients and essences");
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=850) public static void fullReturnBufferRetainsOutputAndNativeTaskNbt(GameTestHelper h){
        if(!present(h))return;var f=setup(h,6,true);var state=f.host.ae2ts$timeForge();
        h.runAtTickTime(100,()->{
            var inv=f.host.getLogic().getReturnInv();for(int i=0;i<inv.size();i++)inv.setStack(i,new GenericStack(AEItemKey.of(Items.STONE),64));
            h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Native task starts with full return buffer: online="+f.host.getActionableNode().isActive()+", plan="+TimeForgeAccess.plan(f.host,f.pattern,f.inputs).status());
            var tag=f.host.getBlockEntity().saveWithFullMetadata(h.getLevel().registryAccess());
            var copy=(TimeForgeHost)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(f.host.getBlockEntity().getBlockPos(),f.host.getBlockEntity().getBlockState(),tag,h.getLevel().registryAccess());
            h.assertTrue(copy.ae2ts$timeForge().task,"Full NBT preserves automated task ownership");
            h.runAtTickTime(650,()->{
                h.assertTrue(!TimeForgeAccess.active(f.host)&&state.task&&!TimeForgeAccess.main(f.host).isEmpty(),"Full buffer leaves real output safely in original main slot");
                inv.setStack(0,null);
                h.succeedWhen(()->{h.assertTrue(!state.task&&returned(f.host,f.pattern.getPrimaryOutput().what())==1,"Freed return slot resumes exactly once");});
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=100) public static void scissorsFiveTiersNativeMenuAndSafePatternEditing(GameTestHelper h){
        if(!present(h))return;var l=h.getLevel();var player=GameTestPlayers.create(h);player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        try{
            for(int tier=1;tier<=5;tier++){
                var pos=new BlockPos(2400+tier*24,120,2000);var host=altar(l,pos,tier);player.connection.teleport(pos.getX()+.5,121,pos.getZ()+2.5,180,0);
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,ModItem.MOLECULAR_SCISSORS.toStack());player.setShiftKeyDown(true);interact(player,pos);
                h.assertTrue(host.ae2ts$timeForge().infiltrated&&!host.ae2ts$timeForge().installed(),"Actual scissors transforms tier "+tier);
                if(tier==1){player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.DIAMOND_PICKAXE));var drops=Block.getDrops(l.getBlockState(pos),l,pos,host.getBlockEntity(),player,player.getMainHandItem());h.assertTrue(drops.stream().anyMatch(s->s.is(block("hephaestus_forge_tier_1").asItem())),"Scissors-only stage keeps original correct-tool drop");l.destroyBlock(pos,true,player);continue;}
                player.setShiftKeyDown(false);var stack=ConjugatePatternProviderRegistration.ITEM.toStack(2);player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,stack);interact(player,pos);
                h.assertTrue(stack.getCount()==1&&host.ae2ts$timeForge().installed(),"Embedding consumes exactly one provider tier "+tier);
                interact(player,pos);h.assertTrue(stack.getCount()==1,"Cannot embed twice");player.openMenu((net.minecraft.world.MenuProvider)host);
                var menu=player.containerMenu;h.assertTrue(menu instanceof TimeForgeMenuAccess&&((TimeForgeMenuAccess)menu).ae2ts$forgeTier()==1,"Original native menu retains separate provider entry");
                h.assertTrue(menu.slots.size()==45,"No hidden provider slots in native forge");
                h.assertTrue(menu.clickMenuButton(player,81),"Native entry opens provider menu");menu=player.containerMenu;
                h.assertTrue(menu instanceof TimeForgePatternMenu,"Separate native provider controls");
                host.getLogic().getConfigManager().putSetting(appeng.api.config.Settings.BLOCKING_MODE,appeng.api.config.YesNo.YES);menu.broadcastChanges();
                h.assertTrue(((TimeForgePatternMenu)menu).getBlockingMode()==appeng.api.config.YesNo.YES,"Blocking setting synchronizes");
                player.getInventory().setItem(9,pattern(l));menu.quickMoveStack(player,9);h.assertTrue(player.getInventory().getItem(9).isEmpty()&&!host.getLogic().getPatternInv().getStackInSlot(0).isEmpty(),"Shift insert moves physical pattern exactly once");
                menu.quickMoveStack(player,36);h.assertTrue(host.getLogic().getPatternInv().getStackInSlot(0).isEmpty(),"Shift remove clears real pattern inventory");
                ((TimeForgePatternMenu)menu).returnToNetwork();h.assertTrue(player.containerMenu==menu,"Return network keeps provider menu open");
                h.assertTrue(host.getLogic().getConfigManager().getSetting(appeng.api.config.Settings.BLOCKING_MODE)==appeng.api.config.YesNo.YES,"Controls retain stored blocking setting");player.closeContainer();
            }h.succeed();
        }finally{player.connection.disconnect(net.minecraft.network.chat.Component.literal("done"));}
    }
    private static void putEssences(TimeForgeHost host,int amount){
        var manager=TimeForgeAccess.call(host,"getEssenceManager");
        for(var key:EssenceKey.VALUES)TimeForgeAccess.call(manager,"set"+switch(key.name()){case "blood"->"Blood";case "souls"->"Souls";case "experience"->"Experience";default->"Aureal";},amount);
    }
    private static long balance(TimeForgeHost host,AEKey key){return returned(host,key)+host.getActionableNode().getGrid().getStorageService().getInventory().getAvailableStacks().get(key);}
    @GameTest(template="empty",timeoutTicks=240) public static void returnNetworkActualDiskItemsEssencesAndRelics(GameTestHelper h){
        if(!present(h))return;var f=setup(h,10,false);var host=f.host;var l=h.getLevel();var pos=host.getBlockEntity().getBlockPos();
        l.setBlockAndUpdate(pos.above(2),AEBlocks.DRIVE.block().defaultBlockState());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)l.getBlockEntity(pos.above(2));drive.getInternalInventory().setItemDirect(0,appeng.core.definitions.AEItems.ITEM_CELL_4K.stack());
        h.runAtTickTime(100,()->{
            var relic=new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("forbidden_arcanus:artisan_relic")));
            h.assertTrue(!relic.isEmpty(),"Real native relic present");TimeForgeAccess.call(host,"setStack",0,relic.copy());
            TimeForgeAccess.main(host,new ItemStack(Items.DIAMOND,3));var pedestals=TimeForgeAccess.pedestals(host);
            try{var enumClass=Class.forName("com.stal111.forbidden_arcanus.common.block.pedestal.effect.PedestalEffectTrigger");
                Object place=java.util.Arrays.stream(enumClass.getEnumConstants()).filter(v->v.toString().equals("PLAYER_PLACE_ITEM")).findFirst().orElseThrow();
                TimeForgeAccess.call(pedestals.get(0),"setStack",new ItemStack(Items.EMERALD,7),null,place);
                TimeForgeAccess.call(pedestals.get(1),"setStack",relic.copy(),null,place);
            }catch(ClassNotFoundException e){throw new RuntimeException(e);}
            putEssences(host,37);
            h.assertTrue(TimeForgeAccess.returnToNetwork(host).equals("returned"),"Resources staged into native return buffer");
            h.assertTrue(TimeForgeAccess.main(host).isEmpty(),"Real center cleared after accepted transfer");
            h.assertTrue(((ItemStack)TimeForgeAccess.call(pedestals.get(0),"getStack")).isEmpty(),"Real pedestal cleared");
            h.assertTrue(ItemStack.matches((ItemStack)TimeForgeAccess.call(host,"getStack",0),relic),"Native relic slot unchanged");
            h.assertTrue(ItemStack.matches((ItemStack)TimeForgeAccess.call(pedestals.get(1),"getStack"),relic),"Pedestal relic excluded");
            for(var key:EssenceKey.VALUES)h.assertTrue(TimeForgeAccess.essence(TimeForgeAccess.call(host,"getEssences"),key)==0&&balance(host,key)==37,"Exact essence conservation "+key.name());
            h.assertTrue(TimeForgeAccess.returnToNetwork(host).equals("returned"),"Repeated button harmless");
            h.succeedWhen(()->{
                var contents=host.getActionableNode().getGrid().getStorageService().getInventory().getAvailableStacks();
                h.assertTrue(contents.get(AEItemKey.of(Items.DIAMOND))==3&&contents.get(AEItemKey.of(Items.EMERALD))==7,"Actual AE drive receives center and pedestal items");
                for(var key:EssenceKey.VALUES)h.assertTrue(contents.get(key)==37,"Actual item disk receives "+key.name());
                h.assertTrue(contents.get(AEItemKey.of(relic))==0,"No relic inserted into network");
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=200) public static void returnNetworkPartialBufferOfflineAndNbt(GameTestHelper h){
        if(!present(h))return;var f=setup(h,11,false);var host=f.host;
        h.runAtTickTime(100,()->{
            var inv=host.getLogic().getReturnInv();for(int i=0;i<inv.size();i++)inv.setStack(i,new GenericStack(AEItemKey.of(Items.STONE),64));
            inv.setStack(0,new GenericStack(AEItemKey.of(Items.DIAMOND),62));TimeForgeAccess.main(host,new ItemStack(Items.DIAMOND,5));putEssences(host,17);
            h.assertTrue(TimeForgeAccess.returnToNetwork(host).equals("return_full"),"Partial return reports full buffer");
            h.assertTrue(TimeForgeAccess.main(host).getCount()==3&&returned(host,AEItemKey.of(Items.DIAMOND))==64,"Only accepted two center items removed");
            for(var key:EssenceKey.VALUES)h.assertTrue(TimeForgeAccess.essence(TimeForgeAccess.call(host,"getEssences"),key)==17,"Rejected essence remains in original buffer");
            var tag=host.getBlockEntity().saveWithFullMetadata(h.getLevel().registryAccess());
            var loaded=(TimeForgeHost)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(host.getBlockEntity().getBlockPos(),host.getBlockEntity().getBlockState(),tag,h.getLevel().registryAccess());
            h.assertTrue(TimeForgeAccess.main(loaded).getCount()==3&&returned(loaded,AEItemKey.of(Items.DIAMOND))==64,"Partial transfer NBT preserves both inventories");
            inv.clear();h.assertTrue(TimeForgeAccess.returnToNetwork(host).equals("returned"),"Retry stages remaining resources once");
            h.assertTrue(returned(host,AEItemKey.of(Items.DIAMOND))==3,"Retry exact remaining items");
            TimeForgeAccess.main(host,new ItemStack(Items.EMERALD,4));h.getLevel().setBlockAndUpdate(host.getBlockEntity().getBlockPos().above(),Blocks.AIR.defaultBlockState());
            h.runAfterDelay(30,()->{h.assertTrue(!host.getActionableNode().isActive(),"Real network goes offline after energy removal");
                h.assertTrue(TimeForgeAccess.returnToNetwork(host).equals("offline")&&TimeForgeAccess.main(host).getCount()==4,"Offline click leaves center untouched");h.succeed();});
        });
    }
    @GameTest(template="empty",timeoutTicks=220) public static void returnNetworkActiveRitualUntouched(GameTestHelper h){
        if(!present(h))return;var f=setup(h,12,false);
        h.runAtTickTime(100,()->{
            h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Start native ritual before reclaim");
            var center=TimeForgeAccess.main(f.host).copy();var tags=f.host.getBlockEntity().saveWithFullMetadata(h.getLevel().registryAccess());
            h.assertTrue(TimeForgeAccess.returnToNetwork(f.host).equals("busy"),"Active ritual rejects resource removal");
            h.assertTrue(ItemStack.matches(center,TimeForgeAccess.main(f.host))&&TimeForgeAccess.active(f.host),"Native ritual and center preserved");
            h.assertTrue(tags.getCompound("Ae2tsTimeForge").equals(f.host.getBlockEntity().saveWithFullMetadata(h.getLevel().registryAccess()).getCompound("Ae2tsTimeForge")),"Provider state unchanged");h.succeed();
        });
    }
    public static ItemStack upgradePattern(net.minecraft.world.level.Level level,int target,boolean includeForge){
        var ritual=TimeForgeAccess.rituals(level).stream().filter(r->TimeForgeAccess.upgradeTier(r)==target).findFirst().orElseThrow();
        var counts=new KeyCounter();for(var in:TimeForgeAccess.ingredients(ritual))counts.add(AEItemKey.of(in.getItems()[0]),1);
        if(includeForge)counts.add(AEItemKey.of(block("hephaestus_forge_tier_"+(target-1))),1);
        var inputs=new ArrayList<GenericStack>();for(var e:counts)inputs.add(new GenericStack(e.getKey(),e.getLongValue()));
        return TimeForgeAccess.completePattern(level,PatternDetailsHelper.encodeProcessingPattern(inputs,List.of(new GenericStack(AEItemKey.of(block("hephaestus_forge_tier_"+target)),1))));
    }
    @GameTest(template="empty",timeoutTicks=850) public static void fourRealUpgradeRitualsPreserveProviderAndNeverDropForge(GameTestHelper h){
        if(!present(h))return;var hosts=new ArrayList<TimeForgeHost>();
        var player=GameTestPlayers.create(h);
        for(int target=2;target<=5;target++){
            var pos=new BlockPos(4000+target*32,120,2100);var host=altar(h.getLevel(),pos,target-1);host.ae2ts$timeForge().infiltrated=true;
            host.ae2ts$timeForge().install(ConjugatePatternProviderRegistration.EXTENDED_ITEM.toStack(),player);
            host.getLogic().getPatternInv().setItemDirect(71,upgradePattern(h.getLevel(),target,true));host.getLogic().updatePatterns();
            h.getLevel().setBlockAndUpdate(pos.above(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());hosts.add(host);
        }
        player.connection.disconnect(net.minecraft.network.chat.Component.literal("done"));
        h.runAtTickTime(100,()->{
            for(int n=0;n<hosts.size();n++){
                var host=hosts.get(n);int target=n+2;var pattern=host.getLogic().getAvailablePatterns().getFirst();
                h.assertTrue(pattern.getPrimaryOutput().what()==ForgeUpgradeKey.of(target),"Upgrade is in-place operation, not block item "+target);
                var inputs=org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pattern);for(var c:inputs)for(var e:c)h.assertTrue(TimeForgeAccess.forgeItemTier(e.getKey())==0,"No lower forge consumed");
                h.assertTrue(host.getLogic().pushPattern(pattern,inputs),"Native upgrade ritual starts tier "+target+", online="+host.getActionableNode().isActive()+", plan="+TimeForgeAccess.plan(host,pattern,inputs).status());
                var tag=host.getBlockEntity().saveWithFullMetadata(h.getLevel().registryAccess());h.assertTrue(tag.getCompound("Ae2tsTimeForge").getInt("UpgradeTarget")==target,"Upgrade ownership persisted");
            }
            h.succeedWhen(()->{
                for(int n=0;n<hosts.size();n++){
                    var host=hosts.get(n);int target=n+2;h.assertTrue(TimeForgeAccess.tier(host)==target&&!host.ae2ts$timeForge().task,"Native ritual truly upgrades tier "+target);
                    h.assertTrue(h.getLevel().getBlockEntity(host.getBlockEntity().getBlockPos())==host&&host.ae2ts$timeForge().tier()==2,"Same BE and extended provider retained");
                    h.assertTrue(!host.getLogic().getPatternInv().getStackInSlot(71).isEmpty(),"Last pattern preserved");
                    h.assertTrue(TimeForgeAccess.main(host).isEmpty()&&returned(host,AEItemKey.of(block("hephaestus_forge_tier_"+target)))==0,"No physical forge output");
                    h.assertTrue(!host.getLogic().pushPattern(host.getLogic().getAvailablePatterns().getFirst(),org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(host.getLogic().getAvailablePatterns().getFirst())),"Cannot repeat upgrade at wrong tier");
                }
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=850) public static void realAeCpuUpgradeOrderCompletesInPlace(GameTestHelper h){
        upgradeOrder(h,false);
    }
    @GameTest(template="empty",timeoutTicks=850) public static void realSpacetimeCpuUpgradeOrderCompletesInPlace(GameTestHelper h){
        upgradeOrder(h,true);
    }
    private static void upgradeOrder(GameTestHelper h,boolean spacetime){
        if(!present(h))return;var f=setup(h,spacetime?16:15,false);var host=f.host;var l=h.getLevel();var pos=host.getBlockEntity().getBlockPos();
        if(spacetime)compactPedestals(host);
        l.setBlockAndUpdate(pos,block("hephaestus_forge_tier_1").withPropertiesOf(l.getBlockState(pos)));
        var encoded=upgradePattern(l,2,true);host.getLogic().getPatternInv().setItemDirect(0,encoded);host.getLogic().getPatternInv().setItemDirect(35,ItemStack.EMPTY);host.getLogic().updatePatterns();
        var pattern=PatternDetailsHelper.decodePattern(encoded,l);l.setBlockAndUpdate(pos.above(2),(spacetime?org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration.BLOCK.get():AEBlocks.CRAFTING_STORAGE_1K.block()).defaultBlockState());
        var stored=new KeyCounter();for(var c:org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pattern))stored.addAll(c);var original=new KeyCounter();original.addAll(stored);
        h.runAtTickTime(100,()->{
            var grid=host.getActionableNode().getGrid();grid.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("upgrade storage");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
                public long extract(AEKey k,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource src){long take=Math.min(n,stored.get(k));if(mode==appeng.api.config.Actionable.MODULATE)stored.remove(k,take);return take;}
                public long insert(AEKey k,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource src){if(k instanceof ForgeUpgradeKey)throw new AssertionError("Completion receipt must not reach storage");if(mode==appeng.api.config.Actionable.MODULATE)stored.add(k,n);return n;}
            }));
            var cpu=grid.getCraftingService().getCpus().iterator().next();var plan=new appeng.crafting.CraftingPlan(pattern.getPrimaryOutput(),64,false,false,original,new KeyCounter(),new KeyCounter(),Map.of(pattern,1L));
            h.assertTrue(grid.getCraftingService().submitJob(plan,null,cpu,false,appeng.api.networking.security.IActionSource.empty()).successful(),"CPU accepts in-place upgrade request");
            h.succeedWhen(()->{h.assertTrue(!cpu.isBusy()&&TimeForgeAccess.tier(host)==2,"CPU finishes real native in-place upgrade: busy="+cpu.isBusy()+", tier="+TimeForgeAccess.tier(host)+", task="+host.ae2ts$timeForge().task+", active="+TimeForgeAccess.active(host)+", status="+host.ae2ts$timeForge().status);stored.removeZeros();h.assertTrue(stored.isEmpty(),"Only actual upgrade materials consumed; no forge duplicated");});
        });
    }
    @GameTest(template="empty",timeoutTicks=240) public static void jadeIssueRequiresLiveOrderAndClearsOnCancel(GameTestHelper h){
        if(!present(h))return;var f=setup(h,31,false);var host=f.host;var l=h.getLevel();var pos=host.getBlockEntity().getBlockPos();
        // A tier-3 forge cannot run the tier-1 -> tier-2 upgrade.
        var encoded=upgradePattern(l,2,true);host.getLogic().getPatternInv().clear();host.getLogic().getPatternInv().setItemDirect(0,encoded);host.getLogic().updatePatterns();
        var pattern=host.getLogic().getAvailablePatterns().getFirst();
        l.setBlockAndUpdate(pos.above(2),AEBlocks.CRAFTING_STORAGE_1K.block().defaultBlockState());
        h.runAtTickTime(100,()->{
            h.assertTrue(host.ae2ts$timeForge().status.isEmpty()&&host.ae2ts$timeForge().workIssue().isEmpty(),"Idle invalid stored pattern never creates a Jade error");
            var inputs=org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pattern);
            h.assertTrue(!host.getLogic().pushPattern(pattern,inputs)&&host.ae2ts$timeForge().workIssue().isEmpty(),"Manual rejected call without an order is not a work task");
            var stored=new KeyCounter();for(var c:inputs)stored.addAll(c);
            var grid=host.getActionableNode().getGrid();grid.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("blocked order storage");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
                public long extract(AEKey k,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource src){long take=Math.min(n,stored.get(k));if(mode==appeng.api.config.Actionable.MODULATE)stored.remove(k,take);return take;}
                public long insert(AEKey k,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource src){if(mode==appeng.api.config.Actionable.MODULATE)stored.add(k,n);return n;}
            }));
            var cpu=grid.getCraftingService().getCpus().iterator().next();var plan=new appeng.crafting.CraftingPlan(pattern.getPrimaryOutput(),64,false,false,stored,new KeyCounter(),new KeyCounter(),Map.of(pattern,1L));
            h.assertTrue(grid.getCraftingService().submitJob(plan,null,cpu,false,appeng.api.networking.security.IActionSource.empty()).successful(),"Real blocked CPU order submitted");
        });
        h.runAtTickTime(140,()->{
            h.assertTrue(!host.ae2ts$timeForge().workIssue().isEmpty(),"Real blocked pending task retains diagnostic");
            var cpu=host.getActionableNode().getGrid().getCraftingService().getCpus().iterator().next();cpu.cancelJob();
            h.assertTrue(host.ae2ts$timeForge().workIssue().isEmpty(),"Cancelling the order immediately hides diagnostic");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=2600) public static void actualPlannerChainsOneThroughFive(GameTestHelper h){chainOrder(h,1,5,32,false);}
    @GameTest(template="empty",timeoutTicks=2000) public static void actualPlannerChainsTwoThroughFour(GameTestHelper h){chainOrder(h,2,4,33,false);}
    @GameTest(template="empty",timeoutTicks=1600) public static void actualPlannerChainsThreeThroughFiveWithSpacetimeCpu(GameTestHelper h){chainOrder(h,3,5,34,true);}
    private static void chainOrder(GameTestHelper h,int start,int target,int id,boolean spacetime){
        if(!present(h))return;var f=setup(h,id,true);var host=f.host;var l=h.getLevel();var pos=host.getBlockEntity().getBlockPos();
        l.setBlockAndUpdate(pos,block("hephaestus_forge_tier_"+start).withPropertiesOf(l.getBlockState(pos)));compactPedestals(host);
        host.getLogic().getPatternInv().clear();for(int tier=2;tier<=5;tier++)host.getLogic().getPatternInv().setItemDirect(tier-2,upgradePattern(l,tier,true));host.getLogic().updatePatterns();
        l.setBlockAndUpdate(pos.above(2),(spacetime?org.ae2ts.ae2ts.crafting.spacetime.SpacetimeCraftingRegistration.BLOCK.get():AEBlocks.CRAFTING_STORAGE_64K.block()).defaultBlockState());
        var stored=new KeyCounter();var expected=new KeyCounter();
        for(int tier=start+1;tier<=target;tier++)for(var c:org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(PatternDetailsHelper.decodePattern(upgradePattern(l,tier,true),l)))expected.addAll(c);
        stored.addAll(expected);
        var future=new java.util.concurrent.atomic.AtomicReference<java.util.concurrent.Future<appeng.api.networking.crafting.ICraftingPlan>>();
        var submitted=new boolean[1];var seen=new TreeSet<Integer>();
        h.runAtTickTime(100,()->{
            var grid=host.getActionableNode().getGrid();grid.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("chain ingredients");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
                public long extract(AEKey k,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource src){long take=Math.min(n,stored.get(k));if(mode==appeng.api.config.Actionable.MODULATE)stored.remove(k,take);return take;}
                public long insert(AEKey k,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource src){h.assertTrue(!(k instanceof ForgeUpgradeKey),"No action receipt reaches real storage");if(mode==appeng.api.config.Actionable.MODULATE)stored.add(k,n);return n;}
            }));
        });
        h.runAtTickTime(110,()->{
            var service=host.getActionableNode().getGrid().getCraftingService();
            future.set(service.beginCraftingCalculation(l,()->new appeng.me.helpers.MachineSource(host),ForgeUpgradeKey.of(target),1,appeng.api.networking.crafting.CalculationStrategy.REPORT_MISSING_ITEMS));
            h.succeedWhen(()->{
                try{
                    h.assertTrue(future.get().isDone(),"Actual AE planner finishes chain calculation");var plan=future.get().get();
                    h.assertTrue(!plan.simulation()&&plan.missingItems().isEmpty(),"Actual plan finds all intermediate upgrade costs: missing="+plan.missingItems()+", used="+plan.usedItems()+", stored="+stored+", advertised="+host.getLogic().getAvailablePatterns().stream().map(p->p.getPrimaryOutput()+" "+ForgeUpgradeChain.total(org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(p))).toList());
                    var used=plan.usedItems();for(var e:expected)h.assertTrue(used.get(e.getKey())==e.getLongValue(),"Exact cumulative native cost "+e.getKey());
                    if(!submitted[0]){h.assertTrue(service.submitJob(plan,null,service.getCpus().iterator().next(),false,appeng.api.networking.security.IActionSource.empty()).successful(),"Single actual final-tier order submitted");submitted[0]=true;}
                    seen.add(TimeForgeAccess.tier(host));
                    h.assertTrue(TimeForgeAccess.tier(host)==target&&!host.getLogic().isBusy(),"Chain completes sequentially to target "+target+", current="+TimeForgeAccess.tier(host)+", status="+host.ae2ts$timeForge().status);
                    for(int tier=start;tier<=target;tier++)h.assertTrue(seen.contains(tier),"Every real native stage observed "+tier);
                    h.assertTrue(service.getCpus().stream().noneMatch(appeng.api.networking.crafting.ICraftingCPU::isBusy),"Only final receipt completes original CPU order");
                    stored.removeZeros();h.assertTrue(stored.isEmpty(),"Exact ingredients consumed across all stages");
                    h.assertTrue(l.getBlockEntity(pos)==host&&host.ae2ts$timeForge().tier()==2,"Same BE and extended provider retained");
                    for(int slot=0;slot<4;slot++)h.assertTrue(!host.getLogic().getPatternInv().getStackInSlot(slot).isEmpty(),"All upgrade patterns preserved");
                }catch(java.util.concurrent.ExecutionException|InterruptedException e){throw new RuntimeException(e);}
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=220) public static void missingIntermediatePatternNeverSkipsOrConsumes(GameTestHelper h){
        if(!present(h))return;var f=setup(h,35,false);var host=f.host;var l=h.getLevel();var pos=host.getBlockEntity().getBlockPos();
        l.setBlockAndUpdate(pos,block("hephaestus_forge_tier_1").withPropertiesOf(l.getBlockState(pos)));host.getLogic().getPatternInv().clear();
        for(int tier:new int[]{2,4,5})host.getLogic().getPatternInv().setItemDirect(tier-2,upgradePattern(l,tier,true));host.getLogic().updatePatterns();
        h.runAtTickTime(100,()->{
            var pattern=host.getLogic().getAvailablePatterns().stream().filter(p->p.getPrimaryOutput().what()==ForgeUpgradeKey.of(5)).findFirst().orElseThrow();var inputs=org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pattern);var before=ForgeUpgradeChain.total(inputs);
            h.assertTrue(!host.getLogic().pushPattern(pattern,inputs)&&host.ae2ts$timeForge().status.equals("tier"),"Missing intermediate cannot dispatch final tier");
            var after=ForgeUpgradeChain.total(inputs);for(var e:before)h.assertTrue(after.get(e.getKey())==e.getLongValue(),"Missing intermediate never consumes material");
            h.assertTrue(TimeForgeAccess.tier(host)==1&&!TimeForgeAccess.active(host),"No skipped native upgrade");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=1600) public static void chainSavedReloadedOfflineAndCancelledConservesUnusedMaterials(GameTestHelper h){
        if(!present(h))return;var f=setup(h,36,true);var host=f.host;var l=h.getLevel();var pos=host.getBlockEntity().getBlockPos();
        l.setBlockAndUpdate(pos,block("hephaestus_forge_tier_1").withPropertiesOf(l.getBlockState(pos)));compactPedestals(host);
        host.getLogic().getPatternInv().clear();for(int tier=2;tier<=5;tier++)host.getLogic().getPatternInv().setItemDirect(tier-2,upgradePattern(l,tier,true));host.getLogic().updatePatterns();
        l.setBlockAndUpdate(pos.above(2),AEBlocks.CRAFTING_STORAGE_64K.block().defaultBlockState());
        var expected=new KeyCounter();for(int tier=3;tier<=5;tier++)for(var c:org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(PatternDetailsHelper.decodePattern(upgradePattern(l,tier,true),l)))expected.addAll(c);
        var stored=new KeyCounter();var stage=new int[1];var changedAt=new long[1];
        h.runAtTickTime(100,()->{
            var grid=host.getActionableNode().getGrid();var pattern=host.getLogic().getAvailablePatterns().stream().filter(p->p.getPrimaryOutput().what()==ForgeUpgradeKey.of(5)).findFirst().orElseThrow();
            for(var c:org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pattern))stored.addAll(c);
            grid.getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("cancel chain storage");}
                public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
                public long extract(AEKey k,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource src){long take=Math.min(n,stored.get(k));if(mode==appeng.api.config.Actionable.MODULATE)stored.remove(k,take);return take;}
                public long insert(AEKey k,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource src){if(mode==appeng.api.config.Actionable.MODULATE)stored.add(k,n);return n;}
            }));
            var plan=new appeng.crafting.CraftingPlan(pattern.getPrimaryOutput(),256,false,false,stored,new KeyCounter(),new KeyCounter(),Map.of(pattern,1L));
            var owner=grid.getCraftingService().getCpus().iterator().next();
            h.assertTrue(grid.getCraftingService().submitJob(plan,null,owner,false,appeng.api.networking.security.IActionSource.empty()).successful(),"Actual cancellation chain order accepted");
            h.succeedWhen(()->{
                if(stage[0]==0){
                    h.assertTrue(TimeForgeAccess.active(host),"First native upgrade in progress");
                    var tag=host.getBlockEntity().saveWithFullMetadata(l.registryAccess());var data=tag.getCompound("Ae2tsTimeForge");
                    h.assertTrue(data.getInt("ChainTarget")==5&&data.getList("ChainSteps",10).size()==3&&data.hasUUID("ChainOwner"),"Final target, pending recipes and owner persisted");
                    var restored=(TimeForgeHost)net.minecraft.world.level.block.entity.BlockEntity.loadStatic(pos,l.getBlockState(pos),tag,l.registryAccess());
                    var copied=new net.minecraft.nbt.CompoundTag();restored.ae2ts$timeForge().write(copied,l.registryAccess());
                    var savedMaterials=new KeyCounter();for(var entry:copied.getCompound("Ae2tsTimeForge").getList("ChainMaterials",10)){var stack=GenericStack.readTag(l.registryAccess(),(net.minecraft.nbt.CompoundTag)entry);savedMaterials.add(stack.what(),stack.amount());}
                    h.assertTrue(savedMaterials.size()==expected.size(),"Reload preserves material types");for(var e:expected)h.assertTrue(savedMaterials.get(e.getKey())==e.getLongValue(),"Unused materials survive full original BE NBT reload");
                    h.assertTrue(copied.getCompound("Ae2tsTimeForge").getList("ChainSteps",10).size()==3,"Reload decodes every pending native recipe");
                    l.removeBlock(pos.above(),false);changedAt[0]=l.getGameTime();stage[0]=1;
                }
                if(stage[0]==1){
                    h.assertTrue(l.getGameTime()-changedAt[0]>=40,"Wait for real offline node");h.assertTrue(!host.getActionableNode().isActive(),"Disconnected source pauses chain");
                    // The CPU is in the disconnected energy-cell column, so cancel the saved actual job through its grid.
                    owner.cancelJob();
                    l.setBlockAndUpdate(pos.above(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());stage[0]=2;
                }
                if(stage[0]==2){
                    h.assertTrue(host.getActionableNode().isActive(),"Reconnected forge online");
                    host.getActionableNode().getGrid().getStorageService().addGlobalStorageProvider(m->m.mount(new appeng.api.storage.MEStorage(){
                        public net.minecraft.network.chat.Component getDescription(){return net.minecraft.network.chat.Component.literal("reconnected cancellation storage");}
                        public void getAvailableStacks(KeyCounter out){out.addAll(stored);}
                        public long insert(AEKey k,long n,appeng.api.config.Actionable mode,appeng.api.networking.security.IActionSource src){if(mode==appeng.api.config.Actionable.MODULATE)stored.add(k,n);return n;}
                    }));stage[0]=3;
                }
                h.assertTrue(stage[0]==3&&!host.getLogic().isBusy(),"Cancelled chain finishes only already-started native stage and returns rest");
                h.assertTrue(TimeForgeAccess.tier(host)==2,"Cancellation prevents stages three through five");
                for(var e:expected)h.assertTrue(stored.get(e.getKey())+returned(host,e.getKey())==e.getLongValue(),"All unspent materials conserved after cancel "+e.getKey());
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=850) public static void altarEdgePedestalsActuallyCraftAndReturn(GameTestHelper h){
        if(!present(h))return;var f=setup(h,18,false);var host=f.host;var level=h.getLevel();var center=host.getBlockEntity().getBlockPos();
        for(var p:TimeForgeAccess.pedestals(host))level.removeBlock(p.getBlockPos(),false);
        var positions=List.of(center.offset(-1,0,-4),center.offset(1,0,-4),center.offset(-4,0,0),center.offset(0,0,4));
        for(var pos:positions)level.setBlockAndUpdate(pos,block("darkstone_pedestal").defaultBlockState());
        h.runAtTickTime(100,()->{
            h.assertTrue(TimeForgeAccess.pedestals(host).size()==4,"Nonstandard edge positions recognized across native altar footprint");
            h.assertTrue(host.getLogic().pushPattern(f.pattern,f.inputs),"Edge pedestal layout starts actual native ritual");
            for(var pos:positions)h.assertTrue((boolean)TimeForgeAccess.call(level.getBlockEntity(pos),"hasStack"),"Real edge pedestal receives ingredient");
            h.succeedWhen(()->{
                h.assertTrue(!TimeForgeAccess.active(host)&&!host.ae2ts$timeForge().task&&returned(host,f.pattern.getPrimaryOutput().what())==1,"Edge layout completes native ritual and returns real output");
                for(var pos:positions)h.assertTrue(!(boolean)TimeForgeAccess.call(level.getBlockEntity(pos),"hasStack"),"Native finish clears nonstandard edge pedestal");
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=200) public static void wholeAltarReturnExcludesCornersOutsideAndOtherHeights(GameTestHelper h){
        if(!present(h))return;var f=setup(h,19,false);var host=f.host;var level=h.getLevel();var center=host.getBlockEntity().getBlockPos();
        for(var p:TimeForgeAccess.pedestals(host))level.removeBlock(p.getBlockPos(),false);
        var inside=List.of(center.offset(1,0,0),center.offset(0,0,-4),center.offset(-3,0,-3));
        var outside=List.of(center.offset(4,0,4),center.offset(5,0,0),center.offset(2,1,0),center.offset(2,-1,0));
        for(var pos:inside)level.setBlockAndUpdate(pos,block("darkstone_pedestal").defaultBlockState());
        for(var pos:outside)level.setBlockAndUpdate(pos,block("darkstone_pedestal").defaultBlockState());
        for(var pos:inside)((TimeForgePedestal)level.getBlockEntity(pos)).ae2ts$stageStack(new ItemStack(Items.DIAMOND,2));
        for(var pos:outside)((TimeForgePedestal)level.getBlockEntity(pos)).ae2ts$stageStack(new ItemStack(Items.EMERALD,3));
        h.runAtTickTime(100,()->{
            h.assertTrue(TimeForgeAccess.pedestals(host).size()==inside.size(),"Only matching height and shaped altar footprint recognized");
            h.assertTrue(TimeForgeAccess.returnToNetwork(host).equals("returned"),"Whole-altar resources reclaimed through existing button");
            h.assertTrue(returned(host,AEItemKey.of(Items.DIAMOND))==6,"All nonstandard pedestal quantities conserved");
            for(var pos:inside)h.assertTrue(!(boolean)TimeForgeAccess.call(level.getBlockEntity(pos),"hasStack"),"Recognized pedestal reclaimed");
            for(var pos:outside)h.assertTrue(((ItemStack)TimeForgeAccess.call(level.getBlockEntity(pos),"getStack")).getCount()==3,"Outside pedestal untouched");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=200) public static void compactMissingAndOccupiedPedestalsDoNotConsume(GameTestHelper h){
        if(!present(h))return;var f=setup(h,20,false);var host=f.host;compactPedestals(host);
        h.runAtTickTime(100,()->{
            var counts=new KeyCounter();for(var c:f.inputs)counts.addAll(c);
            h.assertTrue(TimeForgeAccess.pedestals(host).size()==8,"Eight neighboring screenshot pedestals recognized");
            for(var p:List.copyOf(TimeForgeAccess.pedestals(host)).subList(0,5))h.getLevel().removeBlock(p.getBlockPos(),false);
            h.assertTrue(TimeForgeAccess.plan(host,f.pattern,f.inputs).status().equals("missing")&&!host.getLogic().pushPattern(f.pattern,f.inputs),"Compact layout still requires enough real pedestals");
            compactPedestals(host);var occupied=TimeForgeAccess.pedestals(host).getFirst();((TimeForgePedestal)occupied).ae2ts$stageStack(new ItemStack(Items.EMERALD,3));
            h.assertTrue(TimeForgeAccess.plan(host,f.pattern,f.inputs).status().equals("busy")&&!host.getLogic().pushPattern(f.pattern,f.inputs),"Occupied arbitrary pedestal is never overwritten");
            var after=new KeyCounter();for(var c:f.inputs)after.addAll(c);for(var e:counts)h.assertTrue(after.get(e.getKey())==e.getLongValue(),"Rejected compact dispatch preserves input quantities");
            h.assertTrue(((ItemStack)TimeForgeAccess.call(occupied,"getStack")).getCount()==3,"Occupied stack retained");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=200) public static void rejectedDispatchIsSilentAndConservesEveryInput(GameTestHelper h){
        if(!present(h))return;var f=setup(h,17,false);var host=f.host;
        h.runAtTickTime(100,()->{
            var plan=TimeForgeAccess.plan(host,f.pattern,f.inputs);h.assertTrue(plan.ready(),"Ready altar before transaction rejection");
            var counts=new KeyCounter();for(var c:f.inputs)counts.addAll(c);
            var before=TimeForgeAccess.call(host,"getEssences");var sounds=new java.util.concurrent.atomic.AtomicInteger();
            java.util.function.Consumer<net.neoforged.neoforge.event.PlayLevelSoundEvent.AtPosition> listener=e->{
                if(e.getLevel()==h.getLevel()&&e.getPosition().distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(host.getBlockEntity().getBlockPos()))<32&&e.getSound().value().getLocation().toString().equals("forbidden_arcanus:block.pedestal.interact"))sounds.incrementAndGet();
            };
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(listener);
            try{
                var rejected=new TimeForgeAccess.Plan("",new Object(),plan.items(),plan.pedestals(),plan.supplied());
                for(int n=0;n<20;n++)h.assertTrue(!TimeForgeAccess.dispatch(host,rejected,f.inputs),"Rejected native ritual stays pending");
                h.assertTrue(sounds.get()==0,"Repeated rejected transactions emit no pedestal sound");
                h.assertTrue(TimeForgeAccess.main(host).isEmpty()&&TimeForgeAccess.pedestals(host).stream().noneMatch(p->(boolean)TimeForgeAccess.call(p,"hasStack")),"Rollback leaves all real altar slots empty");
                h.assertTrue(before.equals(TimeForgeAccess.call(host,"getEssences")),"Rollback restores four native essence balances");
                var after=new KeyCounter();for(var c:f.inputs)after.addAll(c);for(var e:counts)h.assertTrue(after.get(e.getKey())==e.getLongValue(),"Rollback preserves exact AE inputs");
                var p=plan.pedestals().getFirst();var trigger=java.util.Arrays.stream(Class.forName("com.stal111.forbidden_arcanus.common.block.pedestal.effect.PedestalEffectTrigger").getEnumConstants()).filter(v->v.toString().equals("PLAYER_PLACE_ITEM")).findFirst().orElseThrow();
                TimeForgeAccess.call(p,"setStack",new ItemStack(Items.DIAMOND),null,trigger);
                h.assertTrue(sounds.get()==1,"Ordinary pedestal interaction sound remains native");
                TimeForgeAccess.call(p,"setStack",ItemStack.EMPTY,null,trigger);sounds.set(0);
                h.assertTrue(host.getLogic().pushPattern(f.pattern,f.inputs)&&TimeForgeAccess.active(host),"Valid dispatch still starts after repeated rollback");
                h.assertTrue(sounds.get()==0,"Accepted automatic transfer does not spam eight interaction sounds");h.succeed();
            }catch(ClassNotFoundException e){throw new RuntimeException(e);}finally{net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(listener);}
        });
    }
    @GameTest(template="empty",timeoutTicks=50) @SuppressWarnings({"rawtypes","unchecked"}) public static void liveJsRecipesReplaceRegistryIncludingRemoval(GameTestHelper h){
        if(!present(h))return;
        if(net.neoforged.fml.ModList.get().isLoaded("forbidden_arcanus_js")){
            var type=BuiltInRegistries.RECIPE_TYPE.get(ResourceLocation.parse("forbidden_arcanus:ritual"));
            var live=(List<net.minecraft.world.item.crafting.RecipeHolder<?>>)(List)h.getLevel().getRecipeManager().getAllRecipesFor((net.minecraft.world.item.crafting.RecipeType)type);
            var found=TimeForgeAccess.rituals(h.getLevel());h.assertTrue(!found.isEmpty()&&found.size()==live.size(),"JS live recipe count exactly matches active manager source");
            for(int i=0;i<live.size();i++)h.assertTrue(found.get(i)==live.get(i).value(),"Recipe identity is active JS instance");
        }
        h.succeed();
    }
    private static org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity forgeTimeSupplier(GameTestHelper h,TimeForgeHost forge,int tier,boolean collect){
        var level=h.getLevel();var pos=forge.getBlockEntity().getBlockPos().above(2);
        level.setBlockAndUpdate(pos,org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.SURPASS_BLOCK.get().defaultBlockState());
        level.setBlockAndUpdate(pos.above(),AEBlocks.DRIVE.block().defaultBlockState());
        var drive=(appeng.blockentity.storage.DriveBlockEntity)level.getBlockEntity(pos.above());drive.getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_256K.toStack());
        var supplier=(org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity)level.getBlockEntity(pos);
        for(int i=0;i<4;i++){var stack=new GenericStack(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,2_000_000);supplier.getConfig().setStack(i,stack);supplier.getStorage().setStack(i,stack);}
        var links=supplier.vectorConnections();
        for(int i=0;i<5&&links.inputMode()!=(collect?org.ae2ts.ae2ts.vector.VectorResourceMode.TIME:org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT);i++)links.cycleMode(false);
        for(int i=0;i<5&&links.outputMode()!=(collect?org.ae2ts.ae2ts.vector.VectorResourceMode.REJECT:org.ae2ts.ae2ts.vector.VectorResourceMode.TIME);i++)links.cycleMode(true);
        h.assertTrue(links.setAccelerationTier(tier),"Selected forge acceleration tier configured");
        links.connect(links.reserve(Direction.DOWN),forge.getBlockEntity().getBlockPos(),Direction.UP);return supplier;
    }
    private static void nativeForgeTick(TimeForgeHost host){
        var be=host.getBlockEntity();
            try{be.getClass().getMethod("serverTick",net.minecraft.world.level.Level.class,BlockPos.class,net.minecraft.world.level.block.state.BlockState.class,be.getClass()).invoke(null,be.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
            catch(ReflectiveOperationException e){throw new RuntimeException(e);}
    }
    private static void tickForge(TimeForgeHost host){
        org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.tick(host.getBlockEntity(),()->nativeForgeTick(host));
    }
    @GameTest(template="empty",timeoutTicks=350) public static void acceleratedForgeKeepsWorldMaintenanceOnNaturalCadence(GameTestHelper h){
        if(!present(h))return;var f=setup(h,37,false);var host=f.host;var level=h.getLevel();var pos=host.getBlockEntity().getBlockPos();var supplier=forgeTimeSupplier(h,host,3,false);var stage=new int[1];var started=new long[1];
        h.runAtTickTime(100,()->h.succeedWhen(()->{
            if(stage[0]==0){
                h.assertTrue(level.getGameTime()%80==0,"Wait for actual native structure-maintenance world tick");
                var inv=supplier.timeLogic().grid().getStorageService().getInventory();var source=supplier.timeLogic().source();var key=org.ae2ts.ae2ts.substance.TimeKey.INSTANCE;
                inv.insert(key,2_000_000,appeng.api.config.Actionable.MODULATE,source);var before=inv.extract(key,Long.MAX_VALUE,appeng.api.config.Actionable.SIMULATE,source);var extras=new int[1];
                org.ae2ts.ae2ts.vector.work.WorkTimeAcceleration.tick(host.getBlockEntity(),()->nativeForgeTick(host),()->{
                    if(extras[0]++==0)level.setBlock(pos.below(),Blocks.AIR.defaultBlockState(),2);
                    nativeForgeTick(host);
                });
                h.assertTrue(extras[0]==1023,"All 1023 real extra native ticks preserved");
                h.assertTrue(inv.extract(key,Long.MAX_VALUE,appeng.api.config.Actionable.SIMULATE,source)==before-400_000,"Idle native execution still costs full 400 B");
                var activated=(net.minecraft.world.level.block.state.properties.BooleanProperty)level.getBlockState(pos).getBlock().getStateDefinition().getProperty("activated");
                h.assertTrue(level.getBlockState(pos).getValue(activated),"Extra ticks do not repeat expensive world-time structure search");started[0]=level.getGameTime();stage[0]=1;
            }
            h.assertTrue(level.getGameTime()>started[0],"Wait for subsequent natural maintenance");
            var activated=(net.minecraft.world.level.block.state.properties.BooleanProperty)level.getBlockState(pos).getBlock().getStateDefinition().getProperty("activated");
            h.assertTrue(!level.getBlockState(pos).getValue(activated),"Next native cadence still validates real missing altar");
        }));
    }
    private static int forgeCounter(TimeForgeHost host){return org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters.number(org.ae2ts.ae2ts.vector.work.OptionalWorkAdapters.field(TimeForgeAccess.manager(host),"activeRitualData"),"counter",0);}
    @GameTest(template="empty",timeoutTicks=220) public static void forgeFourPaidMultipliersIdleAndRealCompletion(GameTestHelper h){
        if(!present(h))return;var fixtures=new ArrayList<Fixture>();var suppliers=new ArrayList<org.ae2ts.ae2ts.meinterface.TimeTechInterfaceBlockEntity>();
        for(int tier=0;tier<4;tier++){var f=setup(h,21+tier,false);fixtures.add(f);suppliers.add(forgeTimeSupplier(h,f.host,tier,false));}
        h.runAtTickTime(100,()->{
            for(int tier=0;tier<4;tier++){
                var f=fixtures.get(tier);var s=suppliers.get(tier);var inv=s.timeLogic().grid().getStorageService().getInventory();var source=s.timeLogic().source();var key=org.ae2ts.ae2ts.substance.TimeKey.INSTANCE;
                h.assertTrue(inv.insert(key,10_000_000,appeng.api.config.Actionable.MODULATE,source)==10_000_000,"Fund actual time disk");
                // Generic output pays for native execution; idle ticks are tested separately.
                h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Start actual native ritual before paid acceleration");
                tickForge(f.host);
                h.assertTrue(inv.extract(key,Long.MAX_VALUE,appeng.api.config.Actionable.SIMULATE,source)==10_000_000-(50_000L<<tier),"Exactly one 50/100/200/400 B payment per tier");
                if(tier<2)h.assertTrue(forgeCounter(f.host)==(128<<tier),"Exact native ritual counter multiplier "+tier);
                else h.assertTrue(!TimeForgeAccess.active(f.host)&&returned(f.host,f.pattern.getPrimaryOutput().what())==1,"Accelerated native completion returns exactly one real output "+tier);
                long balance=inv.extract(key,Long.MAX_VALUE,appeng.api.config.Actionable.SIMULATE,source);int counter=forgeCounter(f.host);tickForge(f.host);
                h.assertTrue(inv.extract(key,Long.MAX_VALUE,appeng.api.config.Actionable.SIMULATE,source)==balance,"Same world tick cannot charge twice");
                if(tier<2)h.assertTrue(forgeCounter(f.host)==counter+1,"Repeated call keeps single ordinary progress only");
            }h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=220) public static void forgeTimeShortageAndActualBoundTickerUpgrade(GameTestHelper h){
        if(!present(h))return;var f=setup(h,25,false);var s=forgeTimeSupplier(h,f.host,0,false);var level=h.getLevel();var pos=f.host.getBlockEntity().getBlockPos();
        level.setBlockAndUpdate(pos,block("hephaestus_forge_tier_1").withPropertiesOf(level.getBlockState(pos)));compactPedestals(f.host);
        f.host.getLogic().getPatternInv().clear();f.host.getLogic().getPatternInv().setItemDirect(0,upgradePattern(level,2,true));f.host.getLogic().updatePatterns();
        h.runAtTickTime(100,()->{
            var inv=s.timeLogic().grid().getStorageService().getInventory();var key=org.ae2ts.ae2ts.substance.TimeKey.INSTANCE;var source=s.timeLogic().source();inv.insert(key,49_999,appeng.api.config.Actionable.MODULATE,source);
            var pattern=f.host.getLogic().getAvailablePatterns().getFirst();h.assertTrue(f.host.getLogic().pushPattern(pattern,org.ae2ts.ae2ts.compat.create.CreateCrafterAccess.templateInputs(pattern)),"Native upgrade starts");tickForge(f.host);
            h.assertTrue(forgeCounter(f.host)==1&&inv.extract(key,Long.MAX_VALUE,appeng.api.config.Actionable.SIMULATE,source)==49_999,"Shortage retains normal speed and exact time balance");
            inv.insert(key,1_000_000,appeng.api.config.Actionable.MODULATE,source);
            h.runAfterDelay(5,()->{h.assertTrue(TimeForgeAccess.tier(f.host)==2&&!TimeForgeAccess.active(f.host)&&!f.host.ae2ts$timeForge().task,"Real world bound ticker completes paid upgrade in five ticks");h.assertTrue(!f.host.getLogic().getPatternInv().getStackInSlot(0).isEmpty(),"Accelerated in-place upgrade retains provider configuration");h.succeed();});
        });
    }
    @GameTest(template="empty",timeoutTicks=850) public static void forgeNaturalWorkCollectionExcludesIdle(GameTestHelper h){
        if(!present(h))return;var f=setup(h,26,false);var s=forgeTimeSupplier(h,f.host,0,true);
        h.runAtTickTime(100,()->{
            h.assertTrue(org.ae2ts.ae2ts.vector.work.WorkTimeCollection.watched(f.host.getBlockEntity()),"Forge work subscription live");tickForge(f.host);
            h.assertTrue(s.getReturnInventory().isEmpty(),"Idle forge produces no collected time");
            h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Natural ritual starts for collection");
            h.succeedWhen(()->{h.assertTrue(!f.host.ae2ts$timeForge().task&&returned(f.host,f.pattern.getPrimaryOutput().what())==1,"Natural ritual really completed");
                var inv=s.timeLogic().grid().getStorageService().getInventory();long total=inv.extract(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,Long.MAX_VALUE,appeng.api.config.Actionable.SIMULATE,s.timeLogic().source());
                for(int i=0;i<s.getReturnInventory().size();i++)if(s.getReturnInventory().getKey(i)==org.ae2ts.ae2ts.substance.TimeKey.INSTANCE)total+=s.getReturnInventory().getAmount(i);
                h.assertTrue(total==501*500L,"Exact native 501 executed progress ticks including completion, no idle minting: "+total);
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=220) public static void forgeAdjacentPartAcceleratesActualRitual(GameTestHelper h){
        if(!present(h))return;var f=setup(h,27,false);var l=h.getLevel();var pos=f.host.getBlockEntity().getBlockPos();
        l.removeBlock(pos.above(),false);
        appeng.api.parts.PartHelper.setPart(l,pos.above(),null,null,appeng.core.definitions.AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
        var part=appeng.api.parts.PartHelper.setPart(l,pos.above(),Direction.DOWN,null,org.ae2ts.ae2ts.meinterface.TimeTechInterfaceRegistration.TIME_PART.get());
        l.setBlockAndUpdate(pos.east(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
        l.setBlockAndUpdate(pos.above(2),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState());
        l.setBlockAndUpdate(pos.above(3),AEBlocks.DRIVE.block().defaultBlockState());
        ((appeng.blockentity.storage.DriveBlockEntity)l.getBlockEntity(pos.above(3))).getInternalInventory().setItemDirect(0,ModItem.TIME_STORAGE_CELL_256K.toStack());
        for(int i=0;i<5&&part.resourceMode(false)!=org.ae2ts.ae2ts.vector.VectorResourceMode.ITEMS;i++)part.cycleMode(false);
        for(int i=0;i<5&&part.resourceMode(true)!=org.ae2ts.ae2ts.vector.VectorResourceMode.TIME;i++)part.cycleMode(true);
        for(int i=0;i<8;i++)part.getConfig().setStack(i,new GenericStack(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,6250));
        h.runAtTickTime(100,()->{
            var inv=part.timeLogic().grid().getStorageService().getInventory();inv.insert(org.ae2ts.ae2ts.substance.TimeKey.INSTANCE,1_000_000,appeng.api.config.Actionable.MODULATE,part.timeLogic().source());
            h.assertTrue(part.timeAccelerationTier(pos)==0,"Adjacent part watches forge and enables 128x");
            h.assertTrue(f.host.getLogic().pushPattern(f.pattern,f.inputs),"Adjacent-part native ritual starts");
            h.runAfterDelay(5,()->{h.assertTrue(!f.host.ae2ts$timeForge().task&&!TimeForgeAccess.active(f.host),"Real adjacent part completes ritual within five ticks");
                var key=f.pattern.getPrimaryOutput().what();h.assertTrue(returned(f.host,key)+inv.getAvailableStacks().get(key)==1,"Adjacent acceleration yields one actual native output");h.succeed();});
        });
    }
    private static void interact(net.minecraft.server.level.ServerPlayer player,BlockPos pos){
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player,net.minecraft.world.InteractionHand.MAIN_HAND,pos,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),Direction.SOUTH,pos,false)));
    }
}

