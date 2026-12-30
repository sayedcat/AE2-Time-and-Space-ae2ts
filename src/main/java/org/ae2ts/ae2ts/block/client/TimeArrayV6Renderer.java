package org.ae2ts.ae2ts.block.client;

import static org.ae2ts.ae2ts.block.client.TimeArrayMechanism.*;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.ae2ts.ae2ts.block.AccessPortBlock;
import org.ae2ts.ae2ts.block.AccessPortBlockEntity;
import org.ae2ts.ae2ts.block.ConstraintCubeRegistration;
import org.ae2ts.ae2ts.block.RecursiveTimeEntropyBlueprint;
import org.ae2ts.ae2ts.block.TimeArrayMovement;
import org.joml.Matrix4f;

public final class TimeArrayV6Renderer {
    private static final WeakHashMap<AccessPortBlockEntity, TimeArrayVisualClock> CLOCKS = new WeakHashMap<>();
    private static final TimeArrayMechanism MECHANISM = new TimeArrayMechanism();
    private static final TimeArrayLight LIGHTS = new TimeArrayLight();
    private static final Matrix4f VIEW = new Matrix4f();
    private static final VertexBuffer[] MESH = new VertexBuffer[PARTS];
    private static Object modelToken;
    private static List<Part> parts;
    private static int next;
    private static boolean preparedThisFrame;

    // Keep independent connected textures on surfaces that separate during the cycle.
    private static final class Part implements BlockGetter {
        final Map<BlockPos,BlockState> blocks=new LinkedHashMap<>();
        public BlockState getBlockState(BlockPos pos){return blocks.getOrDefault(pos,Blocks.AIR.defaultBlockState());}
        public FluidState getFluidState(BlockPos pos){return getBlockState(pos).getFluidState();}
        public BlockEntity getBlockEntity(BlockPos pos){return null;}
        public int getMinBuildHeight(){return -16;}
        public int getHeight(){return 32;}
    }

    private static List<Part> partition() {
        var result=new ArrayList<Part>(PARTS);
        for(int i=0;i<PARTS;i++)result.add(new Part());
        var ids=new HashMap<BlockPos,Integer>();
        for(var group:TimeArrayMovement.groups()){
            int id=switch(group.key()){
                case "hour" -> 1;
                case "minute" -> 2;
                case "second" -> 3;
                case "orbit" -> ORBIT;
                case "wheel" -> WHEEL;
                case "pinion_1","pinion_2","pinion_3","pinion_4" -> PINIONS+group.key().charAt(7)-'1';
                default -> throw new IllegalStateException("Unexpected clock group "+group.key());
            };
            for(var cell:group.cells())ids.put(cell.offset(),id);
        }
        for(var cell:RecursiveTimeEntropyBlueprint.cells()){
            var p=cell.offset();
            if(p.getX()==0&&p.getZ()==0&&p.getY()==-15)continue;
            int id=ids.getOrDefault(p,FRAME);
            int x=p.getX(),y=-p.getZ(),dy=Math.abs(y)-24;
            if(id==ORBIT&&x*x+dy*dy<80)id=y>0?SUN:MOON;
            // The violet track stays concentric with the axle while the hour panels unfold.
            int r2=x*x+y*y;
            if(id==FRAME&&r2>=35*35)
                id=r2<=40.5*40.5?TRACK:SECTORS+Math.floorMod((int)Math.round(Math.atan2(y,x)*6/Math.PI),12);
            result.get(id).blocks.put(p,cell.block().defaultBlockState());
        }
        return result;
    }

    // This material has no overlay texture. Store the rim in UV1.x before the sectors move
    // so a passing hand, numeral or gear can never pick up the rim's light.
    private static int rimOverlay(BlockPos p, BlockState state) {
        int depth = -p.getY();
        int r2 = p.getX()*p.getX() + p.getZ()*p.getZ();
        if ((depth == 3 || depth == 5) && r2 >= 51*51 && state.is(ConstraintCubeRegistration.TIME.get()))
            return OverlayTexture.pack(1, 10);
        if ((depth == 4 || depth == 5) && r2 >= 36*36 && r2 <= 40*40 && state.is(ConstraintCubeRegistration.SPACE.get()))
            return OverlayTexture.pack(2, 10);
        return OverlayTexture.NO_OVERLAY;
    }

