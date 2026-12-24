package org.ae2ts.ae2ts;

import appeng.api.parts.PartHelper;
import appeng.core.definitions.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.meinterface.*;

@GameTestHolder(Ae2ts.MOD_ID)
@PrefixGameTestTemplate(false)
public final class InterfaceFluxAbsentGameTests {
    @GameTest(template="empty",timeoutTicks=140)
    public static void optionalAbsenceAllPartsStillWork(GameTestHelper h) {
        h.setBlock(1,3,2,AEBlocks.CREATIVE_ENERGY_CELL.block());
        var pos=h.absolutePos(new BlockPos(2,3,2));
        PartHelper.setPart(h.getLevel(),pos,null,null,AEParts.GLASS_CABLE.item(appeng.api.util.AEColor.TRANSPARENT));
        var time=PartHelper.setPart(h.getLevel(),pos,Direction.NORTH,null,TimeTechInterfaceRegistration.TIME_PART.get());
        var catchup=PartHelper.setPart(h.getLevel(),pos,Direction.UP,null,TimeTechInterfaceRegistration.CATCHUP_PART.get());
        var surpass=PartHelper.setPart(h.getLevel(),pos,Direction.SOUTH,null,TimeTechInterfaceRegistration.SURPASS_PART.get());
        surpass.setInfinityMode(true);
        h.runAtTickTime(80,()->{
            for(var part:java.util.List.of(time,catchup,surpass)) {
                h.assertTrue(part.getMainNode().isActive(),"All three part tiers remain online without AppliedFlux");
                h.assertTrue(!part.fluxAccess().supported(),"No substitute FE resource is created");
                h.assertTrue(h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK,pos,part.getSide())==null,"No FE capability without AppliedFlux");
                h.assertTrue(part.fluxAccess().receiveEnergy(100,false)==0,"Direct cached handler safely rejects without dependency");
                part.fluxAccess().tick();
            }
            h.assertTrue(surpass.infinityMode(),"Existing infinity switch remains usable");h.succeed();
        });
    }
}
