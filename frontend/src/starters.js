export const starters = [
  [
    "Java Collections",
    "What happens when two HashMap keys land in the same bucket?",
    "HashMap checks the stored hash and then compares keys. An equal key replaces its value. A different key occupies a separate node in that bucket.",
    "A collision means that the bucket index matches. The two keys can have different hash codes. With enough collisions and capacity, Java can convert a bucket to a balanced tree.",
    'Map<Integer, String> map = new HashMap<>();\nmap.put(1, "First");\nmap.put(17, "Second");\nSystem.out.println(map.size()); // 2',
  ],
  [
    "Spring Boot",
    "Why might @Transactional be ignored on an internal method call?",
    "With proxy-based transactions, a call from one method to another on the same instance bypasses the proxy. The inner annotation cannot start its own transaction.",
    "Move the transactional operation to another Spring bean and call that bean through its injected reference. Verify rollback behaviour in an integration test.",
  ],
  [
    "Apache Kafka",
    "How can a payment consumer handle duplicate events?",
    "Record a unique event ID in the same transaction as the business update. Skip events that already have a committed ID.",
    "Commit the offset after the database commit. A crash between the two can trigger a replay, but the unique key protects against a second update. For external payment calls use a provider-supported idempotency key.",
  ],
  [
    "SQL",
    "How do you find the second highest distinct salary?",
    "Use DENSE_RANK to assign the same rank to equal salaries and filter for rank two.",
    "The query returns no rows when fewer than two distinct salaries exist.",
    "WITH ranked AS (\n  SELECT salary, DENSE_RANK() OVER (ORDER BY salary DESC) AS position\n  FROM employees WHERE salary IS NOT NULL\n)\nSELECT DISTINCT salary FROM ranked WHERE position = 2;",
  ],
].map(([topic, question, answer, detailedExplanation, javaCodeExample], i) => ({
  id: "starter" + i,
  topic,
  difficulty: "INTERMEDIATE",
  questionCount: 1,
  aiResponse: {
    questions: [{ question, answer, detailedExplanation, javaCodeExample }],
  },
}));
