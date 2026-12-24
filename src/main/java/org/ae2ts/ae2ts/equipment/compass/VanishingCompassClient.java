package org.ae2ts.ae2ts.equipment.compass;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.*;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.*;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.geometry.*;
import org.joml.Vector3f;
import appeng.client.render.model.MeteoriteCompassBakedModel;

@EventBusSubscriber(modid="ae2ts",value=Dist.CLIENT)
public final class VanishingCompassClient {
    private static VanishingCompassNetwork.Update update;
    private static ClientLevel world;
    public static void receive(VanishingCompassNetwork.Update p){world=Minecraft.getInstance().level;update=p;}
    public static BlockPos target(){var l=Minecraft.getInstance().level;return l!=null&&l==world&&update!=null&&l.dimension().location().equals(update.dimension())?update.target():null;}
    @SubscribeEvent public static void loaders(ModelEvent.RegisterGeometryLoaders event){IGeometryLoader<Geometry> loader=(json,context)->new Geometry();event.register(ResourceLocation.parse("ae2ts:vanishing_compass"),loader);}
    public static final class Geometry implements IUnbakedGeometry<Geometry> {
        @Override public void resolveParents(Function<ResourceLocation,UnbakedModel> getter,IGeometryBakingContext context){getter.apply(ResourceLocation.parse("ae2ts:item/vanishing_compass_base")).resolveParents(getter);getter.apply(ResourceLocation.parse("ae2ts:item/vanishing_compass_pointer")).resolveParents(getter);}
        @Override public BakedModel bake(IGeometryBakingContext context,ModelBaker baker,Function<Material,TextureAtlasSprite> sprites,ModelState state,ItemOverrides overrides){return new Model(baker.bake(ResourceLocation.parse("ae2ts:item/vanishing_compass_base"),state),baker.bake(ResourceLocation.parse("ae2ts:item/vanishing_compass_pointer"),state));}
    }
    private static final Map<LivingEntity, Needle> NEEDLES=new WeakHashMap<>();
    public static float opacity(double ticks){
        double phase=ticks-Math.floor(ticks/40)*40;
        double value=phase<28?1:phase<34?(34-phase)/6:(phase-34)/6;
        return (float)(value*value*(3-2*value));
    }
    public static long directionStep(double ticks){return (long)Math.floor((ticks+6)/40);}
    private static final class Needle {
        long step=Long.MIN_VALUE; ClientLevel level; float angle;
        final EnumMap<ItemDisplayContext,Float> displayed=new EnumMap<>(ItemDisplayContext.class);
    }
    public static final class Model extends MeteoriteCompassBakedModel {
        private final BakedModel base;

        public Model(BakedModel base,BakedModel pointer){super(base,pointer);this.base=base;}
        @Override public ItemOverrides getOverrides(){return new ItemOverrides(){@Override public BakedModel resolve(BakedModel model,ItemStack stack,ClientLevel level,LivingEntity entity,int seed){
            var observer=entity!=null?entity:Minecraft.getInstance().player;
            if(observer==null)return new Turned(Model.this,0,1,null,false,false);
            double ticks=observer.tickCount+Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
            var needle=NEEDLES.computeIfAbsent(observer,k->new Needle());long step=directionStep(ticks);
            if(needle.level!=level||needle.step!=step){
                needle.level=level;needle.step=step;needle.displayed.clear();var p=target();
                if(p!=null)needle.angle=(float)(Math.atan2(observer.getZ()-p.getZ()-.5,p.getX()+.5-observer.getX())-Math.PI/2);
                // Without a target the last direction stays still, rather than spinning.
            }
            return new Turned(Model.this,needle.angle,opacity(ticks),needle,false,false);
        }};}
    }
    private static final class Turned extends BakedModelWrapper<Model>{
        private final float angle,alpha;
        private final Needle needle;
        private final boolean pass,pointer;
        Turned(Model model,float angle,float alpha,Needle needle,boolean pass,boolean pointer){super(model);this.angle=angle;this.alpha=alpha;this.needle=needle;this.pass=pass;this.pointer=pointer;}
        @Override public List<BakedQuad> getQuads(BlockState state,Direction side,RandomSource random){
            var base=originalModel.base.getQuads(state,side,random);
            if(pass&&!pointer)return base;
            if(alpha<=0)return pass?List.of():base;
            var all=originalModel.getQuads(state,side,random,ModelData.builder().with(MeteoriteCompassBakedModel.ROTATION,angle).build(),null);
            var result=new ArrayList<BakedQuad>();if(!pass)result.addAll(base);
            for(int i=base.size();i<all.size();i++){
                var q=all.get(i);int[] vertices=q.getVertices().clone();int stride=vertices.length/4;
                for(int v=0;v<4;v++){int c=vertices[v*stride+3];int a=Math.round((c>>>24)*alpha);vertices[v*stride+3]=(c&0x00ffffff)|(a<<24);}
                result.add(new BakedQuad(vertices,q.getTintIndex(),q.getDirection(),q.getSprite(),q.isShade(),q.hasAmbientOcclusion()));
            }return result;
        }
        @Override public BakedModel applyTransform(ItemDisplayContext context,PoseStack poses,boolean left){
            originalModel.applyTransform(context,poses,left);var normal=poses.last().transformNormal(0,0,1,new Vector3f());
            float correction=(float)(Math.atan2(normal.z,normal.x)-Math.PI/2);
            if(context==ItemDisplayContext.GUI&&Minecraft.getInstance().player!=null)correction+=Minecraft.getInstance().player.getYRot()*(float)Math.PI/180+(float)Math.PI;
            float displayed=angle+correction;
            if(needle!=null){Float held=needle.displayed.get(context);if(held==null)needle.displayed.put(context,displayed);else displayed=held;}
            return new Turned(originalModel,displayed,alpha,needle,pass,pointer);
        }
        @Override public List<BakedModel> getRenderPasses(ItemStack stack,boolean fabulous){return List.of(new Turned(originalModel,angle,1,needle,true,false),new Turned(originalModel,angle,alpha,needle,true,true));}
        @Override public List<net.minecraft.client.renderer.RenderType> getRenderTypes(ItemStack stack,boolean fabulous){return pointer?List.of(net.minecraft.client.renderer.RenderType.entityTranslucent(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS)):super.getRenderTypes(stack,fabulous);}
    }
}
