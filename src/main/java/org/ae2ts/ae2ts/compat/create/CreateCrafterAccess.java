package org.ae2ts.ae2ts.compat.create;

import appeng.api.crafting.IPatternDetails;
import appeng.api.stacks.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.items.IItemHandler;
import java.lang.reflect.*;
import java.util.*;

public final class CreateCrafterAccess {
    private static final class Api {
        static final Class<?> BE=type("MechanicalCrafterBlockEntity"), GROUP=type("RecipeGridHandler$GroupedItems");
        static final Method INVENTORY=method(BE,"getInventory"), TARGET=method(BE,"getTargetDirection"), SPEED=method(BE,"getSpeed"),
                SEND=method(BE,"sendData"), START=method(BE,"checkCompletedRecipe",boolean.class), EJECT=method(BE,"ejectWholeGrid"),
                GROUP_READ=method(GROUP,"read",CompoundTag.class,HolderLookup.Provider.class),
                APPLY=method(type("RecipeGridHandler"),"tryToApplyRecipe",net.minecraft.world.level.Level.class,GROUP);
        static final Field PHASE=field("phase"), COVER=field("covered"), GROUPED=field("groupedItems"), GRID=declared(GROUP,"grid");
        static Class<?> type(String n){try{return Class.forName("com.simibubi.create.content.kinetics.crafter."+n);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
        static Method method(Class<?> c,String n,Class<?>...args){try{return c.getMethod(n,args);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
        static Field field(String n){try{var f=BE.getDeclaredField(n);f.setAccessible(true);return f;}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
        static Field declared(Class<?> c,String n){try{var f=c.getDeclaredField(n);f.setAccessible(true);return f;}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
    }
    private static final class SpeedConfig {
        static final Object MAX;
        static final Method GET;
        static {try{
            var config=Class.forName("com.simibubi.create.infrastructure.config.AllConfigs").getMethod("server").invoke(null);
            var kinetics=config.getClass().getField("kinetics").get(config);
            MAX=kinetics.getClass().getField("maxRotationSpeed").get(kinetics);GET=MAX.getClass().getMethod("get");
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
    }
    public static float maximumSpeed(){return ((Number)call(SpeedConfig.GET,SpeedConfig.MAX)).floatValue();}
    private static Object call(Method m,Object target,Object...args){try{return m.invoke(target,args);}catch(ReflectiveOperationException e){throw new IllegalStateException("Create crafter API failed: "+m,e);}}
    private static Object read(Field f,Object target){try{return f.get(target);}catch(IllegalAccessException e){throw new IllegalStateException(e);}}
    public static void send(BlockEntity be){call(Api.SEND,be);}
    public static boolean idle(BlockEntity be){return read(Api.PHASE,be).toString().equals("IDLE");}
    public static boolean inserting(BlockEntity be){return read(Api.PHASE,be).toString().equals("INSERTING");}
    @SuppressWarnings("unchecked")
    public static boolean tryReturn(BlockEntity be){
        if(be.getLevel()==null||be.getLevel().isClientSide||!(be instanceof TimeCrafterHost host))return false;
        var provider=host.ae2ts$timeCrafter().task.provider();if(provider==null)return false;
        var phase=read(Api.PHASE,be);if(!phase.toString().equals("CRAFTING")&&!phase.toString().equals("INSERTING"))return false;
        var grid=(Map<Object,ItemStack>)read(Api.GRID,read(Api.GROUPED,be));
        var destination=provider.logic().getReturnInv();
        for(var it=grid.entrySet().iterator();it.hasNext();){
            var stack=it.next().getValue();
            for(int slot=0;slot<destination.size()&&!stack.isEmpty();slot++){
                long accepted=destination.insert(slot,AEItemKey.of(stack),stack.getCount(),appeng.api.config.Actionable.MODULATE);
                stack.shrink((int)accepted);
            }
            if(stack.isEmpty())it.remove();
        }
        provider.host.saveChanges();be.setChanged();
        if(grid.isEmpty()){call(Api.EJECT,be);provider.task.finish();}
        else {try{Api.PHASE.set(be,Enum.valueOf((Class)phase.getClass(),"INSERTING"));}catch(IllegalAccessException e){throw new IllegalStateException(e);}send(be);}
        return true;
    }
    public static IItemHandler inventory(BlockEntity be){return (IItemHandler)call(Api.INVENTORY,be);}
    private static Direction target(BlockEntity be){return (Direction)call(Api.TARGET,be);}
    public static List<BlockEntity> chain(TimeCrafterHost host){
        var root=host.getBlockEntity();var l=root.getLevel();var face=root.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        var queue=new ArrayDeque<BlockEntity>();var found=new LinkedHashMap<BlockPos,BlockEntity>();queue.add(root);
        while(!queue.isEmpty()){
            var be=queue.remove();if(found.putIfAbsent(be.getBlockPos(),be)!=null)continue;if(found.size()>256)return List.of();
            for(var dir:Direction.values()){
                if(dir.getAxis()==face.getAxis())continue;var q=be.getBlockPos().relative(dir);if(!l.hasChunkAt(q))continue;
                var other=l.getBlockEntity(q);if(other==null||!Api.BE.isInstance(other)||other.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING)!=face)continue;
                if(target(be)==dir||target(other)==dir.getOpposite())queue.add(other);
            }
        }
        // Require one acyclic native arrow tree ending at one output.
        int roots=0;for(var be:found.values()){
            if(!found.containsKey(be.getBlockPos().relative(target(be))))roots++;
            var seen=new HashSet<BlockPos>();var p=be;
            while(p!=null){if(!seen.add(p.getBlockPos()))return List.of();p=found.get(p.getBlockPos().relative(target(p)));}
        }
        return roots==1?List.copyOf(found.values()):List.of();
    }
    public record Plan(String status,List<BlockEntity> grid,Map<BlockPos,ItemStack> slots){public boolean ready(){return status.isEmpty()&&!slots.isEmpty();}}
    private static Plan fail(String key,List<BlockEntity> grid){return new Plan(key,grid,Map.of());}
    public static KeyCounter[] templateInputs(IPatternDetails pattern){
        var inputs=pattern.getInputs();var counters=new KeyCounter[inputs.length];
        for(int i=0;i<inputs.length;i++){counters[i]=new KeyCounter();var possible=inputs[i].getPossibleInputs();if(possible.length>0){var p=possible[0];try{counters[i].add(p.what(),Math.multiplyExact(p.amount(),inputs[i].getMultiplier()));}catch(ArithmeticException e){return new KeyCounter[0];}}}
        return counters;
    }
    public static Plan plan(TimeCrafterHost host,IPatternDetails pattern,KeyCounter[] inputs){
        return plan(host,pattern,inputs,chain(host));
    }
    static Plan plan(TimeCrafterHost host,IPatternDetails pattern,KeyCounter[] inputs,List<BlockEntity> all){
        var root=host.getBlockEntity();var l=root.getLevel();if(all.isEmpty())return fail("missing",all);
        var pool=new LinkedHashMap<AEItemKey,Long>();long total=0;
        for(var counter:inputs)for(var e:counter){if(e.getLongValue()<=0)continue;if(!(e.getKey() instanceof AEItemKey k)||e.getLongValue()>256)return fail("recipe",all);pool.merge(k,e.getLongValue(),Long::sum);total+=e.getLongValue();}
        if(total>256||total==0)return fail("recipe",all);
        @SuppressWarnings("unchecked") var recipeType=(RecipeType<ShapedRecipe>)(RecipeType<?>)net.minecraft.core.registries.BuiltInRegistries.RECIPE_TYPE.get(net.minecraft.resources.ResourceLocation.parse("create:mechanical_crafting"));
        var recipes=l.getRecipeManager().getAllRecipesFor(recipeType).stream().filter(r->r.value() instanceof ShapedRecipe)
                .sorted(Comparator.comparing(r->r.id().toString())).toList();
        boolean matched=false;
        var right=root.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getCounterClockWise();
        int minX=all.stream().mapToInt(b->dot(b.getBlockPos(),right)).min().orElse(0),maxX=all.stream().mapToInt(b->dot(b.getBlockPos(),right)).max().orElse(0);
        int minY=all.stream().mapToInt(b->b.getBlockPos().getY()).min().orElse(0),maxY=all.stream().mapToInt(b->b.getBlockPos().getY()).max().orElse(0);
        var coordinates=new HashMap<String,BlockEntity>();for(var b:all)coordinates.put((dot(b.getBlockPos(),right)-minX)+":"+(maxY-b.getBlockPos().getY()),b);
        for(var holder:recipes){
            var recipe=(ShapedRecipe)holder.value();var ingredients=recipe.getIngredients();if(ingredients.size()>256)continue;
            var output=recipe.getResultItem(l.registryAccess());var expected=new KeyCounter();for(var o:pattern.getOutputs())expected.add(o.what(),o.amount());
            if(expected.size()!=1||expected.get(AEItemKey.of(output))!=output.getCount())continue;
            var stacks=assign(ingredients,pool);if(stacks==null)continue;
            matched=true;
            for(int oy=0;oy<=maxY-minY+1-recipe.getHeight();oy++)for(int ox=0;ox<=maxX-minX+1-recipe.getWidth();ox++)for(int mirror=0;mirror<2;mirror++){
                var placement=new LinkedHashMap<BlockPos,ItemStack>();boolean fits=true;
                for(int y=0;y<recipe.getHeight();y++)for(int x=0;x<recipe.getWidth();x++){
                    var stack=stacks.get(y*recipe.getWidth()+(mirror==1?recipe.getWidth()-1-x:x));if(stack.isEmpty())continue;
                    var be=coordinates.get((ox+x)+":"+(oy+y));if(be==null){fits=false;break;}placement.put(be.getBlockPos(),stack.copy());
                }
                if(!fits)continue;
                // Validate selected tags/components, orientation and mirror allowance with Create itself.
                if(!nativeResult(host,placement,output))continue;
                return new Plan("",all,placement);
            }
        }
        return fail(matched?"missing":"recipe",all);
    }
    private static int dot(BlockPos p,Direction d){return p.getX()*d.getStepX()+p.getZ()*d.getStepZ();}
    private static List<ItemStack> assign(List<Ingredient> ingredients,Map<AEItemKey,Long> pool){
        var remaining=new LinkedHashMap<>(pool);var result=new ArrayList<ItemStack>(Collections.nCopies(ingredients.size(),ItemStack.EMPTY));
        var order=new ArrayList<Integer>();for(int i=0;i<ingredients.size();i++)if(!ingredients.get(i).isEmpty())order.add(i);
        if(order.size()!=pool.values().stream().mapToLong(Long::longValue).sum())return null;
        // Most constrained slots first prevents tags from consuming a unique ingredient.
        order.sort(Comparator.comparingLong(i->pool.keySet().stream().filter(k->ingredients.get(i).test(k.toStack())).count()));
        return match(0,order,ingredients,remaining,result,new int[]{0})?result:null;
    }
    private static boolean match(int depth,List<Integer> order,List<Ingredient> ingredients,Map<AEItemKey,Long> remaining,List<ItemStack> result,int[] budget){
        if(++budget[0]>10000)return false;if(depth==order.size())return true;int slot=order.get(depth);
        for(var key:remaining.keySet())if(remaining.get(key)>0&&ingredients.get(slot).test(key.toStack())){
            remaining.put(key,remaining.get(key)-1);result.set(slot,key.toStack());
            if(match(depth+1,order,ingredients,remaining,result,budget))return true;remaining.put(key,remaining.get(key)+1);
        }
        return false;
    }
    private static boolean nativeResult(TimeCrafterHost host,Map<BlockPos,ItemStack> slots,ItemStack output){
        var be=host.getBlockEntity();var face=be.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);var right=face.getCounterClockWise();
        var nbt=new CompoundTag();var list=new ListTag();for(var e:slots.entrySet()){
            var tag=new CompoundTag();tag.putInt("x",dot(e.getKey().subtract(be.getBlockPos()),right));tag.putInt("y",e.getKey().getY()-be.getBlockPos().getY());tag.put("item",e.getValue().save(be.getLevel().registryAccess()));list.add(tag);
        }nbt.put("Grid",list);var group=call(Api.GROUP_READ,null,nbt,be.getLevel().registryAccess());
        var actual=(ItemStack)call(Api.APPLY,null,be.getLevel(),group);
        return actual!=null&&ItemStack.isSameItemSameComponents(actual,output)&&actual.getCount()==output.getCount();
    }
    public static boolean dispatch(TimeCrafterHost host,Plan plan,KeyCounter[] inputs){
        // Preflight every real slot before taking ownership; all mutation stays on the server thread.
        for(var be:plan.grid()){
            if(!idle(be)||((TimeCrafterHost)be).ae2ts$timeCrafter().task.assigned()||!inventory(be).getStackInSlot(0).isEmpty())return false;
            var stack=plan.slots().get(be.getBlockPos());if(stack!=null&&((boolean)read(Api.COVER,be)||!inventory(be).insertItem(0,stack,true).isEmpty()))return false;
        }
        host.ae2ts$timeCrafter().task.start(plan.grid());
        for(var be:plan.grid()){
            var stack=plan.slots().get(be.getBlockPos());if(stack==null)continue;
            // Inventory setters would auto-start an incomplete chain; pause that callback until all slots are filled.
            setFilling(true);try{((net.neoforged.neoforge.items.IItemHandlerModifiable)inventory(be)).setStackInSlot(0,stack.copy());}finally{setFilling(false);}
            be.setChanged();send(be);
        }
        for(var counter:inputs)counter.clear();
        call(Api.START,host.getBlockEntity(),true);return true;
    }
    private static final ThreadLocal<Boolean> FILLING=ThreadLocal.withInitial(()->false);
    private static void setFilling(boolean value){if(value)FILLING.set(true);else FILLING.remove();}
    public static boolean filling(){return FILLING.get();}
}
