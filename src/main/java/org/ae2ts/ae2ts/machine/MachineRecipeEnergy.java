package org.ae2ts.ae2ts.machine;

public final class MachineRecipeEnergy {
    public static double reducedFE(double originalFE){
        return originalFE/(originalFE>0&&originalFE%10==0?160.0:16.0);
    }
    private MachineRecipeEnergy(){}
}
