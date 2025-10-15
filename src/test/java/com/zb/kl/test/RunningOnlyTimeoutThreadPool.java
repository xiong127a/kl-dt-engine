package com.zb.kl.test;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

public class RunningOnlyTimeoutThreadPool {

    /** 线程池：核心=最大=2，队列=3，方便演示 */
    private static final ThreadPoolExecutor POOL = new ThreadPoolExecutor(
            2, 2, 0L, TimeUnit.MILLISECONDS,
            new ArrayBlockingQueue<>(3),
            new ThreadFactory() {
                private int seq = 1;

                @Override
                public Thread newThread(Runnable r) {
                    return new Thread(r, "worker-" + seq++);
                }
            }) {
        /** 任务刚被线程拿走时调用 */
        @Override
        protected void beforeExecute(Thread t, Runnable r) {
            super.beforeExecute(t, r);
            if (r instanceof TimedRunnable) {
                ((TimedRunnable) r).startTimeout(t);   // 启动 10 min 倒计时
            }
        }

        /** 任务结束（正常/异常/中断）时调用 */
        @Override
        protected void afterExecute(Runnable r, Throwable t) {
            super.afterExecute(r, t);
            if (r instanceof TimedRunnable) {
                ((TimedRunnable) r).cancelTimeout();   // 清理定时器
            }
        }
    };

    /** 包装器：只在任务开始跑后才启动超时逻辑 */
    static class TimedRunnable implements Runnable {
        private final Runnable realTask;
        private final long timeoutMillis = TimeUnit.MINUTES.toMillis(10);
        private volatile Thread runner;          // 正在跑该任务的线程
        private volatile ScheduledFuture<?> timeoutFuture;
        private final AtomicBoolean interrupted = new AtomicBoolean(false);

        TimedRunnable(Runnable realTask) {
            this.realTask = realTask;
        }

        /** 由 beforeExecute 调用，真正开始跑才计时 */
        void startTimeout(Thread t) {
            this.runner = t;
            // 10 分钟后如果还没跑完，就中断当前线程
            this.timeoutFuture = getScheduledExecutor()
                    .schedule(() -> {
                        if (runner != null && !interrupted.getAndSet(true)) {
                            System.out.printf("[%s] 任务 %s 运行超时，将被中断\n",
                                    runner.getName(), realTask);
                            runner.interrupt();
                        }
                    }, timeoutMillis, TimeUnit.MILLISECONDS);
        }

        /** 由 afterExecute 调用，任务结束就取消计时器 */
        void cancelTimeout() {
            if (timeoutFuture != null) {
                timeoutFuture.cancel(false);
            }
            runner = null;
        }

        @Override
        public void run() {
            System.out.printf("[%s] 任务 %s 开始\n",
                    Thread.currentThread().getName(), realTask);
            try {
                realTask.run();          // 跑真正的业务
                if (interrupted.get()) {
                    System.out.printf("[%s] 任务 %s 因中断提前退出\n",
                            Thread.currentThread().getName(), realTask);
                } else {
                    System.out.printf("[%s] 任务 %s 正常结束\n",
                            Thread.currentThread().getName(), realTask);
                }
            } catch (Exception e) {
                System.out.printf("[%s] 任务 %s 异常退出: %s\n",
                        Thread.currentThread().getName(), realTask, e);
            }
        }

        @Override
        public String toString() {
            return realTask.toString();
        }
    }

    /** 对外提交入口：自动包上 TimedRunnable */
    public static void submit(Runnable task) {
        POOL.execute(new TimedRunnable(task));
    }

    /** 演示主方法 */
    public static void main(String[] args) throws InterruptedException {


        // 丢 5 个任务，池 2 线程 + 3 队列，最后一个会被 reject
        for (int i = 1; i <= 5; i++) {
            final int no = i;
            try {
                submit(() -> {
                    // 任务 i 跑 i 分钟，T4/T5 会超时
                    try {
                        TimeUnit.MINUTES.sleep(no);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            } catch (RejectedExecutionException e) {
                System.out.println("任务 " + no + " 被拒绝（队列满）");
            }
        }

        /*// 每 30 秒打印线程池状态
        ScheduledExecutorService monitor =
                Executors.newSingleThreadScheduledExecutor();
        monitor.scheduleAtFixedRate(() ->
                        System.out.printf("【线程池】活跃=%d, 队列=%d, 已完成=%d\n",
                                POOL.getActiveCount(), POOL.getQueue().size(),
                                POOL.getCompletedTaskCount()),
                0, 30, TimeUnit.SECONDS);

        TimeUnit.MINUTES.sleep(15);   // 观察足够长
        monitor.shutdown();
        POOL.shutdown();*/
    }

    /** 让线程池内部能拿到 ScheduledExecutor 做定时器 */
    private static ScheduledExecutorService getScheduledExecutor() {
        return ScheduledHolder.HOLDER;
    }

    private static class ScheduledHolder {
        private static final ScheduledExecutorService HOLDER =
                Executors.newScheduledThreadPool(2);
    }
}