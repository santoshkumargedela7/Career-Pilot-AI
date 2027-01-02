export const quizzes = {
  "Core Java": [
    ["Which pair must agree for equal keys in a HashMap?", "hashCode values", "Memory addresses", "Insertion positions", "Equal objects must have the same hash code. Collisions can still occur."],
    ["Which operation updates a counter atomically?", "AtomicInteger.incrementAndGet()", "volatile count++", "Reading a final field", "An atomic increment combines read, change and write in one atomic operation."],
    ["What does try-with-resources guarantee on normal or exceptional exit?", "Closing initialized resources", "Swallowing exceptions", "Committing transactions", "AutoCloseable resources close in reverse initialization order."]
  ],
  "Java 8": [
    ["Which operation turns nested streams into a single stream?", "flatMap", "filter", "peek", "flatMap maps each item to a stream and flattens the results."],
    ["Which operation triggers stream evaluation?", "collect", "map", "sorted", "collect is terminal. Intermediate operations build a lazy pipeline."],
    ["Which computes a fallback only for an empty Optional?", "orElseGet(supplier)", "orElse(expensive())", "get()", "orElseGet invokes the supplier only when the value is absent."]
  ],
  "Spring Boot": [
    ["By default, which escaping exception rolls back a Spring transaction?", "RuntimeException", "IOException", "SQLException", "Unchecked exceptions and errors trigger rollback by default."],
    ["What can bypass proxy-based @Transactional advice?", "A direct call through this", "An external call through the proxy", "A repository query inside the method", "Self-invocation skips the intercepting proxy."],
    ["Which endpoint normally reports Actuator health?", "/actuator/health", "/status/live", "/boot/check", "The default web base path is /actuator and the endpoint ID is health."]
  ],
  "Microservices": [
    ["What limits repeated calls to an unhealthy downstream service?", "Circuit breaker", "Service registry", "Load balancer alone", "An open circuit fails fast and later probes for recovery."],
    ["Which design reliably couples a database write to an outgoing event?", "Transactional outbox", "Publish before commit", "Two independent writes", "Store the event with the business record in one transaction and relay later."],
    ["What helps prevent duplicate payment effects after a timeout?", "Persist an idempotency key atomically with the result", "Increase retry count", "Use a fresh request ID each time", "Retries reuse the same key so the original result can be returned."]
  ],
  Kafka: [
    ["Where is record order guaranteed?", "Within one partition", "Across all topics", "Across all partitions", "Offsets order records within a partition."],
    ["Six consumers in one standard group read three partitions. How many can receive assignments at once?", "Three", "Six", "One", "Each partition is assigned to only one group member at a time."],
    ["A consumer crashes after writing to a database but before committing its offset. What can happen?", "Duplicate processing", "The partition disappears", "The producer rolls back", "The next consumer can replay the record. Use idempotent writes."]
  ],
  "System design": [
    ["What reduces a cache stampede for a single hot key?", "Coalesce concurrent misses", "Disable expiration everywhere", "Retry every miss immediately", "One request fetches the data and shares the result with waiters."],
    ["Which metric helps diagnose slow requests hidden by a good mean?", "p99 latency", "Total users", "Average payload size", "The 99th percentile highlights tail latency."],
    ["What often causes stale reads after a successful primary write?", "Asynchronous replica lag", "An index on the primary", "HTTP compression", "Read from the primary when a client needs read-after-write consistency."]
  ]
};
export function weaknesses(history) {
  const groups=new Map();
  for(const row of history) {
    if(row.score==null || !Number.isFinite(Number(row.score))) continue;
    const topic=row.topic.split(" · ")[0].trim();
    const key=topic.toLowerCase();
    const group=groups.get(key)||{topic,sum:0,count:0};
    group.sum+=Number(row.score);
    group.count++;
    groups.set(key,group);
  }
  return Array.from(groups.values(),g=>({...g,average:g.sum/g.count})).sort((a,b)=>a.average-b.average);
}
export function schedule(start,end,minutes,years,ranked) {
  const days=Math.round((Date.parse(end)-Date.parse(start))/86400000);
  if(!Number.isInteger(days)||days<1||days>365) return [];
  const focus=ranked.filter(x=>x.average<7).map(x=>x.topic);
  const others=Object.keys(quizzes).filter(x=>!focus.includes(x));
  const topics=others.length?others:Object.keys(quizzes);
  const level=years<2?"Foundation":years<5?"Intermediate":"Advanced";
  const review=Math.floor(minutes/4), mock=Math.floor(minutes/2);
  return Array.from({length:days},(_,i)=>({
    date:new Date(Date.parse(start)+86400000*i).toISOString().slice(0,10),
    topic:focus.length && i%2===0?focus[(i/2)%focus.length]:topics[focus.length?Math.floor(i/2)%topics.length:i%topics.length],
    level,review,mock,revision:minutes-review-mock
  }));
}
