package org.ae2ts.ae2ts;

import net.minecraft.gametest.framework.*;
import net.minecraft.resources.FileToIdConverter;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.block.RecursiveTimeEntropyBlueprint;
import org.ae2ts.ae2ts.cosmiceye.CosmicEyeStructure;
import org.ae2ts.ae2ts.hollow.HollowStructure;
import org.ae2ts.ae2ts.hollow.HollowBlueprint;
import org.ae2ts.ae2ts.spatial.SpatialStructure;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class PrivateBlueprintGameTests {
    @GameTest(template="empty",timeoutTicks=80)
    public static void privateBlueprintsLoadAndForeignDatapackScannerCannotSeeThem(GameTestHelper h){
        var manager=h.getLevel().getServer().getResourceManager();
        var scanned=FileToIdConverter.json("multiblock").listMatchingResources(manager);
        h.assertTrue(scanned.keySet().stream().noneMatch(id->id.getNamespace().equals("ae2ts")),"Actual DE FileToIdConverter scan sees no AE2TS private blueprints");
        for(String name:new String[]{"cosmic_eye","hollow_dimension","hollow_dimension_open","progressive_spatial_entropy","recursive_time_entropy_array"}){
            h.assertTrue(PrivateBlueprintGameTests.class.getResource("/ae2ts/blueprints/"+name+".json")!=null,"Private classpath blueprint exists: "+name);
            h.assertTrue(PrivateBlueprintGameTests.class.getResource("/data/ae2ts/multiblock/"+name+".json")==null,"Conflicting datapack resource removed: "+name);
        }
        h.assertTrue(CosmicEyeStructure.cells().size()==10573&&CosmicEyeStructure.materials().size()==8,"Cosmic eye loader and JEI material source unchanged");
        h.assertTrue(HollowStructure.cells().size()==36784&&HollowBlueprint.open().pieces().size()==39&&HollowBlueprint.legacy().cells().size()==4080&&HollowBlueprint.legacy().links().size()==24,"Hollow blueprint and animation links load from new path");
        h.assertTrue(!SpatialStructure.cells().isEmpty()&&SpatialStructure.materials().values().stream().mapToInt(Integer::intValue).sum()==SpatialStructure.cells().size(),"Spatial shell and material source load from new path");
        h.assertTrue(!RecursiveTimeEntropyBlueprint.cells().isEmpty()&&RecursiveTimeEntropyBlueprint.materials().values().stream().mapToInt(Integer::intValue).sum()==RecursiveTimeEntropyBlueprint.cells().size(),"Recursive time shell and material source load from new path");
        h.succeed();
    }
}
