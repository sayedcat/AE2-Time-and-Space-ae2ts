package org.ae2ts.ae2ts.compat.faa;

import appeng.api.config.Actionable;
import appeng.api.stacks.*;
import appeng.me.storage.ExternalStorageFacade;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import java.lang.reflect.*;
import java.util.*;

public final class ForbiddenEssenceStorage extends ExternalStorageFacade {
    private static final class Api {
        static final Class<?> JAR=type("EssenceUtremJarBlockEntity"), FORGE=type("forge.HephaestusForgeBlockEntity"),
                TYPE=type("forge.essence.EssenceType"), MANAGER=type("forge.essence.EssenceManager");
        static final Method AMOUNT=method(JAR,"getAmount"),LIMIT=method(JAR,"getLimit"),ADD=method(JAR,"addEssence",int.class),
                MANAGE=method(FORGE,"getEssenceManager"),GET=method(MANAGER,"getEssence",TYPE),SET=method(MANAGER,"setEssence",TYPE,int.class),
                MAX_GET=method(type("forge.essence.EssencesDefinition"),"get",TYPE);
        static final Field MAX=field(MANAGER,"maxEssences");
        static Class<?> type(String s){try{return Class.forName("com.stal111.forbidden_arcanus.common.block.entity."+s);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
        static Method method(Class<?> c,String n,Class<?>...args){try{return c.getMethod(n,args);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
        static Field field(Class<?> c,String n){try{var f=c.getDeclaredField(n);f.setAccessible(true);return f;}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
    }
    private final BlockEntity be;
    private final boolean jar;
    public static boolean supported(BlockEntity be){
        return be!=null&&net.neoforged.fml.ModList.get().isLoaded("forbidden_arcanus")&&(Api.JAR.isInstance(be)||Api.FORGE.isInstance(be));
    }
    public ForbiddenEssenceStorage(BlockEntity be){this.be=be;jar=Api.JAR.isInstance(be);}
    private static Object invoke(Method m,Object host,Object...args){try{return m.invoke(host,args);}catch(ReflectiveOperationException e){throw new IllegalStateException("FAA essence API: "+m,e);}}
    private static int number(Method m,Object host,Object...args){return ((Number)invoke(m,host,args)).intValue();}
    @SuppressWarnings({"unchecked","rawtypes"}) private static Object type(EssenceKey key){return Enum.valueOf((Class)Api.TYPE,key.name().toUpperCase(Locale.ROOT));}
    private EssenceKey jarType(){
        for(var property:be.getBlockState().getProperties())if(property.getName().equals("essence_type")){
            var value=be.getBlockState().getValue(property);return EssenceKey.byName(((net.minecraft.util.StringRepresentable)value).getSerializedName());
        }
        return null;
    }
    private boolean valid(){return !be.isRemoved()&&be.getLevel()!=null&&be.getLevel().hasChunkAt(be.getBlockPos())&&be.getLevel().getBlockEntity(be.getBlockPos())==be;}
    private int amount(EssenceKey key){return jar?(jarType()==key?Math.max(0,number(Api.AMOUNT,be)):0):Math.max(0,number(Api.GET,invoke(Api.MANAGE,be),type(key)));}
    private int limit(EssenceKey key){
        if(jar)return jarType()==key?Math.max(0,number(Api.LIMIT,be)):0;
        var manager=invoke(Api.MANAGE,be);try{return Math.max(0,number(Api.MAX_GET,Api.MAX.get(manager),type(key)));}catch(IllegalAccessException e){throw new IllegalStateException(e);}
    }
    private void change(EssenceKey key,int delta){
        if(jar)invoke(Api.ADD,be,delta);else invoke(Api.SET,invoke(Api.MANAGE,be),type(key),amount(key)+delta);
        be.setChanged();be.getLevel().sendBlockUpdated(be.getBlockPos(),be.getBlockState(),be.getBlockState(),2);
    }
    @Override public int getSlots(){return 4;}
    @Override public GenericStack getStackInSlot(int slot){if(!valid()||slot<0||slot>=4)return null;var key=EssenceKey.VALUES.get(slot);int n=amount(key);return n>0?new GenericStack(key,n):null;}
    @Override public AEKeyType getKeyType(){return EssenceKeyType.INSTANCE;}
    @Override public void getAvailableStacks(KeyCounter out){
        if(!valid())return;
        for(var key:EssenceKey.VALUES){int n=amount(key);if(n>0)out.add(key,n);}
    }
    @Override public Component getDescription(){return Component.translatable("substance.ae2ts.forbidden_essence");}
    @Override protected int insertExternal(AEKey what,int requested,Actionable mode){
        if(!valid()||!(what instanceof EssenceKey key)||requested<=0)return 0;
        int accepted=(int)Math.min(requested,Math.max(0L,(long)limit(key)-amount(key)));
        if(accepted>0&&mode==Actionable.MODULATE)change(key,accepted);return accepted;
    }
    @Override protected int extractExternal(AEKey what,int requested,Actionable mode){
        if(!valid()||!(what instanceof EssenceKey key)||requested<=0)return 0;
        int taken=Math.min(requested,amount(key));if(taken>0&&mode==Actionable.MODULATE)change(key,-taken);return taken;
    }
    @Override public boolean containsAnyFuzzy(Set<AEKey> keys){for(var k:keys)if(k instanceof EssenceKey essence&&valid()&&amount(essence)>0)return true;return false;}
}
