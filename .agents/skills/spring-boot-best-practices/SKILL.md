# Spring Boot Best Practices (v3.4+)

## Core Philosophy
- **Java 21+ is standard**: Use Virtual Threads (`spring.threads.virtual.enabled=true`) for I/O-intensive workloads.
- **Convention over configuration**: Stick to Spring Boot starters unless there's a strong reason not to.
- **Modularity**: Prioritize Spring Modulith for large applications instead of microservices by default.
- **Security by Design**: Use Spring Security with JWT or OAuth2/Resource Server patterns.

## Development Standards
- **Record classes**: Use Java `record` for DTOs and immutable data structures.
- **Dependency Injection**: Use Constructor Injection over Field Injection (@Autowired).
- **Validation**: Use Hibernate Validator annotations (`@Valid`, `@NotBlank`).
- **Error Handling**: Implement `@RestControllerAdvice` for global error mapping.

## Spring Boot Utilities
- **Actuator**: Always include Actuator for health checks and metrics.
- **DevTools**: Use for rapid development.
- **Docker Compose support**: Use Spring Boot 3.1+ built-in Docker Compose support for local dev.

## Performance & Scaling
- **Virtual Threads**: Enable for high-concurrency I/O (JDBC, HTTP calls).
- **GraalVM Native Image**: Consider for serverless/cold-start sensitive environments.
- **Profiles**: Segregate configuration (dev, test, prod).
