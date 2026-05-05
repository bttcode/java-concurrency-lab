package vn.bow.lab.concurrency.week1.exercise1;

import lombok.Getter;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;

@Getter
public class Order {
    private final int id;
    private final String data;
    private final Instant createdAt;

    public Order(int id, String data) {
        this.id = id;
        this.data = data;
        this.createdAt = Instant.now();
    }

    // Simulate processing complexity (e.g., model inference time)
    public void process() throws InterruptedException {
        Thread.sleep(ThreadLocalRandom.current().nextInt(10, 50));
    }

    public long getLatencyMs() {
        return Duration.between(createdAt, Instant.now()).toMillis();
    }
}
