package org.ae2ts.ae2ts.storage.cosmic;

public final class CosmicCounterScope {
    private static final ThreadLocal<Integer> DEPTH=ThreadLocal.withInitial(()->0);
    private static final ThreadLocal<Boolean> COSMIC=ThreadLocal.withInitial(()->false);
    private static final ThreadLocal<java.util.Set<java.util.UUID>> SEEN=ThreadLocal.withInitial(java.util.HashSet::new);
    public static boolean active(){return COSMIC.get();}
    public static void markCosmic(){if(DEPTH.get()>0)COSMIC.set(true);}
    public static void enter(){DEPTH.set(DEPTH.get()+1);}
    public static boolean first(java.util.UUID id){return !active()||SEEN.get().add(id);}
    public static void leave(){int next=DEPTH.get()-1;if(next==0){DEPTH.remove();SEEN.remove();COSMIC.remove();}else DEPTH.set(next);}
    private CosmicCounterScope(){}
}
