package org.ae2ts.ae2ts.compat.create;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.util.*;

/** Per-batch ownership, shared only by the actual participating native crafters. */
public final class TimeCrafterTask {
    private final TimeCrafterState state;
    private BlockPos owner;
    private UUID ticket;
    private final List<BlockPos> members=new ArrayList<>();
    public TimeCrafterTask(TimeCrafterState state){this.state=state;}
    public boolean assigned(){return ticket!=null;}
    public boolean ownsBatch(){return assigned()&&owner.equals(state.host.getBlockEntity().getBlockPos())&&!members.isEmpty();}
    public TimeCrafterState provider(){
        if(!assigned())return null;
        var be=state.host.getBlockEntity();var level=be.getLevel();
        if(level==null||!level.hasChunkAt(owner))return null;
        if(level.getBlockEntity(owner) instanceof TimeCrafterHost host){
            var candidate=host.ae2ts$timeCrafter();
            if(candidate.installed()&&candidate.task.ownsBatch()&&ticket.equals(candidate.task.ticket))return candidate;
        }
        return null;
    }
    public void start(List<BlockEntity> grid){
        owner=state.host.getBlockEntity().getBlockPos().immutable();ticket=UUID.randomUUID();members.clear();
        for(var be:grid)members.add(be.getBlockPos().immutable());
        for(var be:grid){
            var task=((TimeCrafterHost)be).ae2ts$timeCrafter().task;
            task.owner=owner;task.ticket=ticket;
            if(task!=this)task.members.clear();
            be.setChanged();CreateCrafterAccess.send(be);
        }
    }
    public void finish(){
        if(!ownsBatch())return;
        var be=state.host.getBlockEntity();var level=be.getLevel();var id=ticket;
        var positions=List.copyOf(members);
        for(var pos:positions)if(level.hasChunkAt(pos)&&level.getBlockEntity(pos) instanceof TimeCrafterHost host){
            var other=host.ae2ts$timeCrafter();
            if(id.equals(other.task.ticket)){other.task.clear();host.saveChanges();CreateCrafterAccess.send(host.getBlockEntity());}
        }
        clear();be.setChanged();
    }
    public void tick(){
        var be=state.host.getBlockEntity();if(be.getLevel()==null||be.getLevel().isClientSide||!assigned())return;
        if(ownsBatch()){
            boolean idle=true;
            for(var pos:members){
                if(!be.getLevel().hasChunkAt(pos)){idle=false;continue;}
                if(be.getLevel().getBlockEntity(pos) instanceof TimeCrafterHost host&&!CreateCrafterAccess.idle(host.getBlockEntity()))idle=false;
            }
            if(idle)finish();
        }else if(be.getLevel().hasChunkAt(owner)&&provider()==null){clear();be.setChanged();CreateCrafterAccess.send(be);}
        if(assigned()&&CreateCrafterAccess.inserting(be)&&provider()!=null)CreateCrafterAccess.tryReturn(be);
    }
    private void clear(){owner=null;ticket=null;members.clear();}
    public void write(CompoundTag tag){
        if(!assigned())return;
        tag.putLong("TaskOwner",owner.asLong());tag.putUUID("TaskTicket",ticket);
        if(!members.isEmpty()){var list=new ListTag();for(var p:members){var cell=new CompoundTag();cell.putLong("Pos",p.asLong());list.add(cell);}tag.put("TaskMembers",list);}
    }
    public void read(CompoundTag tag){
        clear();if(!tag.hasUUID("TaskTicket"))return;
        owner=BlockPos.of(tag.getLong("TaskOwner"));ticket=tag.getUUID("TaskTicket");
        var list=tag.getList("TaskMembers",10);for(int i=0;i<Math.min(256,list.size());i++)members.add(BlockPos.of(list.getCompound(i).getLong("Pos")));
    }
}
