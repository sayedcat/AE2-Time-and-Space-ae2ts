package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.core.definitions.AEBlocks;
import appeng.menu.locator.MenuLocators;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.ae2ts.ae2ts.meinterface.*;
import org.ae2ts.ae2ts.substance.*;
import org.ae2ts.ae2ts.vector.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VectorModeGameTests {
    private static final BlockPos POS=new BlockPos(2,1,1);
    private static final AEKey[] KEYS={TimeKey.INSTANCE,AEItemKey.of(Items.IRON_INGOT),AEFluidKey.of(Fluids.WATER)};
    private static TimeTechInterfaceBlock block(int variant) {
        return switch(variant){case 0->TimeTechInterfaceRegistration.TIME_BLOCK.get();case 1->TimeTechInterfaceRegistration.CATCHUP_BLOCK.get();default->TimeTechInterfaceRegistration.SURPASS_BLOCK.get();};
    }
    private static void setMode(VectorConnections links,boolean output,VectorResourceMode desired) {
        for(int i=0;i<4;i++) {
            if((output?links.outputMode():links.inputMode())==desired
                    &&(output?links.outputEnabled():links.inputEnabled())==(desired!=VectorResourceMode.REJECT))return;
            links.cycleMode(output);
        }
        if((output?links.outputMode():links.inputMode())!=desired)throw new AssertionError("Mode cycle failed");
    }
    private static void fill(TimeTechInterfaceBlockEntity host) {
        for(int i=0;i<3;i++){
            host.getConfig().setStack(i,new GenericStack(KEYS[i],1000));
            host.getStorage().setStack(i,new GenericStack(KEYS[i],1000));
        }
    }
    @GameTest(template="empty",timeoutTicks=180) public static void timeMultipleLinksIgnoreToolbarExceptReject(GameTestHelper h){multipleToolbar(h,0);}
    @GameTest(template="empty",timeoutTicks=180) public static void catchupMultipleLinksIgnoreToolbarExceptReject(GameTestHelper h){multipleToolbar(h,1);}
    @GameTest(template="empty",timeoutTicks=180) public static void surpassMultipleLinksIgnoreToolbarExceptReject(GameTestHelper h){multipleToolbar(h,2);}
    private static void multipleToolbar(GameTestHelper h,int variant){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(POS,block(variant));
        h.setBlock(4,1,1,Blocks.CHEST);h.setBlock(4,1,3,Blocks.CHEST);
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(POS);var links=host.vectorConnections();
        var a=(ChestBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
        var b=(ChestBlockEntity)h.getBlockEntity(new BlockPos(4,1,3));
        links.connect(links.reserve(Direction.EAST),a.getBlockPos(),Direction.UP);
        int pending=links.reserve(Direction.WEST);
        setMode(links,false,VectorResourceMode.TIME);
        h.assertTrue(links.settings(1).input()==VectorResourceMode.TIME,"Pending port does not count as a second connection");
        links.connect(pending,b.getBlockPos(),Direction.UP);
        var legacy=new net.minecraft.nbt.CompoundTag();links.save(legacy);
        for(var entry:legacy.getCompound("Ae2tsVector").getList("Ports",10))((net.minecraft.nbt.CompoundTag)entry).remove("Settings");
        var oldCopy=new VectorConnections(host);oldCopy.load(legacy);oldCopy.cycleMode(false);
        h.assertTrue(oldCopy.settings(1).input()==VectorResourceMode.TIME&&oldCopy.settings(2).input()==VectorResourceMode.TIME,"Legacy multiple connections freeze their inherited modes on load");
        links.cyclePortMode(1,false); // A items, B time
        var first=links.settings(1);var second=links.settings(2);
        links.cycleMode(false); // toolbar time -> items, no row changes
        links.cycleMode(true); // toolbar both -> reject, resets output only
        links.cycleMode(true); // reject -> time, must not re-enable rows
        h.assertTrue(links.settings(1).input()==first.input()&&links.settings(2).input()==second.input()
                &&links.settings(1).output()==VectorResourceMode.REJECT&&!links.settings(2).outputEnabled(),"Multiple rows ignore ordinary toolbar modes, reject resets only chosen direction");
        links.cyclePortMode(2,true); // individually enable B output time
        links.cycleMode(false); // items -> both, preserves individual modes
        links.cycleMode(false); // both -> reject, resets input only
        for(int number=1;number<=2;number++)h.assertTrue(links.settings(number).input()==VectorResourceMode.REJECT&&!links.settings(number).inputEnabled(),"Reject reaches every connected row");
        h.assertTrue(links.settings(2).output()==VectorResourceMode.TIME&&links.settings(2).outputEnabled(),"Input reject preserves individually configured output");
        links.cycleMode(false); // reject -> time, no automatic resume
        h.runAtTickTime(80,()->{
            a.setItem(0,new net.minecraft.world.item.ItemStack(Items.GOLD_INGOT,7));
            b.setItem(0,new net.minecraft.world.item.ItemStack(Items.GOLD_INGOT,9));
            host.getReturnInventory().clear();links.tick();
            h.assertTrue(a.getItem(0).getCount()==7&&b.getItem(0).getCount()==9&&host.getReturnInventory().isEmpty(),"Global rejection actually stops both targets after ordinary toolbar change");
            links.cyclePortMode(1,false);links.cyclePortMode(1,false); // reject -> time -> items
            links.tick();
            h.assertTrue(a.isEmpty()&&b.getItem(0).getCount()==9&&host.getReturnInventory().getAmount(0)==7,"Only individually re-enabled target resumes real extraction");
            var saved=new net.minecraft.nbt.CompoundTag();links.save(saved);var clone=new VectorConnections(host);clone.load(saved);
            h.assertTrue(clone.settings(1).equals(links.settings(1))&&clone.settings(2).equals(links.settings(2)),"Rejected and re-enabled rows persist independently");
            var wire=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
            try{links.write(wire);clone.read(wire);h.assertTrue(clone.settings(1).equals(links.settings(1))&&clone.settings(2).equals(links.settings(2))&&wire.readableBytes()==0,"Independent rows synchronize");}finally{wire.release();}
            links.disconnect(2);links.cycleMode(false); // time -> items, single remaining row follows toolbar
            h.assertTrue(links.settings(1).input()==VectorResourceMode.ITEMS,"Remaining single connection follows toolbar again");
            h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=180) public static void timeRejectStopsAndResumes(GameTestHelper h){reject(h,0);}
    @GameTest(template="empty",timeoutTicks=180) public static void catchupRejectStopsAndResumes(GameTestHelper h){reject(h,1);}
    @GameTest(template="empty",timeoutTicks=180) public static void surpassRejectStopsAndResumes(GameTestHelper h){reject(h,2);}
    private static void reject(GameTestHelper h,int variant){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(POS,block(variant));h.setBlock(4,1,1,Blocks.CHEST);
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(POS);var links=host.vectorConnections();
        var chest=(ChestBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
        links.connect(links.reserve(Direction.EAST),chest.getBlockPos(),Direction.WEST);
        setMode(links,false,VectorResourceMode.REJECT);setMode(links,true,VectorResourceMode.REJECT);
        h.runAtTickTime(80,()->{
            h.assertTrue(host.getMainNode().isActive(),"Reject tested on live powered interface");
            fill(host);chest.setItem(0,new net.minecraft.world.item.ItemStack(Items.GOLD_INGOT,17));
            // Direct transfer entry points must also reject ordinary item capabilities.
            VectorTransfer.pull(host,links.get(1),0,VectorResourceMode.REJECT);
            VectorTransfer.push(host,links.get(1),0,VectorResourceMode.REJECT);
            var saved=new net.minecraft.nbt.CompoundTag();links.save(saved);
            saved.getCompound("Ae2tsVector").putBoolean("InputEnabled",true);
            saved.getCompound("Ae2tsVector").putBoolean("OutputEnabled",true);
            var clone=new VectorConnections(host);clone.load(saved);
            h.assertTrue(!clone.inputEnabled()&&!clone.outputEnabled()&&clone.get(1).connected(),"Saved reject cannot enable transfer or remove links");
            h.runAfterDelay(22,()->{
                h.assertTrue(chest.getItem(0).getCount()==17&&host.getReturnInventory().isEmpty(),"Double reject stops input across output periods");
                for(int i=0;i<3;i++)h.assertTrue(host.getStorage().getAmount(i)==1000,"Double reject preserves all source resources");
                setMode(links,false,VectorResourceMode.ITEMS);
                h.assertTrue(!links.outputEnabled(),"Input resume leaves output rejected");
                h.runAfterDelay(3,()->{
                    h.assertTrue(chest.isEmpty()&&host.getReturnInventory().getAmount(0)==17,"Input resumes through original connection");
                    setMode(links,false,VectorResourceMode.REJECT);setMode(links,true,VectorResourceMode.ITEMS);
                    h.runAfterDelay(12,()->{
                        long iron=0;for(int slot=0;slot<chest.getContainerSize();slot++)if(chest.getItem(slot).is(Items.IRON_INGOT))iron+=chest.getItem(slot).getCount();
                        h.assertTrue(iron>0&&iron+host.getStorage().getAmount(1)==1000,"Output resumes with conserved stock");
                        h.assertTrue(!links.inputEnabled()&&host.getReturnInventory().getAmount(0)==17,"Output resume leaves input rejected and returned items intact");
                        h.assertTrue(host.getStorage().getAmount(0)==1000&&host.getStorage().getAmount(2)==1000&&links.get(1).connected(),"Other resources and port survive reject and resume");
                        h.succeed();
                    });
                });
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=140) public static void timeConnectionManagerDisconnect(GameTestHelper h){disconnect(h,0);}
    @GameTest(template="empty",timeoutTicks=140) public static void catchupConnectionManagerDisconnect(GameTestHelper h){disconnect(h,1);}
    @GameTest(template="empty",timeoutTicks=140) public static void surpassConnectionManagerDisconnect(GameTestHelper h){disconnect(h,2);}
    private static void disconnect(GameTestHelper h,int variant){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(POS,block(variant));h.setBlock(4,1,1,Blocks.CHEST);
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(POS);var links=host.vectorConnections();
        var chest=(ChestBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
        for(var face:Direction.values())links.connect(links.reserve(face),chest.getBlockPos(),face);
        h.runAtTickTime(80,()->{
            var player=GameTestPlayers.create(h);
            try{
                player.setPos(host.getBlockPos().getX()+.5,host.getBlockPos().getY()+.5,host.getBlockPos().getZ()+.5);
                host.openMenu(player,MenuLocators.forBlockEntity(host));var menu=(TimeTechInterfaceMenu)player.containerMenu;
                menu.disconnectVector(1);h.assertTrue(links.get(1).connected(),"Closed manager rejects disconnection");
                menu.setVectorView(true);
                h.assertTrue(menu.vectorPageCount==2&&com.google.gson.JsonParser.parseString(menu.vectorPageData).getAsJsonArray().size()==4,"Manager pages actual connections");
                menu.setVectorPage(1);h.assertTrue(com.google.gson.JsonParser.parseString(menu.vectorPageData).getAsJsonArray().get(0).getAsJsonObject().get("number").getAsInt()==5,"Second page has stable port numbers");
                player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);menu.disconnectVector(1);
                h.assertTrue(links.get(1).connected(),"Adventure cannot disconnect");player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
                menu.disconnectVector(1);menu.disconnectVector(1);menu.disconnectVector(-1);menu.disconnectVector(Integer.MAX_VALUE);
                h.assertTrue(!links.get(1).connected()&&links.get(2).number()==2&&links.get(2).connected()&&links.lines().size()==5,"Exact link removed, no renumber or duplicate action");
                for(int i=2;i<=6;i++)menu.disconnectVector(i);
                h.assertTrue(menu.vectorPage==0&&menu.vectorPageCount==1&&menu.vectorPageData.equals("[]")&&links.lines().isEmpty(),"Last page collapses to empty state and lines disappear");
                var clone=new VectorConnections(host);var saved=new net.minecraft.nbt.CompoundTag();links.save(saved);clone.load(saved);
                h.assertTrue(clone.ports().size()==6&&clone.lines().isEmpty(),"Disconnection persists without compacting numbers");
                h.assertTrue(links.reserve(Direction.UP)==7,"New port does not reuse another identity");
                chest.setItem(0,new net.minecraft.world.item.ItemStack(Items.IRON_INGOT,13));
                menu.setVectorView(false);player.closeContainer();h.getLevel().getServer().getPlayerList().remove(player);
                h.runAfterDelay(12,()->{h.assertTrue(chest.getItem(0).getCount()==13,"Disconnected targets stop transferring");h.succeed();});
            }catch(Throwable error){h.getLevel().getServer().getPlayerList().remove(player);throw error;}
        });
    }
    @GameTest(template="empty")
    public static void independentModesPersistSyncAndAllowEveryCombination(GameTestHelper h) {
        h.setBlock(POS,block(0));
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(POS);
        var links=host.vectorConnections();
        for(boolean clickingOutput:new boolean[]{false,true})for(var in:VectorResourceMode.values())for(var out:VectorResourceMode.values()){
            var root=new net.minecraft.nbt.CompoundTag();var data=new net.minecraft.nbt.CompoundTag();
            data.putInt("InputMode",in.ordinal());data.putInt("OutputMode",out.ordinal());
            data.putBoolean("InputEnabled",!clickingOutput);data.putBoolean("OutputEnabled",clickingOutput);
            root.put("Ae2tsVector",data);links.load(root);
            // Enabling either direction must leave the other mode and active flag untouched.
            boolean clicked=!clickingOutput;links.cycleMode(clicked);
            var chosen=clicked?out.next():in.next();var previous=clicked?in:out;
            h.assertTrue((clicked?links.outputEnabled():links.inputEnabled())==(chosen!=VectorResourceMode.REJECT)&&(clicked?links.outputMode():links.inputMode())==chosen,"Clicked mode controls only its direction, reject disables it");
            for(var key:KEYS){
                boolean actual=(clicked?links.inputEnabled():links.outputEnabled())&&(clicked?links.inputMode():links.outputMode()).accepts(key);
                h.assertTrue(actual==previous.accepts(key),"Other direction retains every selected resource");
            }
            var saved=new net.minecraft.nbt.CompoundTag();links.save(saved);
            var clone=new VectorConnections(host);clone.load(saved);
            h.assertTrue(clone.inputEnabled()==links.inputEnabled()&&clone.outputEnabled()==links.outputEnabled()
                    &&clone.inputMode()==links.inputMode()&&clone.outputMode()==links.outputMode(),"Both flags and modes persist");
            var wire=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),h.getLevel().registryAccess());
            try{
                links.write(wire);clone.read(wire);
                h.assertTrue(clone.inputEnabled()==links.inputEnabled()&&clone.outputEnabled()==links.outputEnabled()
                        &&clone.inputMode()==links.inputMode()&&clone.outputMode()==links.outputMode()&&wire.readableBytes()==0,"Both flags and modes synchronize");
            }finally{wire.release();}
        }
        for(boolean output:new boolean[]{false,true}){
            var root=new net.minecraft.nbt.CompoundTag();var data=new net.minecraft.nbt.CompoundTag();data.putBoolean("Output",output);root.put("Ae2tsVector",data);
            links.load(root);h.assertTrue(links.outputEnabled()==output&&links.inputEnabled()!=output,"Legacy single-direction save migrates unchanged");
        }
        var root=new net.minecraft.nbt.CompoundTag();var data=new net.minecraft.nbt.CompoundTag();
        data.putBoolean("InputEnabled",true);data.putBoolean("OutputEnabled",true);data.putInt("InputMode",2);data.putInt("OutputMode",0);root.put("Ae2tsVector",data);
        links.load(root);h.assertTrue(links.inputEnabled()&&links.outputEnabled()&&links.inputMode()==VectorResourceMode.BOTH&&links.outputMode()==VectorResourceMode.TIME,"Overlapping resource modes survive load unchanged");
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=200,batch="vectorIsolated0") public static void timeInputTimeOutputItems(GameTestHelper h){coexist(h,0,true);}
    @GameTest(template="empty",timeoutTicks=200,batch="vectorIsolated1") public static void catchupInputTimeOutputItems(GameTestHelper h){coexist(h,1,true);}
    @GameTest(template="empty",timeoutTicks=200,batch="vectorIsolated2") public static void surpassInputTimeOutputItems(GameTestHelper h){coexist(h,2,true);}
    @GameTest(template="empty",timeoutTicks=200,batch="vectorIsolated3") public static void timeInputItemsOutputTime(GameTestHelper h){coexist(h,0,false);}
    @GameTest(template="empty",timeoutTicks=200,batch="vectorIsolated4") public static void catchupInputItemsOutputTime(GameTestHelper h){coexist(h,1,false);}
    @GameTest(template="empty",timeoutTicks=200,batch="vectorIsolated5") public static void surpassInputItemsOutputTime(GameTestHelper h){coexist(h,2,false);}
    private static void coexist(GameTestHelper h,int variant,boolean inputTime){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(POS,block(variant));h.setBlock(4,1,1,block(0));
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(POS);
        var target=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
        var links=host.vectorConnections();links.connect(links.reserve(Direction.EAST),target.getBlockPos(),Direction.WEST);
        setMode(links,false,inputTime?VectorResourceMode.TIME:VectorResourceMode.ITEMS);setMode(links,true,inputTime?VectorResourceMode.ITEMS:VectorResourceMode.TIME);
        h.assertTrue(links.inputEnabled()&&links.outputEnabled(),"Complementary directions both enabled");
        h.runAtTickTime(80,()->{
            h.assertTrue(host.getMainNode().isActive(),"Real source node active");
            // Keep the destination a passive real inventory: its own AE balancing must not move
            // stock while this test asserts vector transfers between two fixed balances.
            target.getMainNode().destroy();
            int delay=1+(int)Math.floorMod(-h.getLevel().getGameTime(),10);
            h.runAfterDelay(delay,()->{
                for(int i=0;i<KEYS.length;i++){
                    boolean pulling=links.inputMode().accepts(KEYS[i]);
                    host.getConfig().setStack(i,new GenericStack(KEYS[i],1000));host.getStorage().setStack(i,new GenericStack(KEYS[i],pulling?777:1000));
                    target.getConfig().setStack(i,new GenericStack(KEYS[i],1000));target.getStorage().setStack(i,new GenericStack(KEYS[i],pulling?1000:0));
                }
                // Check capability conservation atomically: native AE restocking between
                // ticks can legitimately move these balances. tenTicks() covers scheduling.
                VectorTransfer.pull(host,links.get(1),0,links.inputMode());
                VectorTransfer.push(host,links.get(1),0,links.outputMode());
                    for(int i=0;i<KEYS.length;i++){
                        long returned=0;for(int slot=0;slot<9;slot++)if(KEYS[i].equals(host.getReturnInventory().getKey(slot)))returned+=host.getReturnInventory().getAmount(slot);
                        long targetReturned=0;for(int slot=0;slot<9;slot++)if(KEYS[i].equals(target.getReturnInventory().getKey(slot)))targetReturned+=target.getReturnInventory().getAmount(slot);
                        boolean pulling=links.inputMode().accepts(KEYS[i]);
                        if (i==0 && !pulling) {
                            h.assertTrue(host.getStorage().getAmount(i)==1000&&target.getStorage().getAmount(i)+targetReturned==0&&returned==0,"Time output accelerates working machines; passive inventory receives no time");
                            continue;
                        }
                        h.assertTrue(host.getStorage().getAmount(i)==(pulling?777:0)&&target.getStorage().getAmount(i)+targetReturned==(pulling?0:1000)&&returned==(pulling?1000:0),"Real dual-direction conservation key="+KEYS[i]+" host="+host.getStorage().getAmount(i)+" target="+target.getStorage().getAmount(i)+" targetReturned="+targetReturned+" returned="+returned);
                    }
                    h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=200) public static void timeMachineInputAndOutputSlots(GameTestHelper h){machine(h,0);}
    @GameTest(template="empty",timeoutTicks=200) public static void catchupMachineInputAndOutputSlots(GameTestHelper h){machine(h,1);}
    @GameTest(template="empty",timeoutTicks=200) public static void surpassMachineInputAndOutputSlots(GameTestHelper h){machine(h,2);}
    private static void machine(GameTestHelper h,int variant){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(POS,block(variant));
        var machinePos=new BlockPos(4,1,1);
        h.setBlock(machinePos,org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.BLOCK.get());
        var machine=(org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity)h.getBlockEntity(machinePos);
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(POS);var links=host.vectorConnections();
        machine.toggleOutputSide(4); // Real machine top face exposes input insertion and output extraction.
        links.connect(links.reserve(Direction.EAST),machine.getBlockPos(),Direction.UP);
        setMode(links,false,VectorResourceMode.ITEMS); // Input items
        setMode(links,true,VectorResourceMode.BOTH); // Output time and items
        h.assertTrue(links.inputEnabled()&&links.outputEnabled()&&links.inputMode()==VectorResourceMode.ITEMS&&links.outputMode()==VectorResourceMode.BOTH,"Requested combination remains enabled");
        h.runAtTickTime(80,()->{
            h.assertTrue(host.getMainNode().isActive(),"Actual interface online");
            host.getConfig().setStack(0,new GenericStack(KEYS[1],1000));host.getStorage().setStack(0,new GenericStack(KEYS[1],1000));
            host.getConfig().setStack(1,new GenericStack(TimeKey.INSTANCE,1000));host.getStorage().setStack(1,new GenericStack(TimeKey.INSTANCE,1000));
            machine.inventory().setStackInSlot(1,new net.minecraft.world.item.ItemStack(Items.GOLD_INGOT,17));
            h.runAfterDelay(22,()->{
                h.assertTrue(machine.inventory().getStackInSlot(0).is(Items.IRON_INGOT)&&machine.inventory().getStackInSlot(0).getCount()>0,"Stock delivered to actual input slot and never extracted back");
                h.assertTrue(machine.inventory().getStackInSlot(1).isEmpty(),"Actual output slot extracted");
                long gold=0,iron=0;for(int i=0;i<9;i++){
                    var key=host.getReturnInventory().getKey(i);if(AEItemKey.of(Items.GOLD_INGOT).equals(key))gold+=host.getReturnInventory().getAmount(i);
                    if(KEYS[1].equals(key))iron+=host.getReturnInventory().getAmount(i);
                }
                h.assertTrue(gold==17&&iron==0,"Only finished output returned, input stock not stolen");
                long machineIron=0;
                for(int input=0;input<6;input++)if(machine.inventory().getStackInSlot(org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity.inputSlot(input)).is(Items.IRON_INGOT))machineIron+=machine.inventory().getStackInSlot(org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity.inputSlot(input)).getCount();
                h.assertTrue(host.getStorage().getAmount(0)+machineIron==1000,"Raw input conserved across all six engraver inputs");
                h.assertTrue(host.getStorage().getAmount(1)==1000,"Machine without time capability does not consume offered time");
                // Removing the machine's selected output face must block extraction immediately.
                machine.toggleOutputSide(4);machine.inventory().setStackInSlot(1,new net.minecraft.world.item.ItemStack(Items.GOLD_INGOT,5));
                h.runAfterDelay(3,()->{h.assertTrue(machine.inventory().getStackInSlot(1).getCount()==5,"Machine output face permission remains enforced");h.succeed();});
            });
        });
    }
    @GameTest(template="empty")
    public static void allResourcesRespectAllModesAndActualDestinationSpace(GameTestHelper h) {
        h.setBlock(POS,block(0));h.setBlock(4,1,1,block(1));
        var source=(TimeTechInterfaceBlockEntity)h.getBlockEntity(POS);
        var target=(TimeTechInterfaceBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
        for(var mode:VectorResourceMode.values()) {
            fill(source);var buffer=new TimeInterfaceReturnInventory(()->{});
            VectorTransfer.pullGeneric(source.getStorage(),buffer,0,mode);
            for(int i=0;i<3;i++)h.assertTrue(source.getStorage().getAmount(i)==(mode.accepts(KEYS[i])?0:1000),"Input filtering "+mode+" key="+i);
            long n=0;for(int i=0;i<9;i++)n+=buffer.getAmount(i);
            h.assertTrue(n==(mode==VectorResourceMode.REJECT?0:mode==VectorResourceMode.TIME?1000:mode==VectorResourceMode.ITEMS?2000:3000),"Non-time includes fluid");
            fill(source);fill(target);target.getStorage().clear();
            VectorTransfer.pushGeneric(source.getStorage(),target.getStorage(),mode);
            for(int i=0;i<3;i++){
                h.assertTrue(target.getStorage().getAmount(i)==(mode.accepts(KEYS[i])?1000:0),"Output filtering "+mode+" key="+i);
                h.assertTrue(source.getStorage().getAmount(i)+target.getStorage().getAmount(i)==1000,"Conserved output");
            }
        }
        fill(source);var tank=new FluidTank(321);
        VectorTransfer.pushFluids(source.getStorage(),tank,VectorResourceMode.TIME);
        h.assertTrue(tank.isEmpty(),"Time-only output excludes fluids");
        VectorTransfer.pushFluids(source.getStorage(),tank,VectorResourceMode.ITEMS);
        h.assertTrue(tank.getFluidAmount()==321&&source.getStorage().getAmount(2)==679,"Fluid output honors partial capacity");
        var buffer=new TimeInterfaceReturnInventory(()->{});VectorTransfer.pullFluids(tank,buffer,0);
        h.assertTrue(tank.isEmpty()&&buffer.getKey(0).equals(KEYS[2])&&buffer.getAmount(0)==321,"Real fluid handler inputs non-time resource");
        var time=new TimeStorage(257,()->{});VectorTransfer.pushTime(source.getStorage(),time);
        h.assertTrue(time.amount()==257&&source.getStorage().getAmount(0)==743,"Dedicated time output honors partial capacity");
        fill(source);var items=new ItemStackHandler(512);
        for(int i=0;i<511;i++)items.setStackInSlot(i,new net.minecraft.world.item.ItemStack(Items.GOLD_INGOT,64));
        for(int scan=0;scan<8;scan++)VectorTransfer.pushItems(source.getStorage(),items,VectorResourceMode.ITEMS,scan);
        h.assertTrue(items.getStackInSlot(511).is(Items.IRON_INGOT)&&items.getStackInSlot(511).getCount()==64,"Output scans reach slots after first64");
        h.assertTrue(source.getStorage().getAmount(1)==936,"Only accepted item amount consumed");
        h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=220) public static void timeMenuSwitchesActualDirection(GameTestHelper h){menu(h,0);}
    @GameTest(template="empty",timeoutTicks=220) public static void catchupMenuSwitchesActualDirection(GameTestHelper h){menu(h,1);}
    @GameTest(template="empty",timeoutTicks=220) public static void surpassMenuSwitchesActualDirection(GameTestHelper h){menu(h,2);}
    private static void menu(GameTestHelper h,int variant){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(POS,block(variant));h.setBlock(4,1,1,Blocks.CHEST);
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(POS);
        var chest=(ChestBlockEntity)h.getBlockEntity(new BlockPos(4,1,1));
        host.vectorConnections().connect(host.vectorConnections().reserve(Direction.EAST),chest.getBlockPos(),Direction.WEST);
        h.runAtTickTime(80,()->{
            var player=GameTestPlayers.create(h);
            try{
                player.setPos(host.getBlockPos().getX()+.5,host.getBlockPos().getY()+.5,host.getBlockPos().getZ()+.5);
                host.openMenu(player,MenuLocators.forBlockEntity(host));
                var menu=(TimeTechInterfaceMenu)player.containerMenu;menu.broadcastChanges();
                h.assertTrue(menu.vectorInputMode==2&&menu.vectorOutputMode==2&&menu.vectorInput&&!menu.vectorOutput,"Default both/input");
                for(int i:new int[]{3,0,1,2}){menu.cycleVectorMode(false);h.assertTrue(menu.vectorInputMode==i&&menu.vectorInput==(i!=3)&&!menu.vectorOutput,"Input cycles reject/time/items/both independently");}
                menu.cycleVectorMode(true);h.assertTrue(menu.vectorOutputMode==1&&menu.vectorOutput&&menu.vectorInput,"Output items leaves input active");
                menu.cycleVectorMode(true);
                h.assertTrue(menu.vectorOutputMode==3&&!menu.vectorOutput&&menu.vectorInput&&menu.vectorInputMode==2,"Output reject leaves input both unchanged");
                menu.cycleVectorMode(true);
                h.assertTrue(menu.vectorOutputMode==1&&menu.vectorInput&&menu.vectorInputMode==2,"Output items leaves input both enabled");
                menu.cycleVectorMode(false); // Input reject excludes this chest while item output is tested.
                menu.cycleVectorMode(false); // Input time.
                fill(host);
                h.runAfterDelay(11,()->{
                    int received=0;for(int i=0;i<chest.getContainerSize();i++)if(chest.getItem(i).is(Items.IRON_INGOT))received+=chest.getItem(i).getCount();
                    h.assertTrue(received>0 && received+host.getStorage().getAmount(1)==1000,
                            "Real ticker outputs conserved stock to rotating chest slots");
                    h.assertTrue(host.getReturnInventory().isEmpty(),"Output is not pulled back into return slots");
                    h.assertTrue(host.getStorage().getAmount(0)==1000&&host.getStorage().getAmount(2)==1000,"Item output preserves time and fluids chest cannot receive");
                    host.getConfig().setStack(0,new GenericStack(TimeKey.INSTANCE,50000));menu.setVectorView(true);menu.changeVectorPort("1:2:0");h.assertTrue(host.vectorConnections().settings(1).output()==VectorResourceMode.BOTH,"Multiplier enables time independently");menu.setVectorView(false);
                    var tag=host.saveWithFullMetadata(h.getLevel().registryAccess());
                    var clone=new TimeTechInterfaceBlockEntity(host.getBlockPos(),host.getBlockState());clone.setLevel(h.getLevel());
                    try{
                        clone.loadWithComponents(tag,h.getLevel().registryAccess());
                        h.assertTrue(clone.vectorConnections().output()&&clone.vectorConnections().settings(1).output()==VectorResourceMode.BOTH,"Direction and modes persist");
                        tag.getCompound("Ae2tsVector").remove("InputMode");tag.getCompound("Ae2tsVector").remove("OutputMode");tag.getCompound("Ae2tsVector").remove("Output");
                        tag.getCompound("Ae2tsVector").remove("InputEnabled");tag.getCompound("Ae2tsVector").remove("OutputEnabled");
                        clone.loadWithComponents(tag,h.getLevel().registryAccess());
                        h.assertTrue(!clone.vectorConnections().output()&&clone.vectorConnections().inputMode()==VectorResourceMode.BOTH,"Old saves retain input/both");
                    }finally{clone.setRemoved();}
                    menu.cycleVectorMode(false);
                    h.assertTrue(menu.vectorInputMode==1&&menu.vectorInput&&menu.vectorOutput&&menu.vectorOutputMode==1,"Input items coexists with independent item output");
                    player.closeContainer();h.getLevel().getServer().getPlayerList().remove(player);h.succeed();
                });
            }catch(Throwable error){h.getLevel().getServer().getPlayerList().remove(player);throw error;}
        });
    }

    @GameTest(template="empty",timeoutTicks=200) public static void timeTenTickMultipleFaces(GameTestHelper h){tenTicks(h,0);}
    @GameTest(template="empty",timeoutTicks=200) public static void catchupTenTickMultipleFaces(GameTestHelper h){tenTicks(h,1);}
    @GameTest(template="empty",timeoutTicks=200) public static void surpassTenTickMultipleFaces(GameTestHelper h){tenTicks(h,2);}
    private static void tenTicks(GameTestHelper h,int variant){
        h.setBlock(1,1,1,AEBlocks.CREATIVE_ENERGY_CELL.block());h.setBlock(POS,block(variant));
        var host=(TimeTechInterfaceBlockEntity)h.getBlockEntity(POS);
        var furnacePos=new BlockPos(4,1,1);h.setBlock(furnacePos,Blocks.FURNACE);
        var furnace=(net.minecraft.world.level.block.entity.FurnaceBlockEntity)h.getBlockEntity(furnacePos);
        setMode(host.vectorConnections(),false,VectorResourceMode.TIME);
        setMode(host.vectorConnections(),true,VectorResourceMode.ITEMS);
        for(var face:new Direction[]{Direction.UP,Direction.EAST})
            h.assertTrue(host.vectorConnections().connect(host.vectorConnections().reserve(face),furnace.getBlockPos(),face),"Connect top input and side fuel of same furnace");
        var chests=new java.util.ArrayList<ChestBlockEntity>();
        for(int i=0;i<4;i++){
            var pos=new BlockPos(1+(i%3)*2,3,1+(i/3)*2);h.setBlock(pos,Blocks.CHEST);
            var chest=(ChestBlockEntity)h.getBlockEntity(pos);chests.add(chest);
            for(int slot=1;slot<chest.getContainerSize();slot++)chest.setItem(slot,new net.minecraft.world.item.ItemStack(Items.GOLD_INGOT,64));
            h.assertTrue(host.vectorConnections().connect(host.vectorConnections().reserve(new Direction[]{Direction.DOWN,Direction.NORTH,Direction.SOUTH,Direction.WEST}[i]),chest.getBlockPos(),Direction.UP),"Remaining four source faces connect independently");
        }
        h.runAtTickTime(80,()->{
            h.assertTrue(host.getMainNode().isActive(),"Online for ten-tick transfer");
            int delay=1+(int)Math.floorMod(-h.getLevel().getGameTime(),10);
            h.runAfterDelay(delay,()->{
                h.assertTrue(Math.floorMod(h.getLevel().getGameTime(),10)==1,"Start just after output boundary");
                var iron=AEItemKey.of(Items.IRON_INGOT);var coal=AEItemKey.of(Items.COAL);
                host.getConfig().setStack(0,new GenericStack(iron,2000));host.getStorage().setStack(0,new GenericStack(iron,2000));
                host.getConfig().setStack(1,new GenericStack(coal,2000));host.getStorage().setStack(1,new GenericStack(coal,2000));
                h.runAfterDelay(8,()->{
                    h.assertTrue(furnace.isEmpty()&&chests.stream().allMatch(chest->chest.getItem(0).isEmpty()),"No output during ticks1 through9");
                    h.assertTrue(host.getStorage().getAmount(0)==2000&&host.getStorage().getAmount(1)==2000,"Stock untouched before tenth tick");
                });
                h.runAfterDelay(10,()->{
                    h.assertTrue(furnace.getItem(0).is(Items.IRON_INGOT)&&furnace.getItem(1).is(Items.COAL),"Both target faces accept through their own sided inventories");
                    h.assertTrue(chests.stream().allMatch(chest->chest.getItem(0).is(Items.IRON_INGOT)),"Every connected target attempted on tenth tick");
                    long ironTotal=host.getStorage().getAmount(0)+furnace.getItem(0).getCount();
                    long coalTotal=host.getStorage().getAmount(1)+furnace.getItem(1).getCount();
                    for(var chest:chests)for(int i=0;i<chest.getContainerSize();i++){
                        var stack=chest.getItem(i);if(stack.is(Items.IRON_INGOT))ironTotal+=stack.getCount();if(stack.is(Items.COAL))coalTotal+=stack.getCount();
                    }
                    h.assertTrue(ironTotal==2000&&coalTotal==2000,"Multiple faces and destinations conserve every real item");
                    for(var chest:chests)chest.removeItem(0,1);
                    long remaining=host.getStorage().getAmount(0)+host.getStorage().getAmount(1);
                    h.runAfterDelay(8,()->h.assertTrue(host.getStorage().getAmount(0)+host.getStorage().getAmount(1)==remaining,"No output again until next ten-tick interval"));
                    h.runAfterDelay(10,()->{
                        h.assertTrue(host.getStorage().getAmount(0)+host.getStorage().getAmount(1)<remaining,"Next tenth tick retries targets");
                        var saved=host.saveWithFullMetadata(h.getLevel().registryAccess());
                        var clone=new TimeTechInterfaceBlockEntity(host.getBlockPos(),host.getBlockState());clone.setLevel(h.getLevel());
                        try{
                            clone.loadWithComponents(saved,h.getLevel().registryAccess());
                            h.assertTrue(clone.vectorConnections().ports().equals(host.vectorConnections().ports()),"Same-block multiple faces preserved on reload");
                            h.assertTrue(clone.vectorConnections().get(1).target().equals(clone.vectorConnections().get(2).target())
                                    &&clone.vectorConnections().get(1).targetFace()!=clone.vectorConnections().get(2).targetFace(),"Reload does not deduplicate different faces");
                        }finally{clone.setRemoved();}
                        h.succeed();
                    });
                });
            });
        });
    }
}
