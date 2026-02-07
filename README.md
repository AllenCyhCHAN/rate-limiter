# Java Rate Limiter

A production-ready Java rate limiter implementation with Spring Boot, supporting multiple rate limiting algorithms for API throttling.

## Features

- **Multiple Algorithms**: Token Bucket, Sliding Window, Fixed Window, and Leaky Bucket
- **Thread-Safe**: All implementations use concurrent data structures
- **Configurable**: Easy configuration via Spring Boot properties
- **REST API**: Ready-to-use endpoints with rate limiting
- **Per-Key Limiting**: Support for per-user, per-IP, or per-endpoint rate limiting
- **Spring Boot Integration**: Full Spring Boot auto-configuration support

## Algorithms

### Token Bucket
- Allows bursts up to bucket capacity
- Tokens refill at a constant rate
- Best for: APIs that need to handle traffic spikes

### Sliding Window
- Uses a rolling time window for accurate limiting
- More accurate than fixed window
- Best for: APIs requiring smooth rate limiting

### Fixed Window
- Simple counter-based approach
- Resets at fixed intervals
- Best for: High-throughput scenarios where some boundary bursts are acceptable

### Leaky Bucket
- Processes requests at a constant rate
- Queues excess requests
- Best for: APIs requiring constant processing rate

## Quick Start

### Prerequisites

- Java 17 or higher
- Maven 3.6+

### Building

```bash
mvn clean install
```

### Running

```bash
mvn spring-boot:run
```

The application will start on `http://localhost:8080`

## Configuration

Configure rate limiters in `application.yml`:

```yaml
rate-limiter:
  default-algorithm: token-bucket
  limits:
    public:
      algorithm: token-bucket
      capacity: 10
      refill-rate: 10
      refill-period: 60s
    premium:
      algorithm: sliding-window
      max-requests: 100
      window-size: 60s
    admin:
      algorithm: fixed-window
      max-requests: 1000
      window-size: 60s
```

### Algorithm-Specific Configuration

**Token Bucket:**
- `capacity`: Maximum tokens in bucket
- `refill-rate`: Tokens added per period
- `refill-period`: Duration between refills

**Sliding Window:**
- `max-requests`: Maximum requests in window
- `window-size`: Size of sliding window

**Fixed Window:**
- `max-requests`: Maximum requests per window
- `window-size`: Window duration

**Leaky Bucket:**
- `capacity`: Maximum queue size
- `processing-rate`: Requests processed per period
- `processing-period`: Duration between processing cycles

## API Endpoints

### Public Endpoint
```bash
GET /api/public
```
Rate limit: 10 requests per 60 seconds (token bucket)

### Premium Endpoint
```bash
GET /api/premium
```
Rate limit: 100 requests per 60 seconds (sliding window)

### Admin Endpoint
```bash
GET /api/admin
```
Rate limit: 1000 requests per 60 seconds (fixed window)

### Status Endpoint
```bash
GET /api/status?endpoint=public
```
Check rate limit status without consuming a permit

### Health Check
```bash
GET /api/health
```

## Usage Examples

### Basic Request
```bash
curl http://localhost:8080/api/public
```

### With User ID Header
```bash
curl -H "X-User-Id: user123" http://localhost:8080/api/public
```

### Check Rate Limit Status
```bash
curl http://localhost:8080/api/status?endpoint=public
```

### Rate Limit Exceeded Response

When rate limit is exceeded, you'll receive:
- HTTP Status: `429 Too Many Requests`
- Header: `Retry-After: <seconds>`
- Body: JSON with error message

```json
{
  "message": "Rate limit exceeded for key: 127.0.0.1",
  "timestamp": 1234567890
}
```

## Programmatic Usage

### Using RateLimiterService

```java
@Autowired
private RateLimiterService rateLimiterService;

// Try to acquire permit
boolean allowed = rateLimiterService.tryAcquire("public", "user123");

// Acquire or throw exception
rateLimiterService.acquireOrThrow("public", "user123");

// Get rate limit info
RateLimitResult info = rateLimiterService.getRateLimitInfo("public", "user123");
```

### Direct Algorithm Usage

```java
RateLimiter rateLimiter = new TokenBucketRateLimiter(10, 10, Duration.ofSeconds(60));

if (rateLimiter.tryAcquire("user123")) {
    // Process request
} else {
    // Rate limit exceeded
}
```

## Rate Limiting Keys

The rate limiter uses keys to identify different rate limit contexts. Keys can be:
- User IDs (from `X-User-Id` header)
- IP addresses (fallback)
- API keys
- Any custom identifier

## Testing

Run all tests:
```bash
mvn test
```

Run specific test class:
```bash
mvn test -Dtest=TokenBucketRateLimiterTest
```

## Architecture

```
rate-limiter/
├── algorithm/          # Rate limiting algorithm implementations
├── config/            # Spring Boot configuration
├── controller/        # REST API endpoints
├── dto/               # Data transfer objects
├── exception/         # Exception handling
└── service/           # Business logic service layer
```

## Thread Safety

All rate limiter implementations are thread-safe and use:
- `ConcurrentHashMap` for per-key storage
- `AtomicLong` for counters
- `ReentrantLock` for critical sections
- Thread-safe collections

## Performance Considerations

- **Token Bucket**: O(1) operations, best for high throughput
- **Sliding Window**: O(n) cleanup where n is requests in window
- **Fixed Window**: O(1) operations, very efficient
- **Leaky Bucket**: O(1) enqueue, background processing

## Production Recommendations

1. **Distributed Systems**: For multi-instance deployments, consider using Redis-based rate limiting
2. **Monitoring**: Integrate with Spring Actuator metrics
3. **Key Strategy**: Use consistent key extraction (user ID > API key > IP)
4. **Error Handling**: Implement retry logic with exponential backoff
5. **Configuration**: Externalize rate limit configurations for easy updates

## License

This project is open source and available for use.

## Contributing

Contributions are welcome! Please feel free to submit a Pull Request.
