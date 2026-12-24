package org.ae2ts.ae2ts.yggdrasil;

public final class HeartcorePulse {
    public static double beat(double phase,double center,double width){
        double distance=phase-center;distance-=Math.floor(distance+.5);
        return Math.exp(-Math.pow(distance/width,2));
    }
    public static double pulse(double phase){return beat(phase,.20,.037)+.62*beat(phase,.36,.042);}
    public static double horizontal(double phase){return 1+.032*pulse(phase)-.009*recoil(phase);}
    public static double vertical(double phase){return 1-.018*pulse(phase)+.012*recoil(phase);}
    public static double shake(double phase){return .075/32*pulse(phase)*Math.sin(2*Math.PI*phase*15);}
    private static double recoil(double phase){return beat(phase,.245,.034)+.62*beat(phase,.408,.036);}
    private HeartcorePulse(){}
}
