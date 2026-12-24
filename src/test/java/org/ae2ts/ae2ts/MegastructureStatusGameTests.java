package org.ae2ts.ae2ts;

import java.util.*;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.stacks.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.factory.*;
import org.ae2ts.ae2ts.hollow.*;
import org.ae2ts.ae2ts.machine.*;
import org.ae2ts.ae2ts.crafting.MachineReflection;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class MegastructureStatusGameTests {
    @GameTest(template="empty",batch="mega_status_factory",timeoutTicks=200)
    public static void factoryRealStructureAndDurableRecipePages(GameTestHelper h){verify(h,false);}
    @GameTest(template="hollow_empty",batch="mega_status_hollow",timeoutTicks=200)
    public static void hollowRealStructureAndDurableRecipePages(GameTestHelper h){verify(h,true);}
    static void verify(GameTestHelper h,boolean hollow){
        var l=h.getLevel();var pos=h.absolutePos(new BlockPos(hollow?56:7,3,hollow?56:7));var facing=Direction.NORTH;
        if(hollow)for(var c:HollowStructure.cells())l.setBlock(c.at(pos,facing),c.block().defaultBlockState(),3);
        else for(var c:FactoryStructure.cells())l.setBlock(c.at(pos,facing),c.block().defaultBlockState(),3);
        var host=l.getBlockEntity(pos);var view=MegastructureStatusNetwork.snapshot(host,0);
        h.assertTrue(view.formed()&&view.loaded()&&view.matched()==view.required(),"Real full blueprint reports 100 percent and formed");
        h.assertTrue(view.parallel()==(hollow?Long.MAX_VALUE:Integer.MAX_VALUE)&&view.totalTasks()==0,"Exact long parallel value and idle list");
        var changed=hollow?HollowStructure.cells().getLast().at(pos,facing):pos.above(6);var old=l.getBlockState(changed);
        l.setBlock(changed,Blocks.AIR.defaultBlockState(),3);view=MegastructureStatusNetwork.snapshot(host,0);
        h.assertTrue(view.matched()==view.required()-1&&!view.formed(),"Removing a real required block lowers progress and formation");
        l.setBlock(changed,old,3);
        // Filled required air must invalidate actual formation even with all physical blocks present.
        var air=hollow?new HollowStructure.Cell(2,5,2,Blocks.AIR).at(pos,facing):FactoryStructure.cells().stream().filter(c->c.block()==Blocks.AIR).findFirst().orElseThrow().at(pos,facing);
        l.setBlock(air,Blocks.STONE.defaultBlockState(),3);view=MegastructureStatusNetwork.snapshot(host,0);
        h.assertTrue(view.matched()==view.required()&&!view.formed(),"Physical completion does not falsely claim formation when interior obstructed");l.setBlock(air,Blocks.AIR.defaultBlockState(),3);
        var work=(TierNetworkWork)MachineReflection.get(host,"work");var originalRecipes=new ArrayList<>(l.getRecipeManager().getRecipes());var recipes=new ArrayList<>(originalRecipes);
        var iron=AEItemKey.of(Items.IRON_INGOT);var gold=AEItemKey.of(Items.GOLD_INGOT);var ids=new ArrayList<ResourceLocation>();
        for(int i=0;i<35;i++){var id=ResourceLocation.parse("fixture:status_"+(hollow?"hollow_":"factory_")+i);ids.add(id);
            var in=List.of(new GenericStack(iron,1));var out=List.of(new GenericStack(gold,i+1));
            recipes.add(hollow?new RecipeHolder<>(id,new HollowRecipe(in,out,2000,0)):new RecipeHolder<>(id,new FactoryRecipe(in,out,2000,0)));
        }
        l.getRecipeManager().replaceRecipes(recipes);
        try{
            for(int i=0;i<35;i++){
                var pattern=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(iron,1)),List.of(new GenericStack(gold,i+1))),l);
                var stock=new KeyCounter();stock.add(iron,2);h.assertTrue(work.accept(host,1,pattern,new KeyCounter[]{stock}),"Real handed-over task accepted "+i);
            }
            var saved=new CompoundTag();work.save(saved,l.registryAccess());
            view=MegastructureStatusNetwork.snapshot(host,0);h.assertTrue(view.totalTasks()==35&&view.rows().size()==32,"Bounded first page of 35 live tasks");
            for(int i=0;i<32;i++)h.assertTrue(view.rows().get(i).recipe().equals(ids.get(i))&&view.rows().get(i).remaining()==2&&view.rows().get(i).inputs().getFirst().what().equals(iron),"Real task insertion order and recipe display "+i);
            var last=MegastructureStatusNetwork.snapshot(host,32);h.assertTrue(last.rows().size()==3&&last.rows().getFirst().recipe().equals(ids.get(32)),"Next page reaches remaining recipes");
            h.assertTrue(MegastructureStatusNetwork.snapshot(host,-100).offset()==0&&MegastructureStatusNetwork.snapshot(host,Integer.MAX_VALUE).offset()==34,"Hostile offsets clamped");
            var after=new CompoundTag();work.save(after,l.registryAccess());h.assertTrue(saved.equals(after),"Reading all status pages does not mutate paid tasks or inventories");
            work.load(saved,l.registryAccess());h.assertTrue(MegastructureStatusNetwork.snapshot(host,32).rows().equals(last.rows()),"Task order and display survive real work NBT reload");
            var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),l.registryAccess());
            try{var update=new MegastructureStatusNetwork.Update(l.dimension().location(),pos,true,view);MegastructureStatusNetwork.Update.CODEC.encode(buffer,update);h.assertTrue(update.equals(MegastructureStatusNetwork.Update.CODEC.decode(buffer)),"Actual full-page codec retains exact long parallel and AE ingredients");}
            finally{buffer.release();}
            var player=GameTestPlayers.create(h);try{player.setPos(pos.getCenter());h.assertTrue(MegastructureStatusNetwork.allowed(player,pos),"Nearby build-authorized player can open");player.setPos(pos.getCenter().add(20,0,0));h.assertFalse(MegastructureStatusNetwork.allowed(player,pos),"Remote status access rejected");}
            finally{l.getServer().getPlayerList().remove(player);}
            work.clear();h.succeed();
        }finally{l.getRecipeManager().replaceRecipes(originalRecipes);}
    }
}
