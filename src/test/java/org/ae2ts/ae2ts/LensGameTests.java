package org.ae2ts.ae2ts;

import Item.ModItem;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.ShimmeringSupportRegistration;
import org.ae2ts.ae2ts.lens.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class LensGameTests {
    private static final net.minecraft.world.level.block.state.properties.IntegerProperty LIGHT=GravitationalLensBlock.LIGHT;
    private static BlockPos root(GameTestHelper h){h.getLevel().setDayTime(6000);return h.absolutePos(new BlockPos(2,30,2));}
    private static void lens(GameTestHelper h,BlockPos p,Direction.Axis a){
        var l=h.getLevel();var d=Direction.get(Direction.AxisDirection.POSITIVE,a);
        l.setBlock(p.relative(d),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
        l.setBlock(p.relative(d.getOpposite()),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
        l.setBlock(p,LensRegistration.LENS.get().defaultBlockState().setValue(GravitationalLensBlock.AXIS,a),3);
    }
    private static LensBlockEntity be(GameTestHelper h,BlockPos p){return (LensBlockEntity)h.getLevel().getBlockEntity(p);}
    @GameTest(template="empty",batch="lensDrops",timeoutTicks=80)
    public static void playerBreakAndUnmountKeepExactLensCount(GameTestHelper h){
        var player=GameTestPlayers.create(h);var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,30,2));var area=new AABB(p).inflate(4);
        try{
            player.setGameMode(GameType.SURVIVAL);
            for(boolean shimmer:new boolean[]{false,true})for(boolean legacy:new boolean[]{false,true})for(boolean unmount:new boolean[]{false,true}){
                for(var e:l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area))e.discard();
                player.getInventory().clearContent();player.setShiftKeyDown(unmount);
                var support=ShimmeringSupportRegistration.BLOCK.get();var block=shimmer?LensRegistration.SHIMMERING.get():LensRegistration.LENS.get();
                l.setBlock(p.east(),support.defaultBlockState(),3);if(!legacy)l.setBlock(p.west(),support.defaultBlockState(),3);
                var state=block.defaultBlockState().setValue(GravitationalLensBlock.MOUNTED,legacy);l.setBlock(p,state,3);
                if(unmount)state.useWithoutItem(l,player,new BlockHitResult(Vec3.atCenterOf(p),Direction.UP,p,false));
                else h.assertTrue(player.gameMode.destroyBlock(p),"Real survival player destroys lens");
                int total=player.getInventory().countItem(block.asItem())+l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area).stream().filter(e->e.getItem().is(block.asItem())).mapToInt(e->e.getItem().getCount()).sum();
                h.assertTrue(total==1,"Player break or unmount returns exactly one lens: "+shimmer+"/"+legacy+"/"+unmount+" got "+total);
                if(unmount)h.assertTrue(legacy?l.getBlockState(p).is(support):l.getBlockState(p).isAir(),"Unmount restores correct centre");
                l.removeBlock(p,false);l.removeBlock(p.east(),false);l.removeBlock(p.west(),false);
            }
        }finally{l.getServer().getPlayerList().remove(player);}h.succeed();
    }
    @GameTest(template="empty",batch="lensDrops",timeoutTicks=80)
    public static void actualDestructionDropsExactlyOneLens(GameTestHelper h){
        var l=h.getLevel();var p=h.absolutePos(new BlockPos(2,30,2));var area=new AABB(p).inflate(4);
        for(boolean shimmer:new boolean[]{false,true})for(boolean legacy:new boolean[]{false,true})
        for(var axis:new Direction.Axis[]{Direction.Axis.X,Direction.Axis.Z})for(int mode=0;mode<4;mode++){
            for(var e:l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area))e.discard();
            var d=Direction.get(Direction.AxisDirection.POSITIVE,axis);var support=ShimmeringSupportRegistration.BLOCK.get();
            l.setBlock(p.relative(d),support.defaultBlockState(),3);
            if(!legacy)l.setBlock(p.relative(d.getOpposite()),support.defaultBlockState(),3);
            var block=shimmer?LensRegistration.SHIMMERING.get():LensRegistration.LENS.get();
            l.setBlock(p,block.defaultBlockState().setValue(GravitationalLensBlock.MOUNTED,legacy).setValue(GravitationalLensBlock.AXIS,axis),3);
            String label="shimmer="+shimmer+" legacy="+legacy+" axis="+axis+" mode="+mode;
            if(mode==0)l.destroyBlock(p,true);
            else if(mode==3){
                var explosion=new Explosion(l,null,p.getX(),p.getY(),p.getZ(),2,false,Explosion.BlockInteraction.DESTROY);
                var target=p.relative(d);l.getBlockState(target).onExplosionHit(l,target,explosion,(stack,pos)->Block.popResource(l,pos,stack));
                l.getBlockState(p).onExplosionHit(l,p,explosion,(stack,pos)->Block.popResource(l,pos,stack));
            }else {l.destroyBlock(p.relative(d),true);if(mode==2&&!legacy)l.destroyBlock(p.relative(d.getOpposite()),true);}
            var drops=l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area);
            int lenses=drops.stream().filter(e->e.getItem().is(block.asItem())).mapToInt(e->e.getItem().getCount()).sum();
            int posts=drops.stream().filter(e->e.getItem().is(support.asItem())).mapToInt(e->e.getItem().getCount()).sum();
            h.assertTrue(lenses==1,"Actual destruction must drop one lens, got "+lenses+" "+label);
            int expectedPosts=mode==0?(legacy?1:0):mode==3&&legacy?2:mode==2&&!legacy?2:1;
            h.assertTrue(posts==expectedPosts,"Actual support drops "+posts+" expected "+expectedPosts+" "+label);
            l.removeBlock(p,false);l.removeBlock(p.relative(d),false);l.removeBlock(p.relative(d.getOpposite()),false);
        }h.succeed();
    }
    @GameTest(template="empty",batch="lensDrops",timeoutTicks=60)
    public static void missedSupportUpdateTickerDropsOnce(GameTestHelper h){
        var l=h.getLevel();var base=h.absolutePos(new BlockPos(2000,30,2000));int i=0;
        for(boolean shimmer:new boolean[]{false,true})for(boolean legacy:new boolean[]{false,true}){
            var p=base.east(i++*10);l.setChunkForced(p.getX()>>4,p.getZ()>>4,true);l.getChunkAt(p);
            var support=ShimmeringSupportRegistration.BLOCK.get().defaultBlockState();
            l.setBlock(p.east(),support,3);if(!legacy)l.setBlock(p.west(),support,3);
            l.setBlock(p,(shimmer?LensRegistration.SHIMMERING.get():LensRegistration.LENS.get()).defaultBlockState().setValue(GravitationalLensBlock.MOUNTED,legacy),3);
            l.setBlock(p.east(),Blocks.AIR.defaultBlockState(),18);
        }
        h.runAfterDelay(12,()->h.succeedWhen(()->{
            h.assertTrue(l.getGameTime()%5==0,"Wait for lens ticker interval");
            int index=0;for(boolean shimmer:new boolean[]{false,true})for(boolean legacy:new boolean[]{false,true}){
                var p=base.east(index++*10);var item=(shimmer?LensRegistration.SHIMMERING.get():LensRegistration.LENS.get()).asItem();
                if(l.getBlockEntity(p) instanceof LensBlockEntity lens)LensBlockEntity.tick(l,p,l.getBlockState(p),lens);
                int n=l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(p).inflate(4)).stream().filter(e->e.getItem().is(item)).mapToInt(e->e.getItem().getCount()).sum();
                h.assertTrue(n==1&&!LensBeam.lens(l.getBlockState(p)),"Ticker fallback returns exactly one lens: "+shimmer+"/"+legacy+" got "+n);
            }
        }));
    }
    private static void lit(GameTestHelper h,BlockPos p,int n){
        var s=h.getLevel().getBlockState(p);
        h.assertTrue(s.is(LensRegistration.LIGHT.get())&&s.getValue(LIGHT)==n,"Real beam emission at "+p+" expected "+n+" got "+s+" computed="+LensBeam.lightAt(h.getLevel(),p));
    }
    @GameTest(template="empty",timeoutTicks=60)
    public static void realItemPlacementRequiresOneBlockGap(GameTestHelper h){
        var l=h.getLevel();var base=root(h);var player=FakePlayerFactory.getMinecraft(l);
        int index=0;
        for(boolean shimmer:new boolean[]{false,true})for(var d:Direction.Plane.HORIZONTAL){
            var p=base.east(index++*8);l.getChunkAt(p);l.getChunkAt(p.relative(d,2));
            var item=shimmer?ModItem.SHIMMERING_LENS.get():ModItem.GRAVITATIONAL_LENS.get();var stack=new ItemStack(item,4);player.setItemInHand(InteractionHand.MAIN_HAND,stack);
            player.setPos(Vec3.atCenterOf(p.south(3)));
            var support=ShimmeringSupportRegistration.BLOCK.get().defaultBlockState();l.setBlock(p,support,3);
            var hit=new BlockHitResult(Vec3.atCenterOf(p),d,p,false);
            h.assertTrue(!item.useOn(new net.minecraft.world.item.context.UseOnContext(player,InteractionHand.MAIN_HAND,hit)).consumesAction(),"Reject single support");
            l.setBlock(p.relative(d),support,3);
            h.assertTrue(!item.useOn(new net.minecraft.world.item.context.UseOnContext(player,InteractionHand.MAIN_HAND,hit)).consumesAction(),"Reject adjacent supports");
            l.setBlock(p.relative(d,2),support,3);
            h.assertTrue(!item.useOn(new net.minecraft.world.item.context.UseOnContext(player,InteractionHand.MAIN_HAND,hit)).consumesAction(),"Reject occupied centre without consumption");
            l.removeBlock(p.relative(d),false);
            h.assertTrue(item.useOn(new net.minecraft.world.item.context.UseOnContext(player,InteractionHand.MAIN_HAND,hit)).consumesAction(),"Install from every inner face");
            var center=p.relative(d);var state=l.getBlockState(center);
            h.assertTrue(LensBeam.lens(state)&&!state.getValue(GravitationalLensBlock.MOUNTED)&&state.getValue(GravitationalLensBlock.AXIS)==d.getAxis(),"Lens occupies centre block with zero beam offset");
            h.assertTrue(stack.getCount()==3&&l.getBlockState(p).is(support.getBlock())&&l.getBlockState(p.relative(d,2)).is(support.getBlock()),"Consume one lens and retain both supports");
            var drops=Block.getDrops(state,l,center,l.getBlockEntity(center));
            h.assertTrue(drops.stream().filter(x->x.is(item)).mapToInt(ItemStack::getCount).sum()==1&&drops.stream().noneMatch(x->x.is(ShimmeringSupportRegistration.ITEM.get())),"Break returns one lens without duplicating support");
            h.assertTrue(!item.useOn(new net.minecraft.world.item.context.UseOnContext(player,InteractionHand.MAIN_HAND,hit)).consumesAction(),"Reject occupied lens centre");
            player.setShiftKeyDown(true);player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            h.assertTrue(state.useWithoutItem(l,player,new BlockHitResult(Vec3.atCenterOf(center),d,center,false)).consumesAction(),"Sneak removes centre lens");
            h.assertTrue(l.getBlockState(center).isAir()&&l.getBlockState(p).is(support.getBlock())&&l.getBlockState(p.relative(d,2)).is(support.getBlock()),"Unmount empties centre while retaining posts");
            player.setShiftKeyDown(false);
            l.removeBlock(p,false);l.removeBlock(p.relative(d,2),false);
        }h.succeed();
    }
    @GameTest(template="empty",batch="lensDay",timeoutTicks=90)
    public static void daylightCreatesFifteenRealLightLevels(GameTestHelper h){
        var p=root(h);lens(h,p,Direction.Axis.X);
        h.succeedWhen(()->{
            h.assertTrue(be(h,p).brightness()==15&&be(h,p).length()==15,"Power 16 reaches 15 cells, capped at block light 15");
            for(int i=1;i<=15;i++)lit(h,p.below(i),16-i);
            h.assertTrue(h.getLevel().getBlockState(p.below(16)).isAir(),"No beam at zero strength");
            h.assertTrue(h.getLevel().getBrightness(LightLayer.BLOCK,p.below(3))>=12,"Actual Minecraft light engine receives the emitted light");
            h.assertTrue(LensRegistration.LIGHT.get().asItem()==Items.AIR,"No obtainable light marker item");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void relayKeepsAttenuatingAndExpiresAtZero(GameTestHelper h){
        var p=root(h);lens(h,p,Direction.Axis.X);lens(h,p.below(8),Direction.Axis.Z);lens(h,p.below(12),Direction.Axis.X);
        h.runAfterDelay(12,()->{
            h.assertTrue(be(h,p).length()==8&&be(h,p).relay(),"First lens focuses at relay within ten");
            h.assertTrue(be(h,p.below(8)).brightness()==8,"Eight-block relay retains 8 instead of resetting to 16");
            h.assertTrue(be(h,p.below(12)).brightness()==4,"Second relay retains 4");
            lit(h,p.below(13),3);lit(h,p.below(14),2);lit(h,p.below(15),1);
            h.assertTrue(!h.getLevel().getBlockState(p.below(16)).is(LensRegistration.LIGHT.get()),"Zero brightness stops beam");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void outOfRangeLensCannotRestartSunlight(GameTestHelper h){
        var p=root(h);lens(h,p,Direction.Axis.X);lens(h,p.below(16),Direction.Axis.Z);
        h.runAfterDelay(12,()->{
            h.assertTrue(be(h,p.below(16)).brightness()==0,"Lens sixteen blocks below cannot receive or become a new sunlight source");
            h.assertTrue(!h.getLevel().getBlockState(p.below(17)).is(LensRegistration.LIGHT.get()),"No downstream phantom light");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=130)
    public static void obstructionAndRoofStopAndRestoreLight(GameTestHelper h){
        var p=root(h);lens(h,p,Direction.Axis.X);lens(h,p.below(8),Direction.Axis.Z);
        h.runAfterDelay(12,()->{lit(h,p.below(9),7);h.getLevel().setBlock(p.below(3),Blocks.STONE.defaultBlockState(),3);});
        h.runAfterDelay(24,()->{
            h.assertTrue(h.getLevel().getBlockState(p.below(3)).is(Blocks.STONE),"Never overwrite the obstruction");
            h.assertTrue(be(h,p.below(8)).brightness()==0,"Blocked relay turns off");
            for(int d=4;d<=15;d++)h.assertTrue(!h.getLevel().getBlockState(p.below(d)).is(LensRegistration.LIGHT.get()),"Obstruction clears downstream light "+d);
            h.getLevel().removeBlock(p.below(3),false);
        });
        h.runAfterDelay(36,()->{lit(h,p.below(9),7);h.getLevel().setBlock(p.above(2),Blocks.GLASS.defaultBlockState(),3);});
        h.runAfterDelay(48,()->{
            h.assertTrue(be(h,p).brightness()==0,"Roof blocks direct incident light, even a transparent placed block");
            h.assertTrue(!h.getLevel().getBlockState(p.below()).is(LensRegistration.LIGHT.get()),"Roof clears illumination");
            h.getLevel().removeBlock(p.above(2),false);
        });
        h.runAfterDelay(60,()->{lit(h,p.below(9),7);h.succeed();});
    }
    @GameTest(template="empty",batch="lensNight",timeoutTicks=90)
    public static void nightRemovesSourceRelayAndIllumination(GameTestHelper h){
        var p=root(h);lens(h,p,Direction.Axis.X);lens(h,p.below(6),Direction.Axis.Z);
        h.runAfterDelay(12,()->{lit(h,p.below(7),9);h.getLevel().setDayTime(18000);});
        h.runAfterDelay(28,()->{
            h.assertTrue(be(h,p).brightness()==0&&be(h,p.below(6)).brightness()==0,"Night switches off source and relay");
            for(int i=1;i<=15;i++)h.assertTrue(!h.getLevel().getBlockState(p.below(i)).is(LensRegistration.LIGHT.get()),"Night leaves no light cells "+i);
            h.getLevel().setDayTime(6000);h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void supportRemovalAndOrphanTicksCleanUp(GameTestHelper h){
        var p=root(h);lens(h,p,Direction.Axis.X);
        var orphan=p.east(4).below(4);
        h.getLevel().setBlock(orphan,LensRegistration.LIGHT.get().defaultBlockState().setValue(LIGHT,14),3);
        h.runAfterDelay(12,()->{
            h.assertTrue(!h.getLevel().getBlockState(orphan).is(LensRegistration.LIGHT.get()),"Unowned saved marker cleans itself using scheduled tick");
            lit(h,p.below(),15);h.getLevel().removeBlock(p.east(),false);
        });
        h.runAfterDelay(24,()->{
            h.assertTrue(!h.getLevel().getBlockState(p).is(LensRegistration.LENS.get()),"Removing either post drops the lens");
            for(int d=1;d<=15;d++)h.assertTrue(!h.getLevel().getBlockState(p.below(d)).is(LensRegistration.LIGHT.get()),"No illumination after lens removal");h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=70)
    public static void waterAndOtherLightBlocksAreNeverReplaced(GameTestHelper h){
        var p=root(h);lens(h,p,Direction.Axis.X);
        h.getLevel().setBlock(p.below(4),Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL,4),3);
        h.getLevel().setBlock(p.east(4),Blocks.WATER.defaultBlockState(),3);lens(h,p.east(4).above(4),Direction.Axis.Z);
        h.runAfterDelay(16,()->{
            h.assertTrue(h.getLevel().getBlockState(p.below(4)).is(Blocks.LIGHT),"Preserve independently placed vanilla light");
            h.assertTrue(h.getLevel().getBlockState(p.east(4)).is(Blocks.WATER),"Never replace fluid");
            h.assertTrue(be(h,p).length()==3,"Opaque or occupied column stops before external light block");h.succeed();
        });
    }
    private static void mounted(GameTestHelper h,BlockPos p,Direction.Axis a){
        var d=Direction.get(Direction.AxisDirection.POSITIVE,a);var l=h.getLevel();
        l.setBlock(p.relative(d),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
        l.setBlock(p,LensRegistration.LENS.get().defaultBlockState().setValue(GravitationalLensBlock.AXIS,a).setValue(GravitationalLensBlock.MOUNTED,true),3);
    }
    @GameTest(template="empty",timeoutTicks=100)
    public static void adjacentColumnsRelayWithoutBlockingOrLosingPosts(GameTestHelper h){
        var p=root(h);var l=h.getLevel();
        for(int y=-14;y<=2;y++)for(int x=0;x<=1;x++)l.setBlock(p.offset(x,y,0),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
        mounted(h,p,Direction.Axis.X);mounted(h,p.below(8),Direction.Axis.X);
        h.runAfterDelay(12,()->{
            h.assertTrue(be(h,p).brightness()==15&&be(h,p).length()==8,"Two continuous columns do not block incident or focused light");
            h.assertTrue(be(h,p.below(8)).brightness()==8,"Boundary-aligned mounted relay still attenuates");
            for(int d=1;d<=7;d++)for(int x=0;x<=1;x++){
                var s=l.getBlockState(p.offset(x,-d,0));h.assertTrue(s.is(ShimmeringSupportRegistration.BLOCK.get())&&s.getValue(GravitationalLensBlock.LIGHT)==16-d,"Post preserved and lit in both beam columns");
            }
            l.removeBlock(p.east(),false);
        });
        h.runAfterDelay(24,()->{
            h.assertTrue(l.getBlockState(p).is(ShimmeringSupportRegistration.BLOCK.get()),"Loss of partner removes lens but preserves anchor post");
            h.assertTrue(be(h,p.below(8)).brightness()==15,"Exposed lower lens now receives direct sun along narrow posts");
            l.setBlock(p.below(8),ShimmeringSupportRegistration.BLOCK.get().defaultBlockState(),3);
        });
        h.runAfterDelay(36,()->{
            for(int d=1;d<=14;d++)for(int x=0;x<=1;x++){
                var s=l.getBlockState(p.offset(x,-d,0));h.assertTrue(s.is(ShimmeringSupportRegistration.BLOCK.get()),"Unmount never consumes column blocks");
                h.assertTrue(s.getValue(GravitationalLensBlock.LIGHT)==0,"Column illumination clears with final source");
            }h.succeed();
        });
    }
    @GameTest(template="empty",timeoutTicks=80)
    public static void tenBlockBoundaryAndSavedEntityState(GameTestHelper h){
        var p=root(h);lens(h,p,Direction.Axis.X);lens(h,p.below(10),Direction.Axis.Z);
        h.runAfterDelay(12,()->{
            h.assertTrue(be(h,p).relay()&&be(h,p).length()==10,"Relay exactly ten blocks away is accepted");
            h.assertTrue(be(h,p.below(10)).brightness()==6,"Ten-block distance leaves six brightness");
            lit(h,p.below(15),1);
            var saved=be(h,p).saveWithFullMetadata(h.getLevel().registryAccess());
            h.getLevel().removeBlockEntity(p);
            var restored=new LensBlockEntity(p,h.getLevel().getBlockState(p));
            restored.loadWithComponents(saved,h.getLevel().registryAccess());h.getLevel().setBlockEntity(restored);
            h.assertTrue(restored.length()==10&&restored.relay(),"Saved entity reload retains bounded display state");
            var unloaded=new BlockPos(20_000_000,100,20_000_000);
            boolean before=h.getLevel().hasChunkAt(unloaded);
            h.assertTrue(!before&&LensBeam.incoming(h.getLevel(),unloaded)==0&&!h.getLevel().hasChunkAt(unloaded),"Unloaded column never forces a chunk load");
        });
        h.runAfterDelay(24,()->{lit(h,p.below(15),1);h.succeed();});
    }
}
