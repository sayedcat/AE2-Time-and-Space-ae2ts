package org.ae2ts.ae2ts;

import net.minecraft.core.*;
import Item.ModItem;
import net.minecraft.nbt.*;
import net.minecraft.world.item.*;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.assembly.*;

@GameTestHolder("ae2ts_molecular") @PrefixGameTestTemplate(false)
public final class MolecularRulesGameTests {
    private static MolecularDisassemblyBlockEntity machine(GameTestHelper h){
        var pos=new BlockPos(1,2,1);h.setBlock(pos,Ae2ts.MOLECULAR_DISASSEMBLY_WORKBENCH.get());return (MolecularDisassemblyBlockEntity)h.getBlockEntity(pos);
    }
    private static CompoundTag particle(GameTestHelper h,ItemStack item,int x,int y,Direction direction){
        var t=new CompoundTag();t.put("Item",item.save(h.getLevel().registryAccess()));t.putInt("X",x);t.putInt("Y",y);t.putInt("Direction",direction.get3DDataValue());return t;
    }
    private static void step(GameTestHelper h,MolecularDisassemblyBlockEntity be){for(int i=0;i<8;i++)MolecularDisassemblyBlockEntity.tick(h.getLevel(),be.getBlockPos(),be.getBlockState(),be);}
    @GameTest(template="empty",timeoutTicks=20)
    public static void reactionsAndCounterClockwiseDirections(GameTestHelper h){
        var be=machine(h);
        for(boolean snow:new boolean[]{true,false}){
            var tag=new CompoundTag();var list=new ListTag();
            list.add(particle(h,appeng.core.definitions.AEItems.SINGULARITY.stack(),5,6,Direction.EAST));
            list.add(particle(h,new ItemStack(snow?Items.SNOWBALL:Items.MAGMA_CREAM),7,6,Direction.WEST));tag.put("Particles",list);
            be.loadWithComponents(tag,h.getLevel().registryAccess());step(h,be);var flows=be.activeFlows();
            h.assertTrue(flows.size()==2&&flows.get(0).icon().is(snow?ModItem.ANION.get():ModItem.CATION.get())&&flows.get(1).icon().is(Items.SLIME_BALL),"Each pair produces the correct ion and slime");
            h.assertTrue(flows.get(0).direction()==Direction.NORTH&&flows.get(1).direction()==Direction.SOUTH,"Each product turns counterclockwise relative to its own incoming direction");
            var saved=be.saveWithoutMetadata(h.getLevel().registryAccess());be.loadWithComponents(saved,h.getLevel().registryAccess());h.assertTrue(be.activeFlows().size()==2,"Real particles survive NBT");
        }h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=20)
    public static void boundariesExclusiveModesAndOutput(GameTestHelper h){
        var be=machine(h);var tag=new CompoundTag();var list=new ListTag();list.add(particle(h,new ItemStack(Items.DIAMOND),12,6,Direction.EAST));tag.put("Particles",list);be.loadWithComponents(tag,h.getLevel().registryAccess());
        step(h,be);h.assertTrue(be.activeFlows().getFirst().direction()==Direction.WEST,"Input boundary reflects particle");
        for(int i=0;i<4;i++)if(be.sideDirection(i)==Direction.EAST)be.cycleSideMode(i);
        tag=be.saveWithoutMetadata(h.getLevel().registryAccess());list=new ListTag();list.add(particle(h,new ItemStack(Items.DIAMOND),12,6,Direction.EAST));tag.put("Particles",list);be.loadWithComponents(tag,h.getLevel().registryAccess());step(h,be);
        var handler=be.itemHandler(Direction.EAST);h.assertTrue(be.activeFlows().isEmpty(),"Output edge removes moving particle");
        h.assertTrue(handler.insertItem(0,new ItemStack(Items.IRON_INGOT),false).getCount()==1,"Output cannot input");
        h.assertTrue(handler.extractItem(0,64,false).is(Items.DIAMOND),"Only arrived output can be extracted");
        for(int i=0;i<4;i++)if(be.sideDirection(i)==Direction.EAST)be.cycleSideMode(i);
        h.assertTrue(handler.extractItem(0,64,false).isEmpty()&&handler.insertItem(0,new ItemStack(Items.IRON_INGOT),false).getCount()==1,"Closed face forbids both directions");
        h.assertTrue(be.itemHandler(Direction.UP)==null&&be.itemHandler(Direction.DOWN)==null,"Vertical faces stay unavailable");h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=20)
    public static void realInputCentralLanesCapacityAndSimulation(GameTestHelper h){
        var be=machine(h);var handler=be.itemHandler(Direction.NORTH);
        handler.insertItem(0,new ItemStack(Items.STONE,64),true);h.assertTrue(be.activeFlows().isEmpty(),"Simulation never creates particles");
        for(int i=0;i<4;i++)h.assertTrue(handler.insertItem(0,new ItemStack(Items.STONE,64),false).isEmpty(),"Every accepted item has one physical particle");
        h.assertTrue(be.activeFlows().size()==256&&be.activeFlows().stream().allMatch(p->p.x()>=4&&p.x()<=8&&p.y()==0),"Input uses only central five lanes");
        h.assertTrue(!handler.insertItem(0,new ItemStack(Items.STONE),false).isEmpty(),"Full machine rejects input without loss");h.succeed();
    }
}
