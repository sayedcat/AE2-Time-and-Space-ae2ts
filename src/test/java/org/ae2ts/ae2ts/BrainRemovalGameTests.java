package org.ae2ts.ae2ts;

import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class BrainRemovalGameTests {
    @GameTest(template="empty",timeoutTicks=180)
    public static void emptyHandsAirHoldRequiresSixtyRealTicks(GameTestHelper h){
        var p=GameTestPlayers.create(h);p.getInventory().clearContent();p.setPos(h.absolutePos(new net.minecraft.core.BlockPos(2,60,2)).getCenter());p.setXRot(-90);p.setShiftKeyDown(true);
        var record=new net.minecraft.nbt.CompoundTag();record.put("Stack",new ItemStack(Ae2ts.BRAIN_INTERFACE.get()).save(h.getLevel().registryAccess()));p.getPersistentData().put("Ae2tsBrainImplant",record);
        h.assertTrue(BrainInterfaceRemoval.eligible(p),"Empty main/off hand and air eligible");
        p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.STICK));BrainInterfaceRemoval.input(p,true);
        h.assertFalse(BrainInterfaceRemoval.eligible(p),"Offhand item prevents removal");p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Ae2ts.BRAIN_INTERFACE.get()));
        Ae2ts.BRAIN_INTERFACE.get().use(h.getLevel(),p,InteractionHand.MAIN_HAND);
        h.assertTrue(BrainInterfaceManager.hasImplant(p)&&!BrainInterfaceRemoval.eligible(p),"Holding implant no longer instantly removes installed implant");p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        for(int i=0;i<1000;i++){BrainInterfaceRemoval.input(p,true);BrainInterfaceRemoval.tick(p);}
        h.assertTrue(BrainInterfaceManager.hasImplant(p),"Packet spam in one tick cannot accelerate removal");
        for(int t=1;t<30;t++)h.runAtTickTime(t,()->{BrainInterfaceRemoval.input(p,true);BrainInterfaceRemoval.tick(p);});
        h.runAtTickTime(30,()->{BrainInterfaceRemoval.input(p,false);h.assertTrue(BrainInterfaceManager.hasImplant(p),"Release before three seconds cancels");});
        for(int t=31;t<=90;t++){final int tick=t;h.runAtTickTime(t,()->{
            BrainInterfaceRemoval.input(p,true);BrainInterfaceRemoval.tick(p);
            if(tick==90)h.assertTrue(BrainInterfaceManager.hasImplant(p),"59 elapsed ticks after restart still installed");
        });}
        h.runAtTickTime(91,()->{
            BrainInterfaceRemoval.input(p,true);BrainInterfaceRemoval.tick(p);
            h.assertFalse(BrainInterfaceManager.hasImplant(p),"60 elapsed ticks removes implant");
            h.assertTrue(p.getInventory().items.stream().filter(s->s.is(Ae2ts.BRAIN_INTERFACE.get())).mapToInt(ItemStack::getCount).sum()==1,"Exactly one original implant returned");
            for(int i=0;i<100;i++){BrainInterfaceRemoval.input(p,true);BrainInterfaceRemoval.tick(p);}
            h.assertTrue(p.getInventory().items.stream().filter(s->s.is(Ae2ts.BRAIN_INTERFACE.get())).mapToInt(ItemStack::getCount).sum()==1,"No duplicate return");
            h.getLevel().getServer().getPlayerList().remove(p);h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void interruptionByOffhandSneakAndMissingInputResets(GameTestHelper h){
        var p=GameTestPlayers.create(h);p.getInventory().clearContent();p.setPos(h.absolutePos(new net.minecraft.core.BlockPos(2,60,2)).getCenter());p.setXRot(-90);p.setShiftKeyDown(true);
        var record=new net.minecraft.nbt.CompoundTag();record.put("Stack",new ItemStack(Ae2ts.BRAIN_INTERFACE.get()).save(h.getLevel().registryAccess()));p.getPersistentData().put("Ae2tsBrainImplant",record);
        BrainInterfaceRemoval.input(p,true);
        h.runAtTickTime(10,()->{BrainInterfaceRemoval.tick(p);h.assertTrue(BrainInterfaceManager.hasImplant(p),"Missing held-input heartbeat cannot finish");});
        for(int t=11;t<50;t++)h.runAtTickTime(t,()->BrainInterfaceRemoval.input(p,true));
        h.runAtTickTime(50,()->{p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.STICK));BrainInterfaceRemoval.tick(p);p.setItemInHand(InteractionHand.OFF_HAND,ItemStack.EMPTY);});
        for(int t=51;t<80;t++)h.runAtTickTime(t,()->BrainInterfaceRemoval.input(p,true));
        h.runAtTickTime(80,()->{p.setShiftKeyDown(false);BrainInterfaceRemoval.tick(p);h.assertTrue(BrainInterfaceManager.hasImplant(p),"Taking offhand item and releasing sneak reset prior progress");
            BrainInterfaceManager.uninstall(p);h.getLevel().getServer().getPlayerList().remove(p);h.succeed();});
    }
}
