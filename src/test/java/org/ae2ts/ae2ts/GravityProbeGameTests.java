package org.ae2ts.ae2ts;

import Item.ModItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.equipment.gravity.*;
import org.ae2ts.ae2ts.engraver.*;
import org.ae2ts.ae2ts.machine.*;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class GravityProbeGameTests {
    @GameTest(template="empty",timeoutTicks=80,batch="probe_controls")
    public static void controlsPersistenceFlightLifecycleAndPriority(GameTestHelper h){
        var p=GameTestPlayers.create(h);p.setGameMode(GameType.SURVIVAL);p.setPos(h.absolutePos(new BlockPos(4,15,4)).getCenter());p.setXRot(-90);
        try{
            var probe=ModItem.GRAVITY_PROBE.toStack();p.setItemInHand(InteractionHand.MAIN_HAND,probe);
            h.assertTrue(GravityProbeItem.gravity(probe)==10,"New probe defaults to ten");
            GravityProbeItem.adjust(p,InteractionHand.MAIN_HAND,1);h.assertTrue(GravityProbeItem.gravity(probe)==11,"Server left-click operation adds one");
            probe.use(p.level(),p,InteractionHand.MAIN_HAND);h.assertTrue(GravityProbeItem.gravity(probe)==10,"Actual right-click subtracts one");
            for(int i=0;i<30;i++)GravityProbeItem.adjust(p,InteractionHand.MAIN_HAND,1);
            h.assertTrue(GravityProbeItem.gravity(probe)==20,"Upper bound clamps at twenty");
            for(int i=0;i<30;i++)probe.use(p.level(),p,InteractionHand.MAIN_HAND);
            h.assertTrue(GravityProbeItem.gravity(probe)==1&&p.getAbilities().mayfly,"Lower bound one grants real survival flight ability");
            var copy=ItemStack.parseOptional(h.getLevel().registryAccess(),(net.minecraft.nbt.CompoundTag)probe.save(h.getLevel().registryAccess()));
            h.assertTrue(GravityProbeItem.gravity(copy)==1,"Item codec preserves selected level");
            p.getInventory().setItem(0,ItemStack.EMPTY);p.getInventory().setItem(8,probe);GravityProbeControl.update(p);
            h.assertTrue(GravityProbeControl.flight(p)&&p.getAbilities().mayfly,"Backpack probe keeps flight ability");
            p.getAbilities().flying=true;p.setItemInHand(InteractionHand.OFF_HAND,ModItem.GRAVITY_PROBE.toStack());GravityProbeControl.update(p);
            h.assertTrue(GravityProbeControl.level(p)==10&&!p.getAbilities().mayfly&&!p.getAbilities().flying,"Offhand priority and removal revoke only probe flight");
            p.setItemInHand(InteractionHand.MAIN_HAND,probe.copy());GravityProbeControl.update(p);
            h.assertTrue(GravityProbeControl.level(p)==1&&p.getAbilities().mayfly,"Main hand takes priority over offhand");
            p.getInventory().clearContent();p.getAbilities().mayfly=true;GravityProbeControl.update(p);
            h.assertTrue(!p.getAbilities().mayfly,"Owned flight lease removed after dropping probe");
            p.getAbilities().mayfly=true;GravityProbeControl.update(p);h.assertTrue(p.getAbilities().mayfly,"Pre-existing external flight ability retained");
            p.setItemInHand(InteractionHand.MAIN_HAND,probe);GravityProbeControl.update(p);p.getInventory().clearContent();GravityProbeControl.update(p);
            h.assertTrue(p.getAbilities().mayfly,"Probe does not claim pre-existing flight");
            p.setGameMode(GameType.CREATIVE);GravityProbeControl.update(p);h.assertTrue(p.getAbilities().mayfly,"Creative flight retained");
            p.setGameMode(GameType.SURVIVAL);p.setItemInHand(InteractionHand.MAIN_HAND,probe);p.setXRot(90);
            var block=p.blockPosition().below();h.getLevel().setBlock(block,Blocks.STONE.defaultBlockState(),3);
            GravityProbeItem.adjust(p,InteractionHand.MAIN_HAND,1);h.assertTrue(GravityProbeItem.gravity(probe)==1,"Aimed block rejects forged air adjustment");
            h.succeed();
        }finally{h.getLevel().getServer().getPlayerList().remove(p);}
    }
    @GameTest(template="empty",timeoutTicks=80,batch="probe_fall")
    public static void realFallMotionFourfoldAndNormalRecovery(GameTestHelper h){
        var p=GameTestPlayers.create(h);p.setGameMode(GameType.SURVIVAL);var start=h.absolutePos(new BlockPos(3,30,3)).getCenter();
        try{
            var probe=ModItem.GRAVITY_PROBE.toStack();p.getInventory().setItem(7,probe);
            for(int level:new int[]{2,5,9,10,11,15,20}){
                GravityProbeItem.setGravity(probe,level);p.setPos(start);p.setOnGround(false);p.setDeltaMovement(0,-0.2,0);
                p.move(MoverType.SELF,new Vec3(0,-0.2,0));
                double expected=0.2*(level<=10?level/10.0:1+(level-10)*0.3);
                h.assertTrue(Math.abs(start.y-p.getY()-expected)<1e-6,"Real player movement exact falling multiplier level "+level);
            }
            p.getInventory().clearContent();p.setPos(start);p.move(MoverType.SELF,new Vec3(0,-0.2,0));
            h.assertTrue(Math.abs(start.y-p.getY()-0.2)<1e-6,"Removing probe returns actual normal fall displacement");
            h.assertTrue(Math.abs(GravityProbeControl.flightMotion(new Vec3(1,0,1),33,true,false).length()-1.6)<1e-8,"Diagonal flight fixed thirty-two blocks per second");
            h.assertTrue(GravityProbeControl.flightMotion(Vec3.ZERO,0,false,false).equals(Vec3.ZERO),"No input yields zero flight motion");
            h.succeed();
        }finally{h.getLevel().getServer().getPlayerList().remove(p);}
    }
    @GameTest(template="empty",timeoutTicks=120,batch="probe_fall_immunity")
    public static void carriedProbePreventsFallDamageAtEveryLevelAndRestoresOnRemoval(GameTestHelper h){
        var p=GameTestPlayers.create(h);p.setGameMode(GameType.SURVIVAL);p.setPos(h.absolutePos(new BlockPos(4,15,4)).getCenter());
        p.setNoGravity(true);
        // Let the real player's initial spawn protection expire before testing damage.
        h.runAtTickTime(65,()->{
        try{
            try{var protection=net.minecraft.server.level.ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");protection.setAccessible(true);protection.setInt(p,0);}catch(ReflectiveOperationException e){throw new RuntimeException(e);}
            p.invulnerableTime=0;p.hurt(p.damageSources().generic(),3);
            h.assertTrue(p.getHealth()<20,"Test player's real damage pipeline is active before immunity checks");p.setHealth(20);
            for(int slot:new int[]{0,8,20,40})for(int level=1;level<=20;level++){
                p.getInventory().clearContent();var probe=ModItem.GRAVITY_PROBE.toStack();GravityProbeItem.setGravity(probe,level);p.getInventory().setItem(slot,probe);
                p.getAbilities().mayfly=false;p.getAbilities().flying=false;p.setHealth(20);p.invulnerableTime=0;
                p.causeFallDamage(12,1,p.damageSources().fall());
                h.assertTrue(p.getHealth()==20,"Actual landing fall damage blocked slot "+slot+" level "+level);
                p.invulnerableTime=0;p.hurt(p.damageSources().fall(),5);
                h.assertTrue(p.getHealth()==20,"Direct fall damage blocked slot "+slot+" level "+level);
            }
            p.invulnerableTime=0;p.hurt(p.damageSources().generic(),3);h.assertTrue(p.getHealth()<20,"Carried probe keeps unrelated damage active");
            p.getInventory().clearContent();p.setHealth(20);p.invulnerableTime=0;p.causeFallDamage(12,1,p.damageSources().fall());
            h.assertTrue(p.getHealth()<20,"Removing final probe immediately restores real fall damage");h.succeed();
        }finally{h.getLevel().getServer().getPlayerList().remove(p);}
        });
    }
    @GameTest(template="empty",timeoutTicks=260,batch="probe_recipe")
    public static void realEngraverRecipeProducesDefaultProbe(GameTestHelper h){
        var holder=h.getLevel().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.parse("ae2ts:progression/gravity_probe")).orElseThrow();
        var recipe=(BatchRecipe)holder.value();h.assertTrue(recipe.machine().equals("engraver")&&recipe.inputs().size()==5,"Real loaded recipe fits engraver stage");
        h.setBlock(2,1,2,TimeEngraverRegistration.BLOCK.get());var machine=(TimeEngraverBlockEntity)h.getBlockEntity(new BlockPos(2,1,2));
        for(int i=0;i<recipe.inputs().size();i++)machine.inventory().setStackInSlot(TimeEngraverBlockEntity.inputSlot(i),recipe.inputs().get(i).ingredient().getItems()[0].copyWithCount(recipe.inputs().get(i).count()));
        var energy=new net.minecraft.nbt.CompoundTag();energy.putDouble("StoredEnergyFE",16000000);machine.energyBuffer().load(energy);
        h.succeedWhen(()->{
            TimeEngraverBlockEntity.tick(h.getLevel(),machine.getBlockPos(),machine.getBlockState(),machine);
            var result=machine.inventory().getStackInSlot(1);
            h.assertTrue(result.is(ModItem.GRAVITY_PROBE.get())&&result.getCount()==1&&GravityProbeItem.gravity(result)==10,"Actual engraver completes one default-level probe");
            for(int i=0;i<recipe.inputs().size();i++)h.assertTrue(machine.inventory().getStackInSlot(TimeEngraverBlockEntity.inputSlot(i)).isEmpty(),"Every real recipe input consumed exactly");
        });
    }
}
