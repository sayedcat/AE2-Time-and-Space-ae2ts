package org.ae2ts.ae2ts;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.yggdrasil.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class YggdrasilGrowthGameTests {
    @GameTest(template="empty",timeoutTicks=100)
    public static void yggGrowthBlueprintAndFireproof(GameTestHelper h){
        int count=0,hearts=0;for(int y=-46;y<=75;y++){
            var layer=YggdrasilBlueprint.layer(y);count+=layer.size();
            for(int i=0;i<layer.size();i++)if(layer.kind()[i]==4){hearts++;h.assertTrue(y==32&&layer.x()[i]==-2&&layer.z()[i]==0,"Heart recentered correctly");}
        }
        h.assertTrue(count==53068&&hearts==1,"Complete solid-base structure includes air");
        h.assertTrue(YggdrasilBlueprint.originState(32).is(YggdrasilRegistration.ROOT.get()),"Consumed sapling anchor is solid root");
        for(int y=0;y<18;y++){
            var row=YggdrasilBlueprint.layer(y);boolean solid=false;
            for(int i=0;i<row.size();i++)if(row.x()[i]==-2&&row.z()[i]==0)solid=row.kind()[i]==1||row.kind()[i]==3;
            h.assertTrue(solid,"Base center continuously solid at "+y);
        }
        int legacy=0;for(int y=-139;y<=225;y++)legacy+=YggdrasilBlueprint.layer(y,26).size();
        h.assertTrue(legacy==1188168,"Legacy blueprint retained for existing trees");
        for(var item:YggdrasilRegistration.ITEMS){var state=((net.minecraft.world.item.BlockItem)item.get()).getBlock().defaultBlockState();
            for(var d:Direction.values())h.assertTrue(state.getFlammability(h.getLevel(),h.absolutePos(new BlockPos(1,1,1)),d)==0&&!state.ignitedByLava(h.getLevel(),h.absolutePos(new BlockPos(1,1,1)),d),"Every material fireproof");
        }h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=260)
    public static void yggGrowthDelayHeightAndSave(GameTestHelper h){
        var level=h.getLevel();var p=h.absolutePos(new BlockPos(3,1,3));
        h.setBlock(3,0,3,Blocks.DIRT);h.setBlock(3,1,3,YggdrasilRegistration.SAPLING.get());
        var data=YggdrasilGrowth.get(level);var t=data.at(p);h.assertTrue(t!=null&&t.stage==0&&t.radius==0,"Plant starts lifecycle");
        h.runAfterDelay(199,()->{h.assertTrue(t.radius==0,"No growth before ten seconds");
            h.runAfterDelay(10,()->{
                h.assertTrue(t.radius==0&&!YggdrasilGrowth.heightFits(level,p),"Out of height pauses without clipping");
                var saved=data.save(new CompoundTag(),level.registryAccess());var copy=YggdrasilGrowth.FACTORY.deserializer().apply(saved,level.registryAccess());
                h.assertTrue(copy.at(p)!=null&&copy.at(p).next==t.next&&copy.at(p).stage==0,"Pending growth persists");
                level.setBlock(p,Blocks.AIR.defaultBlockState(),3);h.succeed();
            });
        });
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void yggGrowthCancelAndReplant(GameTestHelper h){
        var level=h.getLevel();var p=h.absolutePos(new BlockPos(3,1,3));h.setBlock(3,0,3,Blocks.DIRT);
        level.setBlock(p,YggdrasilRegistration.SAPLING.get().defaultBlockState(),3);
        var data=YggdrasilGrowth.get(level);var before=data.at(p);h.assertTrue(before!=null,"Plant registered");
        level.setBlock(p,Blocks.AIR.defaultBlockState(),3);h.assertTrue(data.at(p)==null,"Uproot cancels immediately");
        level.setBlock(p,YggdrasilRegistration.SAPLING.get().defaultBlockState(),3);
        h.assertTrue(data.at(p)!=null&&data.at(p)!=before&&data.at(p).next==level.getGameTime()+200,"Replant gets fresh ten seconds");
        level.setBlock(p,Blocks.AIR.defaultBlockState(),3);h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void yggGrowthPersistentProgressAndDormantHandCore(GameTestHelper h){
        var tag=new CompoundTag();var rows=new ListTag();var row=new CompoundTag();var p=h.absolutePos(new BlockPos(2,1,2));
        row.putLong("Origin",p.asLong());row.putLong("Next",700);row.putInt("Stage",0);row.putInt("Radius",90);row.putInt("Side",1);row.putInt("Index",123);row.putInt("ScanY",225);row.putBoolean("Busy",true);rows.add(row);tag.put("Trees",rows);
        var restored=YggdrasilGrowth.FACTORY.deserializer().apply(tag,h.getLevel().registryAccess());
        h.assertTrue(restored.at(p).radius==90&&restored.at(p).index==123&&restored.at(p).side==1&&restored.at(p).busy,"Mid-pair resume retains exact cursor");
        h.assertTrue(restored.at(p).blueprintVersion==26&&restored.at(p).heart().equals(p.offset(-4,95,2)),"Unversioned save keeps original structure and heart");
        row.putInt("Blueprint",26);
        h.assertTrue(restored.save(new CompoundTag(),h.getLevel().registryAccess()).equals(tag),"Full cursor NBT roundtrip");
        h.setBlock(4,1,4,YggdrasilRegistration.HEARTCORE.get());var heart=(YggdrasilHeartcoreBlockEntity)h.getBlockEntity(new BlockPos(4,1,4));
        h.assertTrue(!heart.growing()&&!heart.formed(),"Hand-placed heart never creates a tree");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=20000)
    public static void yggGrowthRealFullTreeAndRepair(GameTestHelper h){
        var level=h.getLevel();var p=new BlockPos(h.absolutePos(new BlockPos(0,0,0)).getX()+500,80,h.absolutePos(new BlockPos(0,0,0)).getZ()+500);
        level.setChunkForced(p.getX()>>4,p.getZ()>>4,true);level.getChunkAt(p);
        level.setBlock(p.below(),Blocks.DIRT.defaultBlockState(),3);level.setBlock(p,YggdrasilRegistration.SAPLING.get().defaultBlockState(),3);
        var data=YggdrasilGrowth.get(level);var t=data.at(p);h.assertTrue(t!=null&&YggdrasilGrowth.heightFits(level,p),"Valid real planting");
        var layer=YggdrasilBlueprint.layer(1);var a=p.offset(layer.x()[0],1,layer.z()[0]);level.getChunkAt(a);level.setBlock(a,Blocks.WATER.defaultBlockState(),2);
        var b=p.offset(layer.x()[1],1,layer.z()[1]);level.getChunkAt(b);level.setBlock(b,Blocks.BEDROCK.defaultBlockState(),2);
        var chest=p.offset(layer.x()[2],1,layer.z()[2]);level.getChunkAt(chest);level.setBlock(chest,Blocks.CHEST.defaultBlockState(),2);
        ((net.minecraft.world.level.block.entity.ChestBlockEntity)level.getBlockEntity(chest)).setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,64));
        h.runAfterDelay(199,()->h.assertTrue(level.getBlockState(a).is(Blocks.WATER)&&t.radius==0,"Ten-second quiet delay"));
        final int[] stage={0};final long[] repairAt={0};final boolean[] sawRepair={false};
        final boolean[] checkedFirstPair={false},checkedGrowingHeart={false};
        h.assertTrue(t.blueprintVersion==32&&t.heart().equals(p.offset(-2,32,0)),"New planting uses small blueprint");
        h.onEachTick(()->{
            if(h.getTick()%500==0)System.out.println("YGG_PROGRESS tick="+h.getTick()+" stage="+t.stage+" radius="+t.radius+" side="+t.side+" index="+t.index+" registered="+(data.at(p)==t)+" sapling="+level.getBlockState(p)+" time="+level.getGameTime()+" next="+t.next);
            // Exercise every real block operation but advance idle deadlines in this
            // independent stress fixture; cadence itself is checked before advancing.
            if(t.stage==0&&h.getTick()>200&&!t.busy){h.assertTrue(t.next<=level.getGameTime()+20,"One-second layer cadence");t.next=level.getGameTime();}
            if(t.radius>=2&&!checkedFirstPair[0]){
                checkedFirstPair[0]=true;
                for(int y:new int[]{1,-1}){var pair=YggdrasilBlueprint.layer(y);for(int i=0;i<pair.size();i++){
                    var pos=p.offset(pair.x()[i],y,pair.z()[i]);h.assertTrue(level.getBlockState(pos)==YggdrasilBlueprint.state(pair.kind()[i]),"Entire +1/-1 layer filled");
                }}
                h.assertTrue(level.getBlockEntity(chest)==null,"Obstructing block entity replaced without preserving stale container");
            }
            if(t.stage==0&&t.radius>33&&!checkedGrowingHeart[0]){
                checkedGrowingHeart[0]=true;
                h.assertTrue(((YggdrasilHeartcoreBlockEntity)level.getBlockEntity(t.heart())).growing(),"Growing heart unformed until full tree");
                h.assertTrue(t.scanY==75,"No missing-structure scan during initial growth");
            }
            if(stage[0]==0&&t.stage==YggdrasilGrowth.FORMED){
                h.assertTrue(!level.getBlockState(p).is(YggdrasilRegistration.SAPLING.get()),"Sapling consumed only after growth");
                h.assertTrue(level.getBlockState(p).is(YggdrasilRegistration.ROOT.get()),"Sapling becomes connecting root instead of an air hole");
                h.assertTrue(level.getBlockState(a)==YggdrasilBlueprint.state(layer.kind()[0])&&level.getBlockState(b)==YggdrasilBlueprint.state(layer.kind()[1]),"Water and bedrock replaced");
                h.assertTrue(level.getBlockEntity(t.heart()) instanceof YggdrasilHeartcoreBlockEntity heart&&heart.formed(),"Heart forms multiblock");
                var saved=data.save(new CompoundTag(),level.registryAccess());var restored=YggdrasilGrowth.FACTORY.deserializer().apply(saved,level.registryAccess());
                h.assertTrue(restored.at(p).stage==1,"Completed lifecycle reload");
                h.assertTrue(checkedGrowingHeart[0],"Growing heart was checked before completion");
                int checked=0;for(int y=-46;y<=75;y++){var full=YggdrasilBlueprint.layer(y);for(int i=0;i<full.size();i++){
                    var pos=p.offset(full.x()[i],y,full.z()[i]);h.assertTrue(level.getBlockState(pos)==YggdrasilBlueprint.state(full.kind()[i]),"Full blueprint exact "+pos);checked++;
                }}
                System.out.println("YGG_COMPLETE verified="+checked+" initialLayers="+t.radius);
                // Damage actual blueprint cells near the top and bottom.
                var up=YggdrasilBlueprint.layer(73);var lo=YggdrasilBlueprint.layer(-43);
                int ui=0;while(up.kind()[ui]==0)ui++;int li=0;while(lo.kind()[li]==0)li++;
                damageTop=p.offset(up.x()[ui],73,up.z()[ui]);damageBottom=p.offset(lo.x()[li],-43,lo.z()[li]);
                level.getChunkAt(damageTop);level.getChunkAt(damageBottom);level.setBlock(damageTop,Blocks.AIR.defaultBlockState(),2);level.setBlock(damageBottom,Blocks.AIR.defaultBlockState(),2);
                level.setBlock(t.heart(),Blocks.AIR.defaultBlockState(),2);
                h.assertTrue(t.next==level.getGameTime()+1200,"First detection exactly one minute after formation");
                t.next=level.getGameTime()+40;repairAt[0]=t.next;stage[0]=1;
            }else if(stage[0]==1){
                if(level.getGameTime()<repairAt[0])h.assertTrue(t.stage==1,"No early missing-block detection");
                if(t.stage==YggdrasilGrowth.REPAIR){
                    sawRepair[0]=true;
                    if(level.getBlockEntity(t.heart()) instanceof YggdrasilHeartcoreBlockEntity heart)h.assertTrue(heart.growing(),"Restored heart marks yellow status during repair");
                    if(!level.getBlockState(damageTop).isAir()&&level.getBlockState(damageBottom).isAir())topFirst=true;
                    if(t.index==0)t.next=level.getGameTime();
                }
                if(sawRepair[0]&&t.stage==1){
                    h.assertTrue(topFirst&&!level.getBlockState(damageTop).isAir()&&!level.getBlockState(damageBottom).isAir(),"Repair highest to lowest complete");
                    h.assertTrue(!((YggdrasilHeartcoreBlockEntity)level.getBlockEntity(t.heart())).growing(),"Status clears after repair");
                    level.setChunkForced(p.getX()>>4,p.getZ()>>4,false);h.succeed();stage[0]=2;
                }
            }
        });
    }
    private static BlockPos damageTop,damageBottom;
    private static boolean topFirst;

    @GameTest(template="empty",timeoutTicks=100)
    public static void yggThirdHeightLimitsAndVersionedSave(GameTestHelper h){
        var level=h.getLevel();int bottom=level.getMinBuildHeight()+46,top=level.getMaxBuildHeight()-76;
        h.assertTrue(YggdrasilGrowth.heightFits(level,new BlockPos(0,bottom,0))&&YggdrasilGrowth.heightFits(level,new BlockPos(0,top,0)),"Both exact height limits fit");
        h.assertTrue(!YggdrasilGrowth.heightFits(level,new BlockPos(0,bottom-1,0))&&!YggdrasilGrowth.heightFits(level,new BlockPos(0,top+1,0)),"One block outside pauses");
        var tag=new CompoundTag();var rows=new ListTag();var row=new CompoundTag();var p=new BlockPos(10000,80,10000);
        row.putLong("Origin",p.asLong());row.putLong("Next",700);row.putInt("Stage",0);row.putInt("Radius",32);row.putInt("Side",1);row.putInt("Index",123);row.putInt("ScanY",75);row.putBoolean("Busy",true);row.putInt("Blueprint",32);rows.add(row);tag.put("Trees",rows);
        var data=YggdrasilGrowth.FACTORY.deserializer().apply(tag,level.registryAccess());
        h.assertTrue(data.at(p).blueprintVersion==32&&data.forHeart(p.offset(-2,32,0))==data.at(p),"Small save and heart lookup preserve version");
        h.assertTrue(data.save(new CompoundTag(),level.registryAccess()).equals(tag),"Small cursor NBT roundtrip");h.succeed();
    }

    @GameTest(template="empty",timeoutTicks=100)
    public static void yggLegacyRealTopLayerRepair(GameTestHelper h){
        var level=h.getLevel();var p=new BlockPos(3000,80,3000);
        level.getChunkAt(p);level.setChunkForced(p.getX()>>4,p.getZ()>>4,true);
        var rows=new ListTag();var row=new CompoundTag();row.putLong("Origin",p.asLong());row.putInt("Stage",3);row.putInt("ScanY",225);rows.add(row);
        var tag=new CompoundTag();tag.put("Trees",rows);
        var data=YggdrasilGrowth.FACTORY.deserializer().apply(tag,level.registryAccess());var t=data.at(p);
        var top=YggdrasilBlueprint.layer(225,26);
        for(int i=0;i<top.size();i++){var target=p.offset(top.x()[i],225,top.z()[i]);level.getChunkAt(target);level.setBlock(target,Blocks.AIR.defaultBlockState(),2);}
        data.advance(level);
        h.assertTrue(t.blueprintVersion==26&&t.scanY==224,"Legacy repair uses original top layer outside small bounds");
        for(int i=0;i<top.size();i++)h.assertTrue(level.getBlockState(p.offset(top.x()[i],225,top.z()[i]))==YggdrasilBlueprint.state(top.kind()[i]),"Legacy real layer restored exactly");
        level.setChunkForced(p.getX()>>4,p.getZ()>>4,false);h.succeed();
    }
}

