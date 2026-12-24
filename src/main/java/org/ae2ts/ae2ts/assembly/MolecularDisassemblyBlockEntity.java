package org.ae2ts.ae2ts.assembly;

import java.util.*;
import Item.ModItem;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.*;

public final class MolecularDisassemblyBlockEntity extends BlockEntity implements MenuProvider {
    public static final int STEP_TICKS=8, MAX_PARTICLES=256;
    public record Flow(ItemStack icon,int x,int y,Direction direction,int oldX,int oldY,long moved){}
    private static final class Particle {
        ItemStack item;int x,y,oldX,oldY;Direction direction;long moved;
        Particle(ItemStack item,int x,int y,Direction direction){this.item=item;this.x=this.oldX=x;this.y=this.oldY=y;this.direction=direction;}
    }
    private final List<Particle> particles=new ArrayList<>();
    private final int[] sideModes=new int[4]; // input, output, disabled; clockwise from front
    private final ItemStackHandler output=new ItemStackHandler(52){protected void onContentsChanged(int slot){setChanged();}};
    private final ItemStackHandler legacy=new ItemStackHandler(169);
    private int clock;
    public final net.minecraft.world.inventory.ContainerData data=new net.minecraft.world.inventory.ContainerData(){
        public int get(int i){return i>=0&&i<4?sideModes[i]:0;}public void set(int i,int v){}public int getCount(){return 4;}
    };
    public MolecularDisassemblyBlockEntity(BlockPos pos,BlockState state){super(MolecularDisassemblyRegistration.ENTITY.get(),pos,state);}
    public List<Flow> activeFlows(){return particles.stream().map(p->new Flow(p.item.copy(),p.x,p.y,p.direction,p.oldX,p.oldY,p.moved)).toList();}
    public int sideMode(int side){return side>=0&&side<4?sideModes[side]:2;}
    public boolean acceptsInputFrom(Direction d){return mode(d)==0;}
    public boolean allowsOutputTo(Direction d){return mode(d)==1;}
    public void cycleSideMode(int side){if(side>=0&&side<4){sideModes[side]=(sideModes[side]+1)%3;setChanged();}}
    public Direction sideDirection(int side){var front=getBlockState().getValue(MolecularDisassemblyBlock.FACING);return switch(side){case 1->front.getClockWise();case 2->front.getOpposite();case 3->front.getCounterClockWise();default->front;};}
    private int index(Direction d){if(d==null||!d.getAxis().isHorizontal())return -1;for(int i=0;i<4;i++)if(sideDirection(i)==d)return i;return -1;}
    private int mode(Direction d){int i=index(d);return i<0?-1:sideModes[i];}
    private void enter(ItemStack stack,Direction side){
        int lane=4+level.random.nextInt(5);
        int x=side==Direction.WEST?0:side==Direction.EAST?12:lane;
        int y=side==Direction.NORTH?0:side==Direction.SOUTH?12:lane;
        var p=new Particle(stack.copyWithCount(1),x,y,side.getOpposite());p.moved=level.getGameTime();particles.add(p);
    }
    public IItemHandler itemHandler(Direction side){
        int face=index(side);if(face<0)return null;
        return new IItemHandler(){
            public int getSlots(){return 13;}
            public ItemStack getStackInSlot(int slot){return mode(side)==1?output.getStackInSlot(face*13+slot).copy():ItemStack.EMPTY;}
            public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){
                if(mode(side)!=0||stack.isEmpty()||level==null||slot<0||slot>=13)return stack;
                int count=Math.min(stack.getCount(),MAX_PARTICLES-particles.size());
                if(!simulate&&count>0){for(int i=0;i<count;i++)enter(stack,side);setChanged();}
                return stack.copyWithCount(stack.getCount()-count);
            }
            public ItemStack extractItem(int slot,int amount,boolean simulate){return mode(side)==1?output.extractItem(face*13+slot,amount,simulate):ItemStack.EMPTY;}
            public int getSlotLimit(int slot){return 64;}
            public boolean isItemValid(int slot,ItemStack stack){return mode(side)==0;}
        };
    }
    public static void tick(net.minecraft.world.level.Level level,BlockPos pos,BlockState state,MolecularDisassemblyBlockEntity be){be.tick();}
    private void tick(){
        if(level==null||level.isClientSide)return;
        if(++clock<STEP_TICKS)return;clock=0;
        // Preserve stock from the previous preview implementation without inventing new material.
        for(int i=0;i<legacy.getSlots()&&particles.size()<MAX_PARTICLES;i++)if(!legacy.getStackInSlot(i).isEmpty())enter(legacy.extractItem(i,1,false),Direction.NORTH);
        boolean changed=!particles.isEmpty();var alive=new ArrayList<Particle>();
        for(var p:particles){
            p.oldX=p.x;p.oldY=p.y;p.moved=level.getGameTime();
            int nx=p.x+p.direction.getStepX(),ny=p.y+p.direction.getStepZ();
            if(nx<0||nx>12||ny<0||ny>12){
                if(mode(p.direction)==1&&emit(p))continue;
                p.direction=p.direction.getOpposite();nx=p.x+p.direction.getStepX();ny=p.y+p.direction.getStepZ();
            }
            p.x=nx;p.y=ny;alive.add(p);
        }
        particles.clear();particles.addAll(alive);
        var reacted=Collections.newSetFromMap(new IdentityHashMap<Particle,Boolean>());
        for(int i=0;i<particles.size();i++)for(int j=i+1;j<particles.size();j++){
            var a=particles.get(i);var b=particles.get(j);if(reacted.contains(a)||reacted.contains(b))continue;
            boolean meets=a.x==b.x&&a.y==b.y||a.oldX==b.x&&a.oldY==b.y&&b.oldX==a.x&&b.oldY==a.y;
            if(!meets)continue;
            Particle singularity=a.item.is(appeng.core.definitions.AEItems.SINGULARITY.asItem())?a:b.item.is(appeng.core.definitions.AEItems.SINGULARITY.asItem())?b:null;
            if(singularity==null)continue;var reagent=singularity==a?b:a;
            boolean snow=reagent.item.is(Items.SNOWBALL),magma=reagent.item.is(Items.MAGMA_CREAM);if(!snow&&!magma)continue;
            singularity.item=new ItemStack(snow?ModItem.ANION.get():ModItem.CATION.get());
            reagent.item=new ItemStack(Items.SLIME_BALL);
            a.direction=a.direction.getCounterClockWise();b.direction=b.direction.getCounterClockWise();
            reacted.add(a);reacted.add(b);
        }
        if(changed)setChanged();
        // Push only the output buffer belonging to this face. Blocked destinations retain all stock.
        for(int face=0;face<4;face++)if(sideModes[face]==1){var side=sideDirection(face);var target=worldPosition.relative(side);
            if(!level.hasChunkAt(target))continue;
            var handler=level.getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,target,side.getOpposite());
            if(handler==null)continue;
            for(int slot=face*13;slot<face*13+13;slot++){
                var stack=output.getStackInSlot(slot);if(stack.isEmpty())continue;
                var left=ItemHandlerHelper.insertItemStacked(handler,stack.copy(),false);
                int sent=stack.getCount()-left.getCount();if(sent>0)output.extractItem(slot,sent,false);
            }
        }
    }
    private boolean emit(Particle p){
        var left=p.item.copy();int face=index(p.direction);
        for(int slot=face*13;slot<face*13+13&&!left.isEmpty();slot++)left=output.insertItem(slot,left,false);
        return left.isEmpty();
    }
    public void dropContents(){
        if(level==null||level.isClientSide)return;
        for(var p:particles)net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5,p.item);
        for(var inv:List.of(output,legacy))for(int i=0;i<inv.getSlots();i++)net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5,inv.getStackInSlot(i));
        particles.clear();
    }
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.saveAdditional(tag,registries);tag.putIntArray("SideModesV2",sideModes.clone());tag.put("Output",output.serializeNBT(registries));tag.put("Inventory",legacy.serializeNBT(registries));tag.putInt("Clock",clock);
        var list=new ListTag();for(var p:particles){var t=new CompoundTag();t.put("Item",p.item.save(registries));t.putInt("X",p.x);t.putInt("Y",p.y);t.putInt("Direction",p.direction.get3DDataValue());list.add(t);}tag.put("Particles",list);
    }
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){
        super.loadAdditional(tag,registries);int packed=tag.getByte("SideModes")&15;for(int i=0;i<4;i++)sideModes[i]=(packed>>>i)&1;
        var modes=tag.getIntArray("SideModesV2");if(modes.length==4)for(int i=0;i<4;i++)sideModes[i]=Math.clamp(modes[i],0,2);
        if(tag.contains("Inventory"))legacy.deserializeNBT(registries,tag.getCompound("Inventory"));if(tag.contains("Output"))output.deserializeNBT(registries,tag.getCompound("Output"));
        clock=Math.clamp(tag.getInt("Clock"),0,STEP_TICKS-1);particles.clear();
        for(var raw:tag.getList("Particles",10)){var t=(CompoundTag)raw;var item=ItemStack.parseOptional(registries,t.getCompound("Item"));var direction=Direction.from3DDataValue(t.getInt("Direction"));
            if(!item.isEmpty()&&direction.getAxis().isHorizontal())particles.add(new Particle(item,Math.clamp(t.getInt("X"),0,12),Math.clamp(t.getInt("Y"),0,12),direction));}
    }
    public Component getDisplayName(){return Component.translatable("block.ae2ts.molecular_disassembly_workbench");}
    public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){return new MolecularDisassemblyMenu(id,inventory,this);}
}
