package org.ae2ts.ae2ts.crafting.memory;
/** No JEI dependency: receiving server state must also work without JEI installed. */
public final class MemoryClient {
 public static final java.util.Set<String> RECIPES=new java.util.LinkedHashSet<>();
 public static void sync(java.util.List<net.minecraft.resources.ResourceLocation> ids){RECIPES.clear();ids.forEach(id->RECIPES.add(id.toString()));}
 private MemoryClient(){}
}
