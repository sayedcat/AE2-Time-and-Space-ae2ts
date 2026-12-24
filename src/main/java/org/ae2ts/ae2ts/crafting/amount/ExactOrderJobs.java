package org.ae2ts.ae2ts.crafting.amount;

import java.util.concurrent.*;
import java.util.function.Supplier;

public final class ExactOrderJobs {
    private static final ThreadPoolExecutor WORKER = new ThreadPoolExecutor(1,1,30,TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(16),task -> {
                var thread = new Thread(task,"AE2TS exact crafting planner"); thread.setDaemon(true); return thread;
            },new ThreadPoolExecutor.AbortPolicy());
    private ExactOrderJobs() {}
    public static <T> Future<T> submit(Supplier<T> calculation) {
        WORKER.purge();
        return WORKER.submit(calculation::get);
    }
}
