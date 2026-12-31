package org.ae2ts.ae2ts;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.StorageCells;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.TimePortBlock;
import org.ae2ts.ae2ts.port.*;

import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.*;

@GameTestHolder("ae2ts")
@PrefixGameTestTemplate(false)
public final class PortGuiGameTests {
    private static PortMenu open(GameTestHelper h, BlockPos pos, ServerPlayer player) {
        var l=h.getLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setPos(pos.above().getCenter());
        l.getBlockState(pos).useWithoutItem(l,player,new BlockHitResult(pos.getCenter(),Direction.UP,pos,false));
        h.assertTrue(player.containerMenu instanceof PortMenu,"Right-click opens menu");
        return (PortMenu)player.containerMenu;
    }
    private static void finish(GameTestHelper h, ServerPlayer p) {
        p.closeContainer();
        p.server.getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template="empty",batch="port_buffers",timeoutTicks=160)
    public static void timePortsAndBuckets(GameTestHelper h) {
        var l=h.getLevel();
        var pos=h.absolutePos(new BlockPos(2,2,2));
        var state=Ae2ts.TIME_INPUT_PORT.get().defaultBlockState().setValue(TimePortBlock.FACING,Direction.UP);
        l.setBlock(pos,state,3);
        var be=(TimePortEntity)l.getBlockEntity(pos);
        var p=GameTestPlayers.create(h);
        var m=open(h,pos,p);
        h.assertTrue(m.kind()==PortMenu.Kind.INPUT && m.mode()==0 && m.stillValid(p),"Manual input");
        p.getInventory().setItem(9,new ItemStack(Items.DIAMOND,64));
        m.clicked(36,0,ClickType.QUICK_MOVE,p);
        h.assertTrue(m.getSlot(0).getItem().getCount()==64&&p.getInventory().countItem(Items.DIAMOND)==0,"Shift deposit");
        var f=l.getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.UP);
        var back=l.getCapability(Capabilities.FluidHandler.BLOCK,pos,Direction.DOWN);
        h.assertTrue(f.getTanks()==6 && f.getTankCapacity(5)==2048000 && be.items(Direction.UP).getSlots()==36,"Layout");
        var water=new FluidStack(Fluids.WATER,2048000);
        h.assertTrue(f.fill(water,SIMULATE)==2048000&&f.getFluidInTank(0).isEmpty(),"Simulation");
        h.assertTrue(f.fill(water,EXECUTE)==2048000&&f.drain(1000,EXECUTE).isEmpty(),"Front input");
        m.setCarried(new ItemStack(Items.WATER_BUCKET));
        h.assertTrue(!m.clickMenuButton(p,PortMenu.TANK)&&m.getCarried().is(Items.WATER_BUCKET),"Full tank does not consume bucket");
        h.assertTrue(m.clickMenuButton(p,PortMenu.TANK+5)&&m.getCarried().is(Items.BUCKET),"Fill specific tank");
        h.assertTrue(m.display(5).amount()==1000&&m.display(0).amount()==2048000,"Full width amounts");
        m.setCarried(new ItemStack(Items.BUCKET,2));
        h.assertTrue(m.clickMenuButton(p,PortMenu.TANK+5)&&m.getCarried().getCount()==1&&m.display(5)==null
                &&p.getInventory().countItem(Items.WATER_BUCKET)==1,"Stacked bucket returns exactly one filled bucket");
        m.setCarried(ItemStack.EMPTY);
        h.assertTrue(back.drain(1000,EXECUTE).getAmount()==1000&&back.fill(water,EXECUTE)==0,"Back drain");
        m.clickMenuButton(p,PortMenu.MODE);
        var saved=be.saveWithoutMetadata(l.registryAccess());
        var copy=new TimePortEntity(pos,state);
        copy.loadWithComponents(saved,l.registryAccess());
        h.assertTrue(copy.automatic()&&copy.fluids(Direction.UP).getFluidInTank(0).getAmount()==2047000
                &&copy.items(Direction.UP).getStackInSlot(0).getCount()==64,"Save and restore buffer");
        var drops=Block.getDrops(state,l,pos,be);
        h.assertTrue(drops.size()==1&&drops.getFirst().has(DataComponents.BLOCK_ENTITY_DATA),"Fluid drop");
        var packed=drops.getFirst().get(DataComponents.BLOCK_ENTITY_DATA).copyTag();
        h.assertTrue(!packed.contains("Inventory") && !packed.contains("Automatic"),"No copied items or auto activation");
        var place=pos.east(2);
        l.setBlock(place.below(),Blocks.STONE.defaultBlockState(),3);
        var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        p.setItemInHand(hand,drops.getFirst());
        var context=new net.minecraft.world.item.context.BlockPlaceContext(p,hand,p.getMainHandItem(),
                new BlockHitResult(place.getCenter(),Direction.UP,place.below(),false));
        h.assertTrue(Ae2ts.TIME_INPUT_PORT_ITEM.get().place(context).consumesAction(),"Place packed port");
        var restored=(TimePortEntity)l.getBlockEntity(place);
        h.assertTrue(restored!=null&&!restored.automatic()&&restored.fluids(null).getFluidInTank(0).getAmount()==2047000
                &&restored.items(null).getStackInSlot(0).isEmpty(),"Only fluid carried through survival placement");
        var six=restored.fluids(null);
        int free=6*2048000-2047000;
        var excess=new FluidStack(Fluids.WATER,free+1);
        h.assertTrue(six.fill(excess,SIMULATE)==free&&six.fill(excess,EXECUTE)==free
                &&six.fill(water,EXECUTE)==0,"Six full tanks reject extra mB");
        for(int i=0;i<6;i++) h.assertTrue(six.getFluidInTank(i).getAmount()==2048000,"Each tank capped at 2048 B");
        m.clicked(0,0,ClickType.QUICK_MOVE,p);
        h.assertTrue(p.getInventory().countItem(Items.DIAMOND)==64,"Shift withdraw");
        l.setBlock(pos,Ae2ts.TIME_OUTPUT_PORT.get().defaultBlockState().setValue(TimePortBlock.FACING,Direction.EAST),3);
        h.assertTrue(!m.stillValid(p)&&!m.clickMenuButton(p,PortMenu.MODE),"Invalid host");
        m=open(h,pos,p);
        var out=(TimePortEntity)l.getBlockEntity(pos);
        h.assertTrue(m.kind()==PortMenu.Kind.OUTPUT&&!m.getSlot(0).mayPlace(new ItemStack(Items.DIRT)),"Output locked");
        h.assertTrue(out.fluids(Direction.WEST).fill(water,EXECUTE)==2048000&&out.fluids(Direction.EAST).fill(water,EXECUTE)==0,
                "Output accepts only from machine side");
        m.setCarried(new ItemStack(Items.LAVA_BUCKET));
        h.assertTrue(!m.clickMenuButton(p,PortMenu.TANK+1)&&m.getCarried().is(Items.LAVA_BUCKET),"No output fill from menu");
        m.setCarried(new ItemStack(Items.BUCKET));
        h.assertTrue(m.clickMenuButton(p,PortMenu.TANK)&&m.getCarried().is(Items.WATER_BUCKET),"Output bucket withdrawal");
        h.assertTrue(!m.clickMenuButton(p,PortMenu.TANK+6),"Invalid tank");
        finish(h,p);
    }

    @GameTest(template="empty",batch="port_transfer",timeoutTicks=160)
    public static void automaticFacingAndConservation(GameTestHelper h) {
        var l=h.getLevel();
        var pos=h.absolutePos(new BlockPos(2,2,2));
        var p=GameTestPlayers.create(h);
        l.setBlock(pos,Ae2ts.TIME_INPUT_PORT.get().defaultBlockState().setValue(TimePortBlock.FACING,Direction.NORTH),3);
        l.setBlock(pos.north(),Blocks.BARREL.defaultBlockState(),3);
        l.setBlock(pos.south(),Blocks.BARREL.defaultBlockState(),3);
        var source=(BarrelBlockEntity)l.getBlockEntity(pos.north());
        var other=(BarrelBlockEntity)l.getBlockEntity(pos.south());
        source.setItem(0,new ItemStack(Items.DIAMOND,23));
        other.setItem(0,new ItemStack(Items.GOLD_INGOT,7));
        var in=open(h,pos,p);
        in.clickMenuButton(p,PortMenu.MODE);
        h.runAfterDelay(10,()->{
            h.assertTrue(source.isEmpty()&&in.getSlot(0).getItem().getCount()==23&&other.getItem(0).getCount()==7,"Pull only arrow face");
            in.clickMenuButton(p,PortMenu.MODE);
            var output=pos.east();
            l.setBlock(output,Ae2ts.TIME_OUTPUT_PORT.get().defaultBlockState().setValue(TimePortBlock.FACING,Direction.WEST),3);
            var port=(TimePortEntity)l.getBlockEntity(output);
            port.items(Direction.EAST).insertItem(0,new ItemStack(Items.EMERALD,13),false);
            port.fluids(Direction.EAST).fill(new FluidStack(Fluids.LAVA,1000),EXECUTE);
            var out=open(h,output,p);
            out.clickMenuButton(p,PortMenu.MODE);
            h.runAfterDelay(10,()->{
                var receiver=(TimePortEntity)l.getBlockEntity(pos);
                h.assertTrue(port.items(Direction.EAST).getStackInSlot(0).isEmpty()
                        &&receiver.items(Direction.NORTH).getStackInSlot(1).getCount()==13,"Push only available items");
                h.assertTrue(port.fluids(Direction.WEST).getFluidInTank(0).isEmpty()
                        &&receiver.fluids(Direction.NORTH).getFluidInTank(0).getAmount()==1000,"Push fluid conservation");
                finish(h,p);
            });
        });
    }

    @GameTest(template="empty",batch="port_me",timeoutTicks=200)
    public static void mePagesAndLiveStock(GameTestHelper h) {
        var l=h.getLevel();
        var pos=h.absolutePos(new BlockPos(2,2,2));
        l.setBlock(pos,Ae2ts.ME_INTERFACE_ASSEMBLY.get().defaultBlockState(),3);
        l.setBlock(pos.east(),AEBlocks.DRIVE.block().defaultBlockState(),3);
        l.setBlock(pos.west(),AEBlocks.CREATIVE_ENERGY_CELL.block().defaultBlockState(),3);
        var be=(MEAssemblyEntity)l.getBlockEntity(pos);
        var drive=(DriveBlockEntity)l.getBlockEntity(pos.east());
        var itemCell=AEItems.ITEM_CELL_4K.stack();
        var fluidCell=AEItems.FLUID_CELL_4K.stack();
        var key=AEItemKey.of(Items.DIAMOND);
        StorageCells.getCellInventory(itemCell,null).insert(key,6240,Actionable.MODULATE,IActionSource.empty());
        StorageCells.getCellInventory(fluidCell,null).insert(AEFluidKey.of(Fluids.WATER),32000,Actionable.MODULATE,IActionSource.empty());
        drive.getInternalInventory().setItemDirect(0,itemCell);
        drive.getInternalInventory().setItemDirect(1,fluidCell);
        h.runAfterDelay(45,()->{
            var p=GameTestPlayers.create(h);
            var m=open(h,pos,p);
            h.assertTrue(m.kind()==PortMenu.Kind.ME&&m.online(),"ME node connected");
            p.getInventory().setItem(9,new ItemStack(Items.DIAMOND,2));
            m.clicked(0,0,ClickType.QUICK_MOVE,p);
            h.assertTrue(m.display(0).amount()==6240&&p.getInventory().countItem(Items.DIAMOND)==2,"Sample does not consume");
            m.setCarried(new ItemStack(Items.WATER_BUCKET));
            m.clickMenuButton(p,PortMenu.CONFIG+1);
            h.assertTrue(m.display(1).amount()==32000&&m.display(1).what() instanceof AEFluidKey&&m.getCarried().is(Items.WATER_BUCKET),"Fluid identity");
            m.setCarried(ItemStack.EMPTY);
            m.clicked(36,0,ClickType.PICKUP,p);
            h.assertTrue(m.getCarried().isEmpty()&&m.display(0).amount()==6240,"Display stack cannot be picked up");
            for (int i=0;i<3;i++) m.clickMenuButton(p,PortMenu.NEXT);
            h.assertTrue(m.page()==3&&!m.clickMenuButton(p,PortMenu.NEXT)&&m.display(0)==null,"Page bounds");
            m.setCarried(new ItemStack(Items.GOLD_INGOT));
            m.clickMenuButton(p,PortMenu.CONFIG+15);
            m.setCarried(ItemStack.EMPTY);
            var save=be.saveWithoutMetadata(l.registryAccess());
            be.loadWithComponents(save,l.registryAccess());
            m.broadcastChanges();
            h.assertTrue(m.display(15).what().equals(AEItemKey.of(Items.GOLD_INGOT))&&m.display(15).amount()==0,"64th filter persisted");
            for (int i=0;i<3;i++) m.clickMenuButton(p,PortMenu.PREVIOUS);
            for (int i=1;i<=3;i++) {
                m.clickMenuButton(p,PortMenu.MODE);
                h.assertTrue(m.mode()==i&&!m.clickMenuButton(p,PortMenu.CLEAR),"Automatic pages are read-only");
                if(i==2) h.assertTrue(m.display(0).what().equals(key),"Only items");
                if(i==3) h.assertTrue(m.display(0).what() instanceof AEFluidKey,"Only fluids");
            }
            m.clickMenuButton(p,PortMenu.MODE);
            h.assertTrue(m.display(0).amount()==6240&&m.display(1).amount()==32000,"Manual configuration preserved");
            m.clickMenuButton(p,PortMenu.CLEAR);
            h.assertTrue(m.display(0)==null&&be.node().getGrid().getStorageService().getCachedInventory().get(key)==6240,
                    "Clear leaves network untouched");
            finish(h,p);
        });
    }
}
