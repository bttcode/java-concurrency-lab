package vn.bow.lab.concurrency.week1.exercise1;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class Consumer implements Runnable {
    private final BlockingQueue<Order> queue;
    private final int consumerId;
    private final List<Long> latencies = new ArrayList<>();
    private volatile boolean running = true;

    public Consumer(BlockingQueue<Order> queue, int consumerId) {
        this.queue = queue;
        this.consumerId = consumerId;
    }

    @Override
    public void run() {
        try {
            while (running || !queue.isEmpty()) {
                // CRITICAL: poll() with timeout allows checking running flag
                Order order = queue.poll(100, TimeUnit.MILLISECONDS);

                if (order != null) {
                    order.process();
                    Experiment.ordersProcessed.incrementAndGet();
                    latencies.add(order.getLatencyMs());

                    if (Experiment.ordersProcessed.get() % 100 == 0) {
                        System.out.println("Consumer-" + consumerId +
                                " processed: " + Experiment.ordersProcessed.get());
                    }
                }
            }
            System.out.println("✅ Consumer-" + consumerId + " completed");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Consumer-" + consumerId + " interrupted");
        }
    }

    public void shutdown() {
        running = false;
    }

    public List<Long> getLatencies() {
        return new ArrayList<>(latencies);
    }
}
