package org.ae2ts.ae2ts;

import Item.ModItem;
import appeng.core.definitions.AEItems;
import appeng.api.ids.AEComponents;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.ae2ts.ae2ts.machine.MachineInteraction;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class MachineInteractionGameTests {
    static ItemStackHandler inventory(BlockEntity be){return be instanceof org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity m?m.inventory():be instanceof org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity m?m.inventory():((org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity)be).inventory();}
    static boolean auto(BlockEntity be){return be instanceof org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity m?m.autoOutput():be instanceof org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity m?m.autoOutput():((org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity)be).autoOutput();}
    static int mask(BlockEntity be){return be instanceof org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity m?m.outputMask():be instanceof org.ae2ts.ae2ts.engraver.TimeEngraverBlockEntity m?m.outputMask():((org.ae2ts.ae2ts.assembly.SpacetimeAssemblyBlockEntity)be).outputMask();}
    static void configure(BlockEntity be){if(be instanceof org.ae2ts.ae2ts.injector.TimeInjectorBlockEntity m){m.toggleAutoOutput();m.toggleOutputSide(1);m.toggleOutputSide(4);}}
    static InteractionResult click(net.minecraft.server.level.ServerPlayer p,ItemStack item,BlockEntity be){
        p.setItemInHand(InteractionHand.MAIN_HAND,item);
        var hit=new net.minecraft.world.phys.BlockHitResult(be.getBlockPos().getCenter(),Direction.UP,be.getBlockPos(),false);
        var event=new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(p,InteractionHand.MAIN_HAND,be.getBlockPos(),hit);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        return event.isCanceled()?event.getCancellationResult():InteractionResult.PASS;
    }
    @GameTest(template="empty",timeoutTicks=100) public static void threeMachinesShiftInstallCardsAndNoDuplication(GameTestHelper h){
        var blocks=java.util.List.of(org.ae2ts.ae2ts.injector.TimeInjectorRegistration.BLOCK.get(),org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.BLOCK.get(),org.ae2ts.ae2ts.assembly.SpacetimeAssemblyRegistration.BLOCK.get());
        var p=GameTestPlayers.create(h);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        try{for(int index=0;index<3;index++){
            var pos=new BlockPos(2+index*2,1,1);h.setBlock(pos,blocks.get(index));var be=h.getBlockEntity(pos);var inv=inventory(be);int first=index==2?10:2;
            var speed=AEItems.SPEED_CARD.stack(5);p.setShiftKeyDown(false);h.assertTrue(click(p,speed,be)==InteractionResult.PASS&&speed.getCount()==5,"Ordinary click still opens menu");
            p.setShiftKeyDown(true);for(int n=0;n<4;n++)h.assertTrue(click(p,speed,be).consumesAction(),"Shift speed install "+index+":"+n);
            h.assertTrue(speed.getCount()==1&&click(p,speed,be)==InteractionResult.FAIL&&speed.getCount()==1,"Full slots do not consume card");
            for(int slot=first;slot<first+4;slot++){h.assertTrue(inv.getStackInSlot(slot).is(AEItems.SPEED_CARD.asItem())&&inv.getStackInSlot(slot).getCount()==1,"Exactly one real card in slot");inv.setStackInSlot(slot,ItemStack.EMPTY);}
            var hyper=ModItem.HYPERSPACETIME_ACCELERATION_CARD.toStack(2);h.assertTrue(click(p,hyper,be).consumesAction()&&hyper.getCount()==1,"Hyper installs once");
            h.assertTrue(click(p,hyper,be)==InteractionResult.FAIL&&hyper.getCount()==1,"Second hyper rejected without loss");
            var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());be.loadWithComponents(saved,h.getLevel().registryAccess());h.assertTrue(inv.getStackInSlot(first).is(hyper.getItem()),"Installed card persists");
            p.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);h.assertTrue(click(p,speed,be)==InteractionResult.FAIL&&speed.getCount()==1,"Edit permissions enforced");p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        }h.succeed();}finally{p.closeContainer();p.getServer().getPlayerList().remove(p);}
    }
    @GameTest(template="empty",timeoutTicks=100) public static void memoryCopiesOnlyOutputAcrossMachinesAndRejectsUnrelated(GameTestHelper h){
        h.setBlock(2,1,1,org.ae2ts.ae2ts.injector.TimeInjectorRegistration.BLOCK.get());h.setBlock(4,1,1,org.ae2ts.ae2ts.engraver.TimeEngraverRegistration.BLOCK.get());h.setBlock(6,1,1,org.ae2ts.ae2ts.assembly.SpacetimeAssemblyRegistration.BLOCK.get());
        var a=h.getBlockEntity(new BlockPos(2,1,1));var b=h.getBlockEntity(new BlockPos(4,1,1));var c=h.getBlockEntity(new BlockPos(6,1,1));configure(a);inventory(a).setStackInSlot(0,new ItemStack(Items.DIAMOND,23));inventory(a).setStackInSlot(2,AEItems.SPEED_CARD.stack());
        var p=GameTestPlayers.create(h);p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);var card=AEItems.MEMORY_CARD.stack();
        try{
            p.setShiftKeyDown(false);h.assertTrue(click(p,card,b)==InteractionResult.FAIL&&!auto(b)&&mask(b)==0,"Blank memory card changes nothing");
            p.setShiftKeyDown(true);h.assertTrue(click(p,card,a).consumesAction(),"Shift saves through actual memory card event");
            h.assertTrue(card.get(AEComponents.EXPORTED_SETTINGS).size()==2&&!card.has(AEComponents.EXPORTED_UPGRADES),"Only two output settings saved, no cards or materials");
            card=ItemStack.parseOptional(h.getLevel().registryAccess(),(net.minecraft.nbt.CompoundTag)card.save(h.getLevel().registryAccess()));
            p.setShiftKeyDown(false);for(var target:java.util.List.of(b,c)){
                h.assertTrue(click(p,card,target).consumesAction()&&auto(target)&&mask(target)==18,"Normal click loads across machine types");
                h.assertTrue(inventory(target).getStackInSlot(0).isEmpty()&&inventory(target).getStackInSlot(target==c?10:2).isEmpty(),"No material or upgrade copied");
                var saved=target.saveWithoutMetadata(h.getLevel().registryAccess());target.loadWithComponents(saved,h.getLevel().registryAccess());h.assertTrue(auto(target)&&mask(target)==18,"Output settings survive NBT");
            }
            var unrelated=AEItems.MEMORY_CARD.stack();unrelated.set(AEComponents.EXPORTED_SETTINGS_SOURCE,net.minecraft.network.chat.Component.literal("Other machine"));unrelated.set(AEComponents.EXPORTED_SETTINGS,java.util.Map.of("ae2ts.machine.auto_output","false","ae2ts.machine.output_mask","0"));
            h.assertTrue(click(p,unrelated,b)==InteractionResult.FAIL&&auto(b)&&mask(b)==18,"Unrelated card rejected atomically");
            appeng.items.tools.MemoryCardItem.clearCard(card);h.assertTrue(!card.has(AEComponents.EXPORTED_SETTINGS),"AE's normal card clearing removes our saved settings");
            h.assertTrue(inventory(a).getStackInSlot(0).getCount()==23&&inventory(a).getStackInSlot(2).getCount()==1,"Source inventory untouched");h.succeed();
        }finally{p.closeContainer();p.getServer().getPlayerList().remove(p);}
    }
}
