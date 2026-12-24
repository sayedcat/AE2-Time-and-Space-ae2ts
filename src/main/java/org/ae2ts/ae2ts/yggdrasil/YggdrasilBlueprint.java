package org.ae2ts.ae2ts.yggdrasil;

import java.io.*;
import java.util.zip.GZIPInputStream;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.*;
import net.minecraft.core.Direction;

public final class YggdrasilBlueprint {
    public static final int VERSION=32,MIN_Y=-46,MAX_Y=75,HEART_X=-2,HEART_Y=32,HEART_Z=0;
    public record Layer(short[] x,short[] z,byte[] kind){public int size(){return kind.length;}}
    private static final Layer[] LAYERS=load(VERSION,MIN_Y,MAX_Y);
    private static final class Legacy {private static final Layer[] LAYERS=load(26,-139,225);}
    public static int minY(int version){return version==26?-139:MIN_Y;}
    public static int maxY(int version){return version==26?225:MAX_Y;}
    public static int heartX(int version){return version==26?-4:HEART_X;}
    public static int heartY(int version){return version==26?95:HEART_Y;}
    public static int heartZ(int version){return version==26?2:HEART_Z;}
    public static Layer layer(int y){return layer(y,VERSION);}
    public static BlockState originState(int version){
        var ground=layer(0,version);
        for(int i=0;i<ground.size();i++)if(ground.x()[i]==0&&ground.z()[i]==0)return state(ground.kind()[i]);
        return Blocks.AIR.defaultBlockState();
    }
    public static Layer layer(int y,int version){return y<minY(version)||y>maxY(version)?new Layer(new short[0],new short[0],new byte[0]):(version==26?Legacy.LAYERS:LAYERS)[y-minY(version)];}
    private static Layer[] load(int version,int minY,int maxY){
        try(var in=new DataInputStream(new GZIPInputStream(java.util.Objects.requireNonNull(YggdrasilBlueprint.class.getResourceAsStream("/data/ae2ts/yggdrasil/tree_v"+version+".bin.gz"))))){
            if(in.readInt()!=0x59474731||in.readInt()!=minY||in.readInt()!=maxY)throw new IOException("Blueprint version");
            int expected=in.readInt(),count=0;var layers=new Layer[maxY-minY+1];
            for(int y=minY;y<=maxY;y++){
                int size=in.readInt();if(size<0||size>60000)throw new IOException("Layer size");
                var x=new short[size];var z=new short[size];var kind=new byte[size];
                for(int i=0;i<size;i++){x[i]=in.readShort();z[i]=in.readShort();kind[i]=in.readByte();if(kind[i]<0||kind[i]>4)throw new IOException("Material");}
                layers[y-minY]=new Layer(x,z,kind);count+=size;
            }
            if(count!=expected||in.read()!=-1)throw new IOException("Blueprint count");return layers;
        }catch(IOException e){throw new ExceptionInInitializerError(e);}
    }
    public static BlockState state(byte kind){return switch(kind){
        case 0->Blocks.AIR.defaultBlockState();
        case 1->YggdrasilRegistration.LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.Y);
        case 2->YggdrasilRegistration.LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT,true).setValue(LeavesBlock.DISTANCE,1).setValue(LeavesBlock.WATERLOGGED,false);
        case 3->YggdrasilRegistration.ROOT.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.Y);
        case 4->YggdrasilRegistration.HEARTCORE.get().defaultBlockState();
        default->throw new IllegalArgumentException("Material");};}
    private YggdrasilBlueprint(){}
}
