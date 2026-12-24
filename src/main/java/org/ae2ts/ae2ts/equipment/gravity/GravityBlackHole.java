package org.ae2ts.ae2ts.equipment.gravity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class GravityBlackHole extends Projectile {
    private static final EntityDataAccessor<Integer> BLOOM=SynchedEntityData.defineId(GravityBlackHole.class,EntityDataSerializers.INT);
    private int flightTicks;
    public static final int EXPAND_TICKS=8, END_TICKS=14;
    public GravityBlackHole(EntityType<? extends GravityBlackHole> type,Level level) { super(type,level);noPhysics=true;setNoGravity(true); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) { builder.define(BLOOM,-1); }
    public int bloomTicks() { return entityData.get(BLOOM); }
    public void beginBloom() { entityData.set(BLOOM,0);setDeltaMovement(Vec3.ZERO); }
    public float visualRadius(float partial) {
        float t=bloomTicks()<0?0:Math.min(END_TICKS,bloomTicks()+partial);
        if(bloomTicks()<0)return .12F;
        if(t<=EXPAND_TICKS) { float f=t/EXPAND_TICKS;return .12F+1.88F*f*f*(3-2*f); }
        return 2*Math.max(0,(END_TICKS-t)/(END_TICKS-EXPAND_TICKS));
    }
    @Override public void tick() {
        super.tick();
        if(level().isClientSide())return;
        if(!(getOwner() instanceof ServerPlayer shooter) || !shooter.isAlive() || shooter.isSpectator()) {discard();return;}
        ServerLevel level=(ServerLevel)level();
        if(bloomTicks()<0) {
            Vec3 from=position(), to=from.add(getDeltaMovement());
            // Stop the ray at unloaded terrain, but still hit loaded targets before that boundary.
            for(int i=0;i<=16;i++)if(!level.hasChunkAt(BlockPos.containing(from.lerp(to,i/16.0)))) {
                to=from.lerp(to,Math.max(0,i-1)/16.0);break;
            }
            var block=level.clip(new ClipContext(from,to,ClipContext.Block.OUTLINE,ClipContext.Fluid.NONE,this));
            Vec3 end=block.getType()==HitResult.Type.MISS?to:block.getLocation();
            var entity=ProjectileUtil.getEntityHitResult(level,this,from,end,new AABB(from,end).inflate(.3),
                    e->e!=shooter && e.isAlive() && !e.isSpectator() && (e instanceof LivingEntity || e instanceof ItemEntity));
            setPos(entity!=null?entity.getLocation():end);
            // Successful core impacts turn into the field instead of a destructive bloom.
            if (entity==null && block.getType()==HitResult.Type.BLOCK
                    && org.ae2ts.ae2ts.dimension.portal.TimeCollapsePortalStructure.activateFromImpact(this,block.getBlockPos())) {
                discard();return;
            }
            if(entity!=null || block.getType()!=HitResult.Type.MISS || ++flightTicks>=8)beginBloom();
        } else {
            entityData.set(BLOOM,bloomTicks()+1);
            GravityConsumption.swallow(level,shooter,position(),visualRadius(0));
            if(bloomTicks()>=END_TICKS)discard();
        }
    }
    @Override protected void addAdditionalSaveData(CompoundTag tag) {super.addAdditionalSaveData(tag);tag.putInt("Bloom",bloomTicks());tag.putInt("Flight",flightTicks);}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {super.readAdditionalSaveData(tag);entityData.set(BLOOM,Math.max(-1,Math.min(END_TICKS,tag.getInt("Bloom"))));flightTicks=Math.max(0,tag.getInt("Flight"));}
}