    // The GPU keeps a single copy of each rigid part for every port, orientation and phase.
    private static VertexBuffer bake(Part part){
        var type=TimeArrayRingMaterial.TYPE;
        var mc=Minecraft.getInstance();
        var random=RandomSource.create(42);
        var stack=new PoseStack();
        var sides=Direction.values();
        try(var memory=new ByteBufferBuilder(262144)){
            var builder=new BufferBuilder(memory,type.mode(),type.format());
            for(var entry:part.blocks.entrySet()){
                var p=entry.getKey();
                var state=entry.getValue();
                int overlay=rimOverlay(p,state);
                var model=mc.getBlockRenderer().getBlockModel(state);
                var data=model instanceof ConstraintCubeClient.ConnectedModel connected
                        ?connected.connections(part,p,state,ModelData.EMPTY):ModelData.EMPTY;
                stack.setIdentity();
                stack.translate(p.getX()-.5,p.getY()-.5,p.getZ()-.5);
                for(int i=0;i<=sides.length;i++){
                    Direction side=i==sides.length?null:sides[i];
                    if(side!=null&&part.blocks.containsKey(p.relative(side)))continue;
                    random.setSeed(42);
                    for(var face:model.getQuads(state,side,random,data,RenderType.solid())){
                        builder.putBulkData(stack.last(),face,1,1,1,1,LightTexture.FULL_BRIGHT,overlay);
                    }
                }
            }
            var data=builder.build();
            if(data==null)return null;
            var mesh=new VertexBuffer(VertexBuffer.Usage.STATIC);
            mesh.bind();
            try{mesh.upload(data);}finally{VertexBuffer.unbind();}
            return mesh;
        }
    }

    static void beginFrame(){preparedThisFrame=false;}

    private static boolean prepare(){
        var token=Minecraft.getInstance().getBlockRenderer().getBlockModel(
                TimeArrayMovement.cells().getFirst().block().defaultBlockState());
        if(token!=modelToken){
            for(int i=0;i<PARTS;i++)if(MESH[i]!=null){MESH[i].close();MESH[i]=null;}
            modelToken=token;
            next=0;
            if(parts==null)parts=partition();
        }
        if(next<PARTS&&!preparedThisFrame){
            preparedThisFrame=true;
            long deadline=System.nanoTime()+2_000_000;
            do{
                var part=parts.get(next);
                if(!part.blocks.isEmpty())MESH[next]=bake(part);
                next++;
            }while(next<PARTS&&System.nanoTime()<deadline);
        }
        return next==PARTS;
    }

    private static final EnumMap<Direction,Matrix4f> ORIENTATION=new EnumMap<>(Direction.class);
    private static Matrix4f basis(Direction front){
        var x=RecursiveTimeEntropyBlueprint.orient(new BlockPos(1,0,0),front);
        var y=RecursiveTimeEntropyBlueprint.orient(new BlockPos(0,0,-1),front);
        var z=RecursiveTimeEntropyBlueprint.orient(new BlockPos(0,1,0),front);
        return new Matrix4f().m00(x.getX()).m01(x.getY()).m02(x.getZ())
                .m10(y.getX()).m11(y.getY()).m12(y.getZ())
                .m20(z.getX()).m21(z.getY()).m22(z.getZ()).translate(0,0,-7.5f);
    }

    public static void render(AccessPortBlockEntity port,float partial,PoseStack stack,MultiBufferSource buffers){
        if(!TimeCubeAnimationRenderer.visible(port)||!prepare()){
            TimeArrayMovingRings.track(port,false);
            return;
        }
        TimeArrayMovingRings.track(port,true);
        long start=port.cubeAnimationStartTick();
        double elapsed=Math.max(0,(port.getLevel().getGameTime()-start+(double)partial)/20);
        double time=CLOCKS.computeIfAbsent(port,p->new TimeArrayVisualClock())
                .sample(start,elapsed,System.nanoTime(),Minecraft.getInstance().isPaused());
        MECHANISM.sample(time);
        var front=port.getBlockState().getValue(AccessPortBlock.FACING);
        stack.pushPose();
        try{
            stack.translate(.5,.5,.5);
            var model=stack.last().pose().mul(ORIENTATION.computeIfAbsent(front,TimeArrayV6Renderer::basis));
            VIEW.set(RenderSystem.getModelViewMatrix()).mul(model);
            var type=TimeArrayRingMaterial.TYPE;
            type.setupRenderState();
            try{
                var shader=RenderSystem.getShader();
                shader.safeGetUniform("ClockTime").set((float)MECHANISM.t);
                shader.safeGetUniform("EclipseState").set((float)MECHANISM.swell,
                        (float)MECHANISM.contact,(float)MECHANISM.blast);
                var part=shader.safeGetUniform("Part");
                var pose=shader.safeGetUniform("PartPose");
                for(int i=0;i<PARTS;i++){
                    if(MESH[i]==null)continue;
                    part.set(i);
                    pose.set(MECHANISM.pose[i]);
                    MESH[i].bind();
                    MESH[i].drawWithShader(VIEW,RenderSystem.getProjectionMatrix(),shader);
                }
            }finally{
                VertexBuffer.unbind();
                type.clearRenderState();
            }
            LIGHTS.draw(MECHANISM,model,buffers);
        }finally{stack.popPose();}
    }
    private TimeArrayV6Renderer(){}
}
