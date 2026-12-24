package org.ae2ts.ae2ts;
import appeng.api.crafting.*;
import appeng.api.stacks.*;
import net.minecraft.world.item.*;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.crafting.amount.*;
import java.util.*;
import com.google.gson.*;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class PackSnapshotGameTests {
    @GameTest(template="empty",timeoutTicks=1000) public static void capturedActualPackMaterialGraph(GameTestHelper h)throws Exception{
        var json=JsonParser.parseString(java.nio.file.Files.readString(java.nio.file.Path.of("../fullpack/actual-snapshot.json"))).getAsJsonObject();
        var keys=new LinkedHashMap<String,AEItemKey>();for(var id:json.getAsJsonObject("stock").keySet()){var item=new ItemStack(Items.PAPER);item.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal(id));keys.put(id,AEItemKey.of(item));}
        var patterns=new ArrayList<IPatternDetails>();var returned=new IdentityHashMap<IPatternDetails.IInput,AEKey>();
        for(var r:json.getAsJsonArray("recipes")){var recipe=r.getAsJsonObject();var ins=new ArrayList<GenericStack>();var outs=new ArrayList<GenericStack>();
            for(var v:recipe.getAsJsonArray("inputs")){var input=v.getAsJsonObject();var c=input.getAsJsonArray("candidates").get(0).getAsJsonObject();ins.add(new GenericStack(keys.get(c.get("key").getAsString()),Math.multiplyExact(c.get("amount").getAsLong(),input.get("multiplier").getAsLong())));}
            for(var v:recipe.getAsJsonArray("outputs")){var o=v.getAsJsonObject();outs.add(new GenericStack(keys.get(o.get("key").getAsString()),o.get("amount").getAsLong()));}
            var p=PatternDetailsHelper.decodePattern(PatternDetailsHelper.encodeProcessingPattern(ins,outs),h.getLevel());patterns.add(p);
            for(int i=0;i<p.getInputs().length;i++){var c=recipe.getAsJsonArray("inputs").get(i).getAsJsonObject().getAsJsonArray("candidates").get(0).getAsJsonObject();if(c.has("return"))returned.put(p.getInputs()[i],keys.get(c.get("return").getAsString()));}
        }
        var stock=new HashMap<AEKey,Long>();json.getAsJsonObject("stock").entrySet().forEach(e->stock.put(keys.get(e.getKey()),e.getValue().getAsLong()));
        var emitted=new HashSet<AEKey>();json.getAsJsonArray("emits").forEach(e->emitted.add(keys.get(e.getAsString())));
        var src=new ExactCraftingPlanner.Source(){
            public long available(AEKey k){return stock.getOrDefault(k,0L);}
            public List<IPatternDetails> patterns(AEKey k){return patterns.stream().filter(p->p.getOutputs().stream().anyMatch(s->s.what().equals(k))).toList();}
            public Collection<IPatternDetails> allPatterns(){return patterns;}
            public boolean canEmit(AEKey k){return emitted.contains(k);}
            public AEKey remaining(IPatternDetails.IInput in,AEKey k){return returned.get(in);}
            public net.minecraft.world.level.Level level(){return h.getLevel();}
        };
        var start=System.nanoTime();var plan=new ExactCraftingPlanner(src,true).plan(keys.get("ae2_gvt:black_hole_storage_cell"),ExactCount.ONE);
        System.out.println("CAPTURED_PACK_GRAPH ms="+(System.nanoTime()-start)/1000000+" tasks="+plan.tasks().size()+" missing="+plan.missing().size());
        h.assertTrue(!plan.tasks().isEmpty(),"Original graph yields material plan without reusable fallback");h.succeed();
    }
}
