package com.SmartAG.config;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.FunctionCounter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Configuration
public class AiExecutorConfig {

    @Bean("aiReasoningExecutor")
    public ThreadPoolExecutor aiReasoningExecutor(MeterRegistry meterRegistry) {
        return createExecutor("reasoning", 8, 32, 200, false, meterRegistry);
    }

    @Bean("aiTitleExecutor")
    public ThreadPoolExecutor aiTitleExecutor(MeterRegistry meterRegistry) {
        return createExecutor("title", 2, 8, 50, true, meterRegistry);
    }

    @Bean(value = "aiWatchdogScheduler", destroyMethod = "shutdown")
    public ScheduledExecutorService aiWatchdogScheduler() {
        return Executors.newSingleThreadScheduledExecutor(new NamedThreadFactory("ai-watchdog-"));
    }

    private ThreadPoolExecutor createExecutor(String pool,
                                              int corePoolSize,
                                              int maxPoolSize,
                                              int queueCapacity,
                                              boolean discardOnReject,
                                              MeterRegistry meterRegistry) {
        Counter rejectedCounter = Counter.builder("ai.executor.rejected.count")
                .tag("pool", pool)
                .register(meterRegistry);
        RejectedExecutionHandler rejectedExecutionHandler = (task, executor) -> {
            rejectedCounter.increment();
            long rejectedTotal = (long) rejectedCounter.count();
            int queueSize = executor.getQueue().size();
            int active = executor.getActiveCount();
            if (discardOnReject) {
                log.warn("AI线程池拒绝任务并丢弃, pool={}, rejectedTotal={}, active={}, queue={}",
                        pool, rejectedTotal, active, queueSize);
                return;
            }
            log.warn("AI线程池拒绝任务, pool={}, rejectedTotal={}, active={}, queue={}",
                    pool, rejectedTotal, active, queueSize);
            throw new RejectedExecutionException("AI线程池繁忙: " + pool);
        };
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                corePoolSize,
                maxPoolSize,
                60L,
                TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(queueCapacity),
                new NamedThreadFactory("ai-" + pool + "-"),
                rejectedExecutionHandler
        );
        executor.allowCoreThreadTimeOut(true);
        registerMetrics(pool, executor, meterRegistry);
        return executor;
    }

    private void registerMetrics(String pool, ThreadPoolExecutor executor, MeterRegistry meterRegistry) {
        Gauge.builder("ai.executor.active", executor, ThreadPoolExecutor::getActiveCount)
                .tag("pool", pool)
                .register(meterRegistry);
        Gauge.builder("ai.executor.queue", executor, value -> value.getQueue().size())
                .tag("pool", pool)
                .register(meterRegistry);
        FunctionCounter.builder("ai.executor.completed.count", executor, value -> (double) value.getCompletedTaskCount())
                .tag("pool", pool)
                .register(meterRegistry);
        FunctionCounter.builder("ai.executor.task.count", executor, value -> (double) value.getTaskCount())
                .tag("pool", pool)
                .register(meterRegistry);
    }

    private static class NamedThreadFactory implements ThreadFactory {
        private final String prefix;
        private final AtomicInteger index = new AtomicInteger(1);

        private NamedThreadFactory(String prefix) {
            this.prefix = prefix;
        }

        @Override
        public Thread newThread(Runnable task) {
            Thread thread = new Thread(task, prefix + index.getAndIncrement());
            thread.setDaemon(true);
            return thread;
        }
    }
}
