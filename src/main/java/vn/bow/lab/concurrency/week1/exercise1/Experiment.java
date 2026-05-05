package vn.bow.lab.concurrency.week1.exercise1;

import vn.bow.lab.concurrency.util.StatisticsUtil;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

public class Experiment {

    // Metrics tracking
    public static final AtomicInteger ordersGenerated = new AtomicInteger(0);
    public static final AtomicInteger ordersProcessed = new AtomicInteger(0);
    public static final AtomicInteger queueRejections = new AtomicInteger(0);

    public static void main(String[] args) throws InterruptedException {
        System.out.println("=== EXERCISE 1: Producer-Consumer Pattern ===\n");

        // Configuration
        final int NUM_PRODUCERS = 4;
        final int NUM_CONSUMERS = 2;
        final int ORDERS_PER_PRODUCER = 200;
        final int QUEUE_CAPACITY = 50;  // Bounded queue for backpressure

        // DESIGN DECISION: Why bounded queue?
        // 1. Prevents memory exhaustion under load spikes
        // 2. Provides natural backpressure mechanism
        // 3. Forces handling of overflow scenarios
        // Trade-off: May drop requests vs unbounded queue that crashes with OOM
        BlockingQueue<Order> queue = new ArrayBlockingQueue<>(QUEUE_CAPACITY);

        CountDownLatch producersComplete = new CountDownLatch(NUM_PRODUCERS);
        List<Consumer> consumers = new ArrayList<>();

        Instant startTime = Instant.now();

        // Start consumers first (workers ready before requests arrive)
        for (int i = 0; i < NUM_CONSUMERS; i++) {
            Consumer consumer = new Consumer(queue, i + 1);
            consumers.add(consumer);
            new Thread(consumer, "Consumer-" + (i + 1)).start();
        }

        // Start producers
        for (int i = 0; i < NUM_PRODUCERS; i++) {
            new Thread(
                    new Producer(queue, i + 1, ORDERS_PER_PRODUCER, producersComplete),
                    "Producer-" + (i + 1)
            ).start();
        }

        // Wait for all producers to finish
        producersComplete.await();
        System.out.println("\n📊 All producers completed. Waiting for queue to drain...");

        // Wait for queue to empty
        while (!queue.isEmpty()) {
            Thread.sleep(100);
        }

        // Shutdown consumers gracefully
        consumers.forEach(Consumer::shutdown);
        Thread.sleep(500); // Allow consumers to finish current work

        Instant endTime = Instant.now();
        long totalTimeMs = Duration.between(startTime, endTime).toMillis();

        // ANALYSIS: Calculate comprehensive metrics
        System.out.println("\n" + "=".repeat(50));
        System.out.println("PERFORMANCE ANALYSIS");
        System.out.println("=".repeat(50));

        System.out.println("\n📈 Throughput Metrics:");
        System.out.println("  Total orders generated: " + ordersGenerated.get());
        System.out.println("  Total orders processed: " + ordersProcessed.get());
        System.out.println("  Orders rejected (backpressure): " + queueRejections.get());
        System.out.println("  Success rate: " +
                String.format("%.2f%%", (ordersProcessed.get() * 100.0 / ordersGenerated.get())));

        double throughput = ordersProcessed.get() / (totalTimeMs / 1000.0);
        System.out.println("  Throughput: " + String.format("%.2f orders/sec", throughput));
        System.out.println("  Total time: " + totalTimeMs + " ms");

        // Latency analysis
        List<Long> allLatencies = new ArrayList<>();
        consumers.forEach(c -> allLatencies.addAll(c.getLatencies()));
        allLatencies.sort(Long::compareTo);

        if (!allLatencies.isEmpty()) {
            System.out.println("\n⏱️  Latency Distribution:");
            System.out.println("  P50: " + StatisticsUtil.getPercentile(allLatencies, 0.5) + " ms");
            System.out.println("  P95: " + StatisticsUtil.getPercentile(allLatencies, 0.95) + " ms");
            System.out.println("  P99: " + StatisticsUtil.getPercentile(allLatencies, 0.99) + " ms");
            System.out.println("  Max: " + allLatencies.getLast() + " ms");
        }

        System.out.println("\n💡 KEY INSIGHTS:");
        System.out.println("  • Queue capacity: " + QUEUE_CAPACITY +
                " (tuning affects rejection rate)");
        System.out.println("  • Producer/Consumer ratio: " + NUM_PRODUCERS + ":" + NUM_CONSUMERS);
        if (queueRejections.get() > 0) {
            System.out.println("  ⚠️  Backpressure detected! Consider:");
            System.out.println("     - Increase consumers (scale workers)");
            System.out.println("     - Increase queue size (more buffering)");
            System.out.println("     - Rate-limit producers (admission control)");
        }
    }
}
