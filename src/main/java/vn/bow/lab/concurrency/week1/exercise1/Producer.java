package vn.bow.lab.concurrency.week1.exercise1;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

public class Producer implements Runnable {
    private final BlockingQueue<Order> queue;
    private final int producerId;
    private final int ordersToGenerate;
    private final CountDownLatch shutdownLatch;

    public Producer(BlockingQueue<Order> queue, int producerId,
                    int ordersToGenerate, CountDownLatch shutdownLatch) {
        this.queue = queue;
        this.producerId = producerId;
        this.ordersToGenerate = ordersToGenerate;
        this.shutdownLatch = shutdownLatch;
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < ordersToGenerate; i++) {
                Order order = new Order(
                        Experiment.ordersGenerated.incrementAndGet(),
                        "Producer-" + producerId + "-Order-" + i
                );

                // CRITICAL: offer() with timeout prevents producer blocking forever
                // In production: implement exponential backoff or circuit breaker
                boolean accepted = queue.offer(order, 100, TimeUnit.MILLISECONDS);

                if (!accepted) {
                    Experiment.queueRejections.incrementAndGet();
                    System.err.println("⚠️  Queue full! Producer-" + producerId +
                            " dropping order " + order.getId());
                }

                // Simulate variable request rate
                Thread.sleep(ThreadLocalRandom.current().nextInt(5, 20));
            }
            System.out.println("✅ Producer-" + producerId + " completed");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Producer-" + producerId + " interrupted");
        } finally {
            shutdownLatch.countDown();
        }
    }
}
