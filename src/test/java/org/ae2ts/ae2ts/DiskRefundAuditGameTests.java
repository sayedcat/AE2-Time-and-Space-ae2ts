package org.ae2ts.ae2ts;

import java.util.*;
import java.nio.file.*;
import appeng.recipes.AERecipeTypes;
import appeng.recipes.game.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.TimeComponentRecipes;

/** Audit the shipped behavior. Failures are collected rather than changing the implementation. */
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class DiskRefundAuditGameTests {
    static final Set<String> OWNERS=Set.of("ae2","extendedae","extendedae_plus","enderdrives","appmek","megacells","ae2omnicells","appflux","appgen","data_energistics","ae2_gvt");
    static String id(ItemStack s){return BuiltInRegistries.ITEM.getKey(s.getItem()).toString();}
    static ItemStack item(String name){return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(name)));}
    static Map<String,Integer> counts(List<ItemStack> stacks){var m=new TreeMap<String,Integer>();for(var s:stacks)if(!s.isEmpty())m.merge(id(s),s.getCount(),Integer::sum);return m;}
    record Crafted(RecipeHolder<CraftingRecipe> recipe,CraftingInput input,ItemStack result,ItemStack original){}
    static Crafted craft(RecipeHolder<CraftingRecipe> holder,net.minecraft.server.level.ServerLevel level,boolean time){
        var r=holder.value();int w=r instanceof ShapedRecipe s?s.getWidth():3,h=r instanceof ShapedRecipe s?s.getHeight():3;
        var in=new ArrayList<ItemStack>(Collections.nCopies(w*h,ItemStack.EMPTY));ItemStack old=ItemStack.EMPTY;
        for(int i=0;i<r.getIngredients().size();i++){
            var ingredient=r.getIngredients().get(i);if(ingredient.isEmpty())continue;
            var chosen=Arrays.stream(ingredient.getItems()).filter(s->TimeComponentRecipes.replacement(id(s))!=null).findFirst().orElse(ingredient.getItems()[0]).copy();
            var replacement=TimeComponentRecipes.replacement(id(chosen));
            if(replacement!=null){old=chosen.copy();if(time)chosen=item(replacement);}
            in.set(i,chosen);
        }
        if(old.isEmpty())return null;var input=CraftingInput.of(w,h,in);
        if(!r.matches(input,level))throw new AssertionError("Input does not match "+holder.id());
        return new Crafted(holder,input,r.assemble(input,level.registryAccess()),old);
    }
    static Map<String,Object> dismantle(net.minecraft.server.level.ServerLevel level,net.minecraft.server.level.ServerPlayer p,ItemStack disk,List<ItemStack> expected){
        p.closeContainer();p.getInventory().clearContent();p.getInventory().selected=0;p.setShiftKeyDown(true);p.setItemInHand(InteractionHand.MAIN_HAND,disk.copy());
        var entityIds=new HashSet<Integer>();for(var entity:level.getAllEntities())entityIds.add(entity.getId());
        var entry=new LinkedHashMap<String,Object>();entry.put("expected",counts(expected));
        try{p.getMainHandItem().use(level,p,InteractionHand.MAIN_HAND);}catch(Throwable ex){entry.put("exception",ex.toString());}
        var actual=new ArrayList<ItemStack>(p.getInventory().items);actual.addAll(p.getInventory().offhand);
        for(var entity:level.getAllEntities())if(entity instanceof net.minecraft.world.entity.item.ItemEntity dropped&&!entityIds.contains(entity.getId())){actual.add(dropped.getItem().copy());entity.discard();}
        entry.put("actual",counts(actual));entry.put("pass",!entry.containsKey("exception")&&counts(actual).equals(counts(expected)));return entry;
    }
    @GameTest(template="empty",timeoutTicks=1200)
    public static void auditAllLoadedDisassemblableDisks(GameTestHelper h)throws Exception {
        var level=h.getLevel();var p=GameTestPlayers.create(h);var rows=new ArrayList<Map<String,Object>>();var upgradeRows=new ArrayList<Map<String,Object>>();var inventory=new ArrayList<Map<String,Object>>();
        var producers=new HashMap<Item,RecipeHolder<CraftingRecipe>>();var dismantlers=new HashMap<Item,List<ItemStack>>();
        try{
            for(var holder:level.getRecipeManager().getAllRecipesFor(AERecipeTypes.CELL_DISASSEMBLY)){
                var r=holder.value();var disk=new ItemStack(r.getStorageCell());if(!OWNERS.contains(BuiltInRegistries.ITEM.getKey(disk.getItem()).getNamespace()))continue;
                var entry=new LinkedHashMap<String,Object>();entry.put("disk",id(disk));entry.put("class",disk.getItem().getClass().getName());entry.put("recipe",holder.id().toString());entry.put("returns",counts(r.getCellDisassemblyItems()));
                entry.put("mapped_component",r.getCellDisassemblyItems().stream().anyMatch(s->TimeComponentRecipes.replacement(id(s))!=null));inventory.add(entry);dismantlers.put(disk.getItem(),r.getCellDisassemblyItems());
            }
            for(var holder:level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)){
                var recipe=holder.value();if(!OWNERS.contains(holder.id().getNamespace())||!(recipe instanceof ShapedRecipe||recipe instanceof ShapelessRecipe))continue;
                var display=recipe.getResultItem(level.registryAccess());var ordinary=dismantlers.get(display.getItem());
                if(id(display).contains("portable"))continue; // User keeps portable time recipes removed.
                // Data Energistics implements its dismantling in use(), with no disassembly recipe registration.
                if(ordinary==null&&Set.of("com.fish_dan_.data_energistics.common.item.cell.DigitalStorageCellItem","com.fish_dan_.data_energistics.common.item.cell.PortableDigitalStorageCellItem").contains(display.getItem().getClass().getName())){
                    var componentMethod=display.getItem().getClass().getDeclaredMethod("getStorageComponent",ItemStack.class);componentMethod.setAccessible(true);
                    var originalComponent=(ItemStack)componentMethod.invoke(null,display);var returned=new ArrayList<ItemStack>();returned.add(item("data_energistics:data_flow_component_housing"));returned.add(originalComponent);
                    if(id(display).contains(":portable_")){returned.add(item("ae2:chest"));returned.add(item("ae2:energy_cell"));}
                    ordinary=returned;dismantlers.put(display.getItem(),ordinary);
                    var entry=new LinkedHashMap<String,Object>();entry.put("disk",id(display));entry.put("class",display.getItem().getClass().getName());entry.put("recipe","hardcoded use()");entry.put("returns",counts(ordinary));entry.put("mapped_component",TimeComponentRecipes.replacement(id(originalComponent))!=null);inventory.add(entry);
                }
                if(ordinary==null||ordinary.stream().noneMatch(s->TimeComponentRecipes.replacement(id(s))!=null))continue;
                var timeCraft=craft(holder,level,true);if(timeCraft==null)continue;producers.putIfAbsent(display.getItem(),holder);
                for(boolean time:List.of(false,true)){
                    var c=time?timeCraft:craft(holder,level,false);var expected=ordinary.stream().map(s->{var replace=TimeComponentRecipes.replacement(id(s));return time&&replace!=null?item(replace).copyWithCount(s.getCount()):s.copy();}).toList();
                    var restored=ItemStack.parse(level.registryAccess(),c.result().save(level.registryAccess())).orElseThrow();
                    h.assertTrue(ItemStack.matches(c.result(),restored),"Disk components survive NBT serialization: "+holder.id());
                    var grid=new ItemStack[9];Arrays.fill(grid,ItemStack.EMPTY);for(int y=0;y<c.input().height();y++)for(int x=0;x<c.input().width();x++)grid[y*3+x]=c.input().getItem(x,y);
                    var encoded=appeng.api.crafting.PatternDetailsHelper.encodeCraftingPattern(holder,grid,restored,true,false);
                    var details=appeng.api.crafting.PatternDetailsHelper.decodePattern(encoded,level);
                    h.assertTrue(details!=null&&details.getOutputs().getFirst().what().equals(appeng.api.stacks.AEItemKey.of(restored)),"Encoded AE pattern preserves marked output: "+holder.id());
                    h.assertTrue(ItemStack.matches(restored,((appeng.crafting.pattern.AECraftingPattern)details).assemble(c.input(),level)),"AE pattern execution preserves marked output: "+holder.id());
                    var row=dismantle(level,p,restored,expected);row.put("recipe",holder.id().toString());row.put("disk",id(restored));row.put("time_input",time);row.put("marked",restored.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag().contains("ae2ts:time_cell_component"));rows.add(row);
                }
            }
            for(var holder:level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)){
                if(!(holder.value() instanceof StorageCellUpgradeRecipe upgrade)||!OWNERS.contains(BuiltInRegistries.ITEM.getKey(upgrade.getInputCell()).getNamespace()))continue;
                var newComponent=new ItemStack(upgrade.getInputComponent());boolean newTime=id(newComponent).startsWith("ae2ts:time_storage_component_");
                var ordinaryOld=new ItemStack(upgrade.getResultComponent());var timeOld=TimeComponentRecipes.replacement(id(ordinaryOld));
                var producer=producers.get(upgrade.getInputCell());if(timeOld==null||producer==null)continue;
                for(boolean oldTime:List.of(false,true)){
                    var old=craft(producer,level,oldTime).result();var input=CraftingInput.of(2,1,List.of(old,newComponent));
                    if(!upgrade.matches(input,level))throw new AssertionError("Upgrade match "+holder.id());
                    var result=upgrade.assemble(input,level.registryAccess());var remaining=upgrade.getRemainingItems(input);
                    var expectedOld=oldTime?item(timeOld):ordinaryOld;var row=new LinkedHashMap<String,Object>();row.put("recipe",holder.id().toString());row.put("disk",id(old));row.put("old_time",oldTime);row.put("new_time",newTime);row.put("expected_old",id(expectedOld));row.put("actual_old",id(remaining.getFirst()));
                    boolean passed=ItemStack.matches(expectedOld,remaining.getFirst());var ordinaryNew=dismantlers.get(result.getItem());
                    if(ordinaryNew!=null){var expected=ordinaryNew.stream().map(s->{var replace=TimeComponentRecipes.replacement(id(s));return newTime&&replace!=null?item(replace).copyWithCount(s.getCount()):s.copy();}).toList();var check=dismantle(level,p,result,expected);row.put("new_disk_disassembly",check);passed&=Boolean.TRUE.equals(check.get("pass"));}
                    row.put("pass",passed);upgradeRows.add(row);
                }
            }
            var report=new LinkedHashMap<String,Object>();report.put("mods",net.neoforged.fml.ModList.get().getMods().stream().map(m->m.getModId()+"@"+m.getVersion()).toList());report.put("disassembly_inventory",inventory);report.put("craft_and_disassembly",rows);report.put("upgrades",upgradeRows);
            report.put("craft_failures",rows.stream().filter(r->!Boolean.TRUE.equals(r.get("pass"))).count());report.put("upgrade_failures",upgradeRows.stream().filter(r->!Boolean.TRUE.equals(r.get("pass"))).count());
            Files.writeString(Path.of("disk-refund-audit.json"),new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(report));
            System.out.println("DISK_REFUND_AUDIT inventory="+inventory.size()+" craft_checks="+rows.size()+" craft_failures="+report.get("craft_failures")+" upgrade_checks="+upgradeRows.size()+" upgrade_failures="+report.get("upgrade_failures"));
            h.assertTrue(!inventory.isEmpty()&&!rows.isEmpty(),"Actual disassemblable disk recipes audited");
            h.assertTrue(((Number)report.get("craft_failures")).longValue()==0&&((Number)report.get("upgrade_failures")).longValue()==0,"Every ordinary disk recipe and upgrade must conserve its actual component");h.succeed();
        }finally{level.getServer().getPlayerList().remove(p);}
    }
}
