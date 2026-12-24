package org.ae2ts.ae2ts;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.EcoOutputCompatibility;
import appeng.api.stacks.AEKey;
import appeng.api.config.Actionable;
import java.util.UUID;
import java.math.BigInteger;
@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class EcoOutputTests {
 public static class OldApi {
  public long insertForJob(UUID id,AEKey key,long n,Actionable mode){return n;}
  public BigInteger insertExactForJob(UUID id,AEKey key,BigInteger n,Actionable mode){return n;}
 }
 public static class NewApi {}
 public static class WrongApi {
  public int insertForJob(UUID id,AEKey key,long n,Actionable mode){return 0;}
  public BigInteger insertExactForJob(UUID id,AEKey key,BigInteger n,Actionable mode){return n;}
 }
 @GameTest(template="empty",timeoutTicks=40)
 public static void capabilityGate(GameTestHelper h){
  h.assertTrue(EcoOutputCompatibility.supports(OldApi.class),"old return API remains supported");
  h.assertTrue(!EcoOutputCompatibility.supports(NewApi.class),"missing API refused");
  h.assertTrue(!EcoOutputCompatibility.supports(WrongApi.class),"changed signature refused");
  h.succeed();
 }
}
