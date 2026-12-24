package org.ae2ts.ae2ts.provider;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.*;
import org.ae2ts.ae2ts.block.client.ConstraintCubeClient;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class ProviderShellClient {
    public static final ModelProperty<Integer> KIND=new ModelProperty<>();
    @SubscribeEvent public static void baked(ModelEvent.ModifyBakingResult e){
        for(var entry:e.getModels().entrySet()){
            var id=entry.getKey();
            if(id.id().getNamespace().equals("ae2ts")&&(id.id().getPath().equals("conjugate_pattern_provider")||id.id().getPath().equals("extended_conjugate_pattern_provider"))
                    &&!id.getVariant().equals("inventory"))entry.setValue(new ShellModel(entry.getValue()));
        }
    }
    public static final class ShellModel extends BakedModelWrapper<BakedModel>{
        private final Map<String,List<BakedQuad>> cache=new HashMap<>();
        ShellModel(BakedModel original){super(original);}
        public ModelData connections(BlockGetter level,BlockPos pos,BlockState state,ModelData data){
            var block=ConjugatePatternProviderBlock.shell(state);if(block==null)return data;
            var shell=block.defaultBlockState();var model=Minecraft.getInstance().getBlockRenderer().getBlockModel(shell);
            var connected=model instanceof ConstraintCubeClient.ConnectedModel c?c.connections(level,pos,shell,data):data;
            return connected.derive().with(KIND,state.getValue(ConjugatePatternProviderBlock.SHELL)).build();
        }
        @Override public ModelData getModelData(BlockAndTintGetter level,BlockPos pos,BlockState state,ModelData data){return connections(level,pos,state,data);}
        @Override public List<BakedQuad> getQuads(@Nullable BlockState state,@Nullable Direction face,RandomSource random,ModelData data,@Nullable RenderType type){
            if(state==null||ConjugatePatternProviderBlock.shell(state)==null)return originalModel.getQuads(state,face,random,data,type);
            if(face==null)return List.of();
            var shell=ConjugatePatternProviderBlock.shell(state).defaultBlockState();
            var model=Minecraft.getInstance().getBlockRenderer().getBlockModel(shell);
            var rim=model.getQuads(shell,face,random,data,type);
            var centre=originalModel.getQuads(state,face,random,ModelData.EMPTY,type);
            String key=state.getValue(ConjugatePatternProviderBlock.SHELL)+":"+face+":"+(rim.isEmpty()?"":rim.getFirst().getSprite().contents().name());
            synchronized(cache){return cache.computeIfAbsent(key,k->{
                var result=new ArrayList<BakedQuad>();
                for(var q:rim){result.add(crop(q,0,0,.1875f,1));result.add(crop(q,.8125f,0,1,1));result.add(crop(q,.1875f,0,.8125f,.1875f));result.add(crop(q,.1875f,.8125f,.8125f,1));}
                for(var q:centre)result.add(crop(q,.1875f,.1875f,.8125f,.8125f));
                return List.copyOf(result);
            });}
        }
    }
    private static BakedQuad crop(BakedQuad q,float x0,float y0,float x1,float y1){
        int[] src=q.getVertices(),out=src.clone();int stride=src.length/4;
        float[][] t={{x0,y0},{x1,y0},{x1,y1},{x0,y1}};
        for(int i=0;i<4;i++)for(int field:new int[]{0,1,2,4,5}){
            float a=Float.intBitsToFloat(src[field]),b=Float.intBitsToFloat(src[stride+field]),c=Float.intBitsToFloat(src[stride*3+field]);
            out[i*stride+field]=Float.floatToRawIntBits(a+(b-a)*t[i][0]+(c-a)*t[i][1]);
        }
        return new BakedQuad(out,q.getTintIndex(),q.getDirection(),q.getSprite(),q.isShade());
    }
    private ProviderShellClient(){}
}
