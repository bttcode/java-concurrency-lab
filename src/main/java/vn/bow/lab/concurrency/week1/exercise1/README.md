## Exercise 1: Producer-Consumer Pattern

### The Architecture

```
3 Producers (Request generators)
      ↓
[BlockingQueue: 50 capacity]
      ↓
2 Consumers (Workers)
```

### Deep Dive: BlockingQueue

**Why BlockingQueue?**
- **Thread coordination without explicit locks** - The queue handles synchronization
- **Built-in backpressure** - Bounded queue prevents memory exhaustion
- **Natural flow control** - Producers block when full, consumers block when empty

**Critical Design Choice: Bounded vs Unbounded**

```java
// BOUNDED - Production choice for stable systems
BlockingQueue<Order> queue = new ArrayBlockingQueue<>(50);
 
// UNBOUNDED - Dangerous! Can OOM under load
BlockingQueue<Order> queue = new LinkedBlockingQueue<>();
```

**Real-world trade-off:**
- Bounded: Protects system, but may drop requests
- Unbounded: Never drops, but can crash with OutOfMemoryError
### Key Methods Deep Dive

```java
// offer() - Non-blocking, returns false if full
boolean accepted = queue.offer(item, 100, TimeUnit.MILLISECONDS);
if (!accepted) {
    // Handle rejection: retry, circuit breaker, metrics
}
 
// poll() - Non-blocking, returns null if empty
Item item = queue.poll(100, TimeUnit.MILLISECONDS);
if (item != null) {
    process(item);
}
 
// put() - BLOCKS until space available (use carefully!)
// take() - BLOCKS until item available (use carefully!)
```

### AI Application: LLM Inference Server

**Architecture:**
```
[Load Balancer]
      ↓
[Request Queue: 1000 capacity]
      ↓
[4 GPU Workers with vLLM]
```

**Configuration decisions:**
1. **Queue size = Expected burst × Avg processing time**
    - Burst: 500 req/s for 5s = 2500 requests
    - Processing: 200ms/request
    - Queue: 2500 / 4 workers = 625 (round to 1000)
2. **Rejection policy:**
    - Return 503 Service Unavailable
    - Client retries with exponential backoff
    - Alternative: Use priority queue for paid vs free tier
### Performance Analysis

**Metrics that matter:**
1. **Throughput**: Orders processed per second
2. **Latency distribution**: P50, P95, P99 (never rely on averages!)
3. **Queue saturation**: % time queue is full
4. **Resource utilization**: CPU/GPU usage per worker

**Bottleneck identification:**
```
If queue often full → Add consumers or increase processing speed
If queue often empty → Consumers idle, reduce count or add producers
If high P99 latency → Queue too small or consumers too slow
```

### Production Pattern: Graceful Shutdown

```java
// 1. Stop accepting new work
producersComplete.await();
 
// 2. Drain existing work
while (!queue.isEmpty()) {
    Thread.sleep(100);
}
 
// 3. Signal shutdown
consumers.forEach(Consumer::shutdown);
 
// 4. Wait for cleanup
executor.awaitTermination(30, TimeUnit.SECONDS);
```

**Why this matters:** Prevents request loss during deployment/restart