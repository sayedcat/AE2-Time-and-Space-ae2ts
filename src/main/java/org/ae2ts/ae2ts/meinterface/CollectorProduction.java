package org.ae2ts.ae2ts.meinterface;

import java.util.*;
import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.server.level.ServerLevel;
import org.ae2ts.ae2ts.substance.TimeKey;

public final class CollectorProduction {
    private static final String GRAVITY_COLLECTOR="com.lumina.ae2_gvt.blockentities.GravitonCollector";
    public static long gravityCost(int tier){return new long[]{16_000,32_000,64_000}[tier];}
    public static long gravityAmount(int tier){return new long[]{5_000,50_000,100_000}[tier];}
    private void gravity(int tier){
        var logic=host.timeLogic();var inv=logic.grid().getStorageService().getInventory();var src=logic.source();
        var amounts=new LinkedHashMap<AEKey,Long>();
        for(int i=0;i<logic.getConfig().size();i++){var stack=logic.getConfig().getStack(i);if(stack==null||stack.amount()<=0||!(stack.what() instanceof AEItemKey item))continue;
            String id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
            if(!id.equals("ae2_gvt:gravity_crystal")&&!id.equals("ae2_gvt:antigravity_crystal"))continue;
            try{amounts.merge(item,Math.multiplyExact(stack.amount(),100),Math::addExact);}catch(ArithmeticException overflow){return;}
        }
        for(var entry:amounts.entrySet()){
            AEKey output;
            try{boolean anti=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(((AEItemKey)entry.getKey()).getItem()).getPath().equals("antigravity_crystal");output=(AEKey)Class.forName("com.lumina.ae2_gvt.graviton.GravitonKey").getField(anti?"ANTIGRAVITON":"GRAVITON").get(null);}catch(ReflectiveOperationException|LinkageError missing){return;}
            if(host.infinityMode()){
                if(TimeInfinityOreProduction.eligible(host)){long n=inv.getAvailableStacks().get(output);if(n>=0&&n<Long.MAX_VALUE)inv.insert(output,Long.MAX_VALUE-n,Actionable.MODULATE,src);}continue;
            }
            long cost=gravityCost(tier),amount=gravityAmount(tier),crystals=entry.getValue();
            if(inv.insert(output,amount,Actionable.SIMULATE,src)!=amount||!host.getReturnInventory().canReceiveBatch(List.of(new GenericStack(output,amount)))
                    ||inv.extract(TimeKey.INSTANCE,cost,Actionable.SIMULATE,src)!=cost||inv.extract(entry.getKey(),crystals,Actionable.SIMULATE,src)!=crystals)continue;
            long timePaid=inv.extract(TimeKey.INSTANCE,cost,Actionable.MODULATE,src);
            if(timePaid!=cost){refund(TimeKey.INSTANCE,timePaid);continue;}
            long crystalPaid=inv.extract(entry.getKey(),crystals,Actionable.MODULATE,src);
            if(crystalPaid!=crystals){refund(entry.getKey(),crystalPaid);refund(TimeKey.INSTANCE,timePaid);continue;}
            host.getReturnInventory().receive(output,amount,x->x);
        }
    }
    private void refund(AEKey key,long amount){if(amount<=0)return;var logic=host.timeLogic();long back=logic.grid().getStorageService().getInventory().insert(key,amount,Actionable.MODULATE,logic.source());host.getReturnInventory().receive(key,amount-back,x->x);}
    private final TimeTechInterfaceHost host; private long last=Long.MIN_VALUE; private boolean running;
    public CollectorProduction(TimeTechInterfaceHost host){this.host=host;}
    public boolean hasTarget(){
        var level=host.getBlockEntity().getLevel();if(level==null)return false;
        Direction[] sides=host instanceof TimeTechInterfacePart p?new Direction[]{p.getSide()}:Direction.values();
        for(var side:sides){var pos=host.getBlockEntity().getBlockPos().relative(side);if(!level.hasChunkAt(pos))continue;var be=level.getBlockEntity(pos);if(be!=null&&(be.getClass().getName().equals(GRAVITY_COLLECTOR)||be.getClass().getName().equals("com.jerry.mekmm.common.tile.machine.TileEntityAmbientGasCollector")||be.getClass().getName().equals("com.moakiee.ae2lt.blockentity.LightningCollectorBlockEntity")))return true;}return false;
    }
    public static long cost(boolean gas,int tier){return (gas?new long[]{16,64,256}:new long[]{10,50,100})[tier]*1000;}
    public static long amount(boolean gas,int tier){return gas?new long[]{1_000_000,5_000_000,30_000_000}[tier]:new long[]{100,1000,5000}[tier];}
    public void tick(){
        if(running||!(host.getBlockEntity().getLevel() instanceof ServerLevel level)||!host.timeLogic().online())return;
        long now=level.getGameTime();if(now%10!=0||last==now)return;last=now;
        int tier=switch(host.timeLogic().units()){case 2048->0;case 4096->1;case 8192->2;default->-1;};if(tier<0)return;running=true;
        try{Direction[] sides=host instanceof TimeTechInterfacePart p?new Direction[]{p.getSide()}:Direction.values();for(var side:sides){var pos=host.getBlockEntity().getBlockPos().relative(side);if(!level.hasChunkAt(pos))continue;var be=level.getBlockEntity(pos);if(be==null)continue;String n=be.getClass().getName();if(n.equals(GRAVITY_COLLECTOR)){gravity(tier);continue;}boolean gas=n.equals("com.jerry.mekmm.common.tile.machine.TileEntityAmbientGasCollector");List<AEKey> keys=gas?Keys.gas():n.equals("com.moakiee.ae2lt.blockentity.LightningCollectorBlockEntity")&&level.hasChunkAt(pos.above())&&level.getBlockState(pos.above()).is(Blocks.LIGHTNING_ROD)?Keys.lightning():List.of();if(!keys.isEmpty())produce(keys,cost(gas,tier),amount(gas,tier));}}finally{running=false;}
    }
    private void produce(List<AEKey> keys,long cost,long amount){var inv=host.timeLogic().grid().getStorageService().getInventory();var src=host.timeLogic().source();if(host.infinityMode()){if(!TimeInfinityOreProduction.eligible(host))return;var present=inv.getAvailableStacks();for(var k:keys){long n=present.get(k);if(n>=0&&n<Long.MAX_VALUE)inv.insert(k,Long.MAX_VALUE-n,Actionable.MODULATE,src);}return;}var out=new ArrayList<GenericStack>();for(var k:keys){long room=inv.insert(k,amount,Actionable.SIMULATE,src);if(room>0)out.add(new GenericStack(k,Math.min(amount,room)));}if(out.isEmpty()||!host.getReturnInventory().canReceiveBatch(out)||inv.extract(TimeKey.INSTANCE,cost,Actionable.SIMULATE,src)!=cost)return;long paid=inv.extract(TimeKey.INSTANCE,cost,Actionable.MODULATE,src);if(paid!=cost){if(paid>0){long back=inv.insert(TimeKey.INSTANCE,paid,Actionable.MODULATE,src);host.getReturnInventory().receive(TimeKey.INSTANCE,paid-back,x->x);}return;}for(var s:out)host.getReturnInventory().receive(s.what(),s.amount(),x->x);}
    private static final class Keys {static List<AEKey> lightning(){try{var c=Class.forName("com.moakiee.ae2lt.me.key.LightningKey");return List.of((AEKey)c.getField("HIGH_VOLTAGE").get(null),(AEKey)c.getField("EXTREME_HIGH_VOLTAGE").get(null));}catch(ReflectiveOperationException|LinkageError e){return List.of();}}static List<AEKey> gas(){try{var x=Class.forName("com.jerry.mekmm.common.registries.MoreMachineChemicals").getField("UNSTABLE_DIMENSIONAL_GAS").get(null);var c=(mekanism.api.chemical.Chemical)((java.util.function.Supplier<?>)x).get();var k=Class.forName("me.ramidzkh.mekae2.ae2.MekanismKey");return List.of((AEKey)k.getMethod("of",mekanism.api.chemical.ChemicalStack.class).invoke(null,new mekanism.api.chemical.ChemicalStack(c,1)));}catch(ReflectiveOperationException|LinkageError e){return List.of();}}}
}
