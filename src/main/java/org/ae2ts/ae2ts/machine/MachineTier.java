package org.ae2ts.ae2ts.machine;

public final class MachineTier {
    public static final int ASSEMBLY_SLOT_CAPACITY = 8_192;
    public static int level(String machine){return switch(machine){case "injector"->1;case "engraver"->2;case "assembly"->3;case "factory"->4;case "hollow"->5;default->throw new IllegalArgumentException(machine);};}
    public static long capacity(int tier){return switch(tier){case 1->1024;case 2->16384;case 3->ASSEMBLY_SLOT_CAPACITY;case 4->524288;case 5->Long.MAX_VALUE;default->throw new IllegalArgumentException();};}
    public static long tasks(int tier){return switch(tier){case 4->65_536L;case 5->262_144L;case 1,2,3->1L;default->throw new IllegalArgumentException();};}
    public static long copies(int source,int target){if(source>target)throw new IllegalArgumentException();return 1L<<(4*(target-source));}
    public static long maxParallelCopies(int source,int target){return Math.max(copies(source,target),target>=4?tasks(target):1L);}
    public static int duration(int ticks,int source,int target){if(target==4)return 5;if(target==5)return 1;long divisor=1L<<(2*(target-source));return (int)Math.max(1,((long)ticks+divisor-1)/divisor);}
    private MachineTier(){}
}
