package org.ae2ts.ae2ts;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.neoforged.neoforge.gametest.*;
import org.ae2ts.ae2ts.compat.java25.SharedRandomGuard;

@GameTestHolder("ae2ts") @PrefixGameTestTemplate(false)
public final class Java25RandomGameTests {
    static boolean guarded(Object random){
        try {var field=Arrays.stream(random.getClass().getDeclaredFields()).filter(f->f.getName().endsWith("ae2ts$sharedRandom")).findFirst().orElseThrow();field.setAccessible(true);return field.getBoolean(random);}
        catch(ReflectiveOperationException ex){throw new RuntimeException(ex);}
    }
    @GameTest(template="empty",timeoutTicks=400)
    public static void runtimeSelectionSequenceReseedingGaussianAndConcurrentDraws(GameTestHelper h)throws Exception {
        var random=new LegacyRandomSource(123456789L);var expected=new LegacyRandomSource(123456789L);
        h.assertTrue(!guarded(random),"Unrelated legacy sources retain original thread checks");
        SharedRandomGuard.protect(random);
        h.assertTrue(guarded(random)==SharedRandomGuard.JAVA_25,"Guard activates only on Java 25; actual="+Runtime.version());
        for(int i=0;i<10000;i++){
            h.assertTrue(random.nextInt()==expected.nextInt(),"Original nextInt sequence "+i);
            h.assertTrue(random.nextInt(731)==expected.nextInt(731),"Original bounded sequence "+i);
            h.assertTrue(random.nextLong()==expected.nextLong(),"Original nextLong sequence "+i);
            h.assertTrue(random.nextDouble()==expected.nextDouble(),"Original double sequence "+i);
            h.assertTrue(random.nextGaussian()==expected.nextGaussian(),"Original Gaussian sequence "+i);
        }
        random.setSeed(17);expected.setSeed(17);for(int i=0;i<100;i++)h.assertTrue(random.nextGaussian()==expected.nextGaussian(),"Reseeding resets Gaussian cache");
        if(SharedRandomGuard.JAVA_25){
            var unprotected=new LegacyRandomSource(19);var baselineStart=new CountDownLatch(1);var baselinePool=Executors.newFixedThreadPool(8);var baseline=new ArrayList<Future<?>>();int failures=0;
            try{
                for(int t=0;t<8;t++)baseline.add(baselinePool.submit(()->{baselineStart.await();for(int i=0;i<100000;i++)unprotected.next(32);return null;}));
                baselineStart.countDown();
                for(var future:baseline)try{future.get(20,TimeUnit.SECONDS);}catch(ExecutionException ex){
                    h.assertTrue(ex.getCause().toString().contains("Accessing LegacyRandomSource from multiple threads"),"Original failure matches supplied crash: "+ex.getCause());failures++;
                }
                h.assertTrue(failures>0,"Unprotected original reproduces supplied threading exception under forced concurrent access");
                System.out.println("AE2TS_JAVA25_UNPROTECTED_RACE_REPRODUCED failures="+failures);
            }finally{baselinePool.shutdownNow();}
            int threads=8,draws=100000;long seed=19;
            random.setSeed(seed);var start=new CountDownLatch(1);var pool=Executors.newFixedThreadPool(threads);var futures=new ArrayList<Future<Long>>();
            try{
                for(int t=0;t<threads;t++)futures.add(pool.submit(()->{start.await();long sum=0;for(int i=0;i<draws;i++)sum+=random.next(32);return sum;}));
                start.countDown();long actual=0;for(var future:futures)actual+=future.get(20,TimeUnit.SECONDS);
                expected.setSeed(seed);long sum=0;for(int i=0;i<threads*draws;i++)sum+=expected.nextInt();
                h.assertTrue(actual==sum&&random.nextInt()==expected.nextInt(),"Eight simultaneous callers retain all 800000 original LCG draws and final state");
                futures.clear();
                var mixed=new ArrayList<Future<?>>();
                for(int t=0;t<threads;t++)mixed.add(pool.submit(()->{for(int i=0;i<20000;i++){if(i%127==0)random.setSeed(i);else if(i%3==0)h.assertTrue(Double.isFinite(random.nextGaussian()),"Concurrent Gaussian finite");else random.nextLong();}}));
                for(var future:mixed)future.get(20,TimeUnit.SECONDS);
            }finally{pool.shutdownNow();}
        }
        System.out.println("AE2TS_JAVA25_RANDOM_SEQUENCE_CONCURRENCY_PASSED runtime="+Runtime.version());h.succeed();
    }
    @GameTest(template="empty",timeoutTicks=120)
    public static void serverWorldAndPlayerSourcesAreSelectedWithoutReplacingThem(GameTestHelper h){
        var level=h.getLevel();var worldRandom=level.random;var player=GameTestPlayers.create(h);
        try{
            var playerRandom=player.getRandom();
            h.assertTrue(worldRandom instanceof SharedRandomGuard&&playerRandom instanceof SharedRandomGuard,"Original source class supports narrow opt-in");
            h.assertTrue(guarded(worldRandom)==SharedRandomGuard.JAVA_25&&guarded(playerRandom)==SharedRandomGuard.JAVA_25,"Real server world and server player sources selected only under Java 25");
            h.assertTrue(level.random==worldRandom&&player.getRandom()==playerRandom,"Existing random instances and seeds were not replaced");
            for(int i=0;i<1000;i++){level.random.nextInt(10);player.getRandom().nextInt(10);}
            System.out.println("AE2TS_JAVA25_WORLD_PLAYER_PASSED runtime="+Runtime.version());h.succeed();
        }finally{level.getServer().getPlayerList().remove(player);}
    }
}
