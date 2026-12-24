package org.ae2ts.ae2ts.engraver.client;

import java.util.*;

public final class TimeEngraverAnimation {
    public record Pixel(boolean top,int x,int y,int color){}
    private static final int ICE=0xe1faff,BLUE=0x63b2e1,TRAIL=0xa3def7;
    private static final Map<Integer,List<Pixel>> CACHE=new LinkedHashMap<>(32,.75f,true){
        @Override protected boolean removeEldestEntry(Map.Entry<Integer,List<Pixel>> e){return size()>32;}
    };
    public static List<Pixel> cached(double seconds,int cards){
        int frame=(int)Math.floor(((seconds%6)+6)%6*60),key=cards*360+frame;
        synchronized(CACHE){return CACHE.computeIfAbsent(key,k->sample(frame/60.0,cards));}
    }
    public static int color(boolean top,int x,int y,double seconds,int cards){
        double t=((seconds%6)+6)%6;int color=-1;
        if(top&&x>=5&&x<=10&&y>=4&&y<=10){
            if(t<.8){if(y==5+Math.min(4,(int)Math.floor(t/.8*5))&&x>=6&&x<=9)color=TRAIL;}
            else if(t<4.4){
                double sweep=(t-.8)/1.2;int pass=Math.min(2,(int)Math.floor(sweep));double u=sweep-pass;
                int hx=(int)Math.floor(5+(pass%2==1?1-u:u)*5),hy=5+pass*2;
                if(y>=hy-1&&y<=hy+1&&x==hx)color=ICE;
                else if(y==hy&&Math.abs(x-hx)<=2)color=TRAIL;
                else if(y==5||y==7||y==9){int row=(y-5)/2;if(row<pass||(row==pass&&(pass%2==1?x>=hx:x<=hx)))color=BLUE;}
            }else if(t<5.3){if((y==5||y==7||y==9)&&x>=6&&x<=9)color=ICE;}
            else if(cards>1&&(y==5||y==7||y==9)&&x>=6&&x<=9)color=TRAIL;
        }
        if(!top&&x>=4&&x<=11&&y>=3&&y<=9&&(y==5||y==7)&&x>=5&&x<=10){
            double progress=Math.clamp((t-(y==5?.8:2.6))/1.8,0,1);
            if(x<=5+progress*5)color=t>=4.4&&t<5.3?ICE:TRAIL;
        }
        if(!top&&y==13&&(x==5||x==8||x==10)&&t>=5.1&&t<5.85){
            int i=x==5?0:x==8?1:2;if((t-5.1)/.2>=i)color=ICE;
        }
        return color;
    }
    public static List<Pixel> sample(double seconds,int cards){
        var pixels=new ArrayList<Pixel>(64);
        for(boolean top:new boolean[]{true,false})for(int y=0;y<16;y++)for(int x=0;x<16;x++){
            int c=color(top,x,y,seconds,cards);if(c>=0)pixels.add(new Pixel(top,x,y,c));
        }return List.copyOf(pixels);
    }
    private TimeEngraverAnimation(){}
}
