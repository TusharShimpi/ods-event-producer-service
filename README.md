# ODS Event Producer Service

A Java 17 Spring Boot microservice that provides REST APIs for publishing events from multiple channels (IVR, VoiceBot, VoiceAgent, ChatBot, Chat) to Apache Kafka with AWS MSK integration.

## Features

- **Multi-Channel Support**: REST APIs for IVR, VoiceBot, VoiceAgent, ChatBot, and Chat channels
- **Hybrid API Design**: Generic `/events` endpoint plus channel-specific endpoints
- **JSON Schema Validation**: Request validation against JSON Schema Registry definitions
- **Channel-based Authentication**: Token validation per channel
- **Kafka Integration**: Async publishing to AWS MSK with partition key support
- **Structured Logging**: Correlation ID tracking and structured error handling
- **Comprehensive Testing**: Unit tests with JUnit 5 and Mockito
- **Docker Support**: Complete containerization with local Kafka cluster

## Architecture

```
┌─────────────────┐    ┌──────────────────┐    ┌─────────────────┐
│   REST Client   │───▶│  Event Producer  │───▶│   Kafka/MSK     │
│                 │    │     Service      │    │                 │
└─────────────────┘    └──────────────────┘    └─────────────────┘
                              │
                              ▼
                       ┌──────────────────┐
                       │ JSON Schema      │
                       │ Validation       │
                       └──────────────────┘
```

## Event Types

Each channel supports the following event types:
- `CHANNEL_INITIATED`
- `CHANNEL_CONNECTED`
- `CHANNEL_IN_PROGRESS`
- `CHANNEL_ON_HOLD`
- `CHANNEL_RESUMED`
- `CHANNEL_TRANSFERRED`
- `CHANNEL_ENDED`
- `CHANNEL_FAILED`

## API Endpoints

### Generic Endpoint
```
POST /events
```

### Channel-Specific Endpoints
```
POST /events/ivr
POST /events/voicebot
POST /events/voiceagent
POST /events/chatbot
POST /events/chat
```

### Request Format
```json
{
  "conversationId": "550e8400-e29b-41d4-a716-446655440000",
  "interactionId": "550e8400-e29b-41d4-a716-446655440001",
  "channel": "IVR",
  "eventType": "CHANNEL_INITIATED",
  "eventContent": {
    "customChannelMetadata": "..."
  }
}
```

### Response Format
```json
{
  "success": true,
  "message": "Success",
  "data": {
    "message": "Event published successfully",
    "conversationId": "550e8400-e29b-41d4-a716-446655440000",
    "interactionId": "550e8400-e29b-41d4-a716-446655440001",
    "channel": "IVR",
    "eventType": "CHANNEL_INITIATED"
  },
  "timestamp": "2024-01-15T10:30:00Z",
  "correlationId": "abc123-def456"
}
```

## Authentication

Each channel requires a specific Bearer token:

| Channel | Header |
|---------|--------|
| IVR | `Authorization: Bearer ivr-token-123` |
| VoiceBot | `Authorization: Bearer voicebot-token-123` |
| VoiceAgent | `Authorization: Bearer voiceagent-token-123` |
| ChatBot | `Authorization: Bearer chatbot-token-123` |
| Chat | `Authorization: Bearer chat-token-123` |

## Quick Start

### Prerequisites
- Java 17
- Docker & Docker Compose
- Gradle 8.5+

### Local Development with Docker

1. **Clone and build the project:**
```bash
git clone <repository-url>
cd ods-event-producer-service
./gradlew build
```

2. **Start the complete stack:**
```bash
docker-compose up -d
```

This starts:
- Zookeeper (port 2181)
- Kafka (port 9092)
- Kafka UI (port 8090)
- ODS Event Producer Service (port 8080)

3. **Verify the service is running:**
```bash
curl http://localhost:8080/actuator/health
```

4. **Access Kafka UI:**
Open http://localhost:8090 to monitor Kafka topics and messages.

### Testing the API

1. **Publish an IVR event:**
```bash
curl -X POST http://localhost:8080/events/ivr \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer ivr-token-123" \
  -H "X-Correlation-ID: test-123" \
  -d '{
    "conversationId": "550e8400-e29b-41d4-a716-446655440000",
    "interactionId": "550e8400-e29b-41d4-a716-446655440001",
    "eventType": "CHANNEL_INITIATED",
    "eventContent": {
      "phoneNumber": "+1234567890",
      "callerId": "customer123"
    }
  }'
```

2. **Publish a ChatBot event:**
```bash
curl -X POST http://localhost:8080/events/chatbot \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer chatbot-token-123" \
  -H "X-Correlation-ID: test-456" \
  -d '{
    "conversationId": "550e8400-e29b-41d4-a716-446655440002",
    "interactionId": "550e8400-e29b-41d4-a716-446655440003",
    "eventType": "CHANNEL_CONNECTED",
    "eventContent": {
      "sessionId": "chat-session-789",
      "userAgent": "Mozilla/5.0..."
    }
  }'
```

### Running Tests

```bash
# Run all tests
./gradlew test

# Run tests with coverage
./gradlew test jacocoTestReport

# Run specific test class
./gradlew test --tests EventControllerTest
```

## Configuration

### Application Properties

Key configuration properties in `application.yml`:

```yaml
spring:
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
    producer:
      acks: all
      retries: 3

app:
  kafka:
    topic: ${KAFKA_TOPIC:ods-events}
  auth:
    tokens:
      ivr: ${IVR_TOKEN:ivr-token-123}
      voicebot: ${VOICEBOT_TOKEN:voicebot-token-123}
      # ... other tokens
```

### Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `KAFKA_BOOTSTRAP_SERVERS` | Kafka cluster endpoints | `localhost:9092` |
| `KAFKA_TOPIC` | Target Kafka topic | `ods-events` |
| `IVR_TOKEN` | IVR channel authentication token | `ivr-token-123` |
| `VOICEBOT_TOKEN` | VoiceBot channel authentication token | `voicebot-token-123` |
| `VOICEAGENT_TOKEN` | VoiceAgent channel authentication token | `voiceagent-token-123` |
| `CHATBOT_TOKEN` | ChatBot channel authentication token | `chatbot-token-123` |
| `CHAT_TOKEN` | Chat channel authentication token | `chat-token-123` |

## AWS MSK Integration

For production deployment with AWS MSK:

1. **Update Kafka configuration:**
```yaml
spring:
  kafka:
    bootstrap-servers: ${MSK_BOOTSTRAP_SERVERS}
    security:
      protocol: SASL_SSL
    sasl:
      mechanism: AWS_MSK_IAM
      jaas:
        config: software.amazon.msk.auth.iam.IAMLoginModule required;
```

2. **Set environment variables:**
```bash
export MSK_BOOTSTRAP_SERVERS="your-msk-cluster-endpoint:9098"
export AWS_REGION="us-east-1"
```

3. **Ensure proper IAM permissions for MSK access.**

## Monitoring & Observability

### Health Checks
- **Endpoint**: `GET /actuator/health`
- **Response**: Service and Kafka connectivity status

### Metrics
- **Endpoint**: `GET /actuator/metrics`
- **Available metrics**: JVM, HTTP requests, Kafka producer metrics

### Logging
- **Format**: Structured JSON with correlation ID tracking
- **Levels**: Configurable via `logging.level.*` properties
- **Correlation ID**: Automatically generated or extracted from `X-Correlation-ID` header

## Error Handling

The service provides comprehensive error handling with proper HTTP status codes:

| Status Code | Description | Example |
|-------------|-------------|---------|
| 200 | Success | Event published successfully |
| 400 | Bad Request | Invalid JSON schema, missing required fields |
| 401 | Unauthorized | Invalid or missing authentication token |
| 500 | Internal Server Error | Kafka connection failure, unexpected errors |

### Error Response Format
```json
{
  "error": "Validation Error",
  "message": "Request validation failed",
  "code": "VALIDATION_001",
  "timestamp": "2024-01-15T10:30:00Z",
  "correlationId": "abc123-def456",
  "details": [
    "conversationId: must not be null",
    "eventType: must not be blank"
  ]
}
```

## Development

### Project Structure
```
src/
├── main/java/com/example/odsproducer/
│   ├── controller/          # REST controllers
│   ├── service/            # Business logic
│   ├── kafka/              # Kafka integration
│   ├── validation/         # JSON schema validation
│   ├── security/           # Authentication filters
│   ├── exception/          # Global exception handling
│   ├── model/              # Data models
│   └── config/             # Configuration classes
├── main/resources/
│   ├── schemas/            # JSON schema definitions
│   └── application.yml     # Application configuration
└── test/                   # Unit and integration tests
```

### Code Quality

The project follows SOLID principles and includes:
- **Separation of Concerns**: Clear layer separation
- **Dependency Injection**: Spring-managed beans
- **Exception Handling**: Centralized with `@ControllerAdvice`
- **Validation**: JSON schema and Bean validation
- **Testing**: Comprehensive unit tests with high coverage

### Building for Production

```bash
# Build JAR
./gradlew bootJar

# Build Docker image
docker build -t ods-event-producer:latest .

# Run with production profile
java -jar -Dspring.profiles.active=prod build/libs/ods-event-producer-service-0.0.1-SNAPSHOT.jar
```

## Troubleshooting

### Common Issues

1. **Kafka Connection Failed**
   - Verify Kafka is running: `docker-compose ps`
   - Check bootstrap servers configuration
   - Ensure network connectivity

2. **Authentication Errors**
   - Verify Bearer token format: `Authorization: Bearer <token>`
   - Check token configuration in environment variables
   - Ensure correct token for specific channel

3. **Schema Validation Errors**
   - Verify JSON request format matches schema
   - Check required fields are present
   - Validate UUID format for IDs

4. **Docker Issues**
   - Clean up containers: `docker-compose down -v`
   - Rebuild images: `docker-compose build --no-cache`
   - Check logs: `docker-compose logs ods-event-producer`

### Logs Analysis

```bash
# View service logs
docker-compose logs -f ods-event-producer

# View Kafka logs
docker-compose logs -f kafka

# Search for specific correlation ID
docker-compose logs ods-event-producer | grep "correlation-id-123"
```

## Contributing

1. Fork the repository
2. Create a feature branch: `git checkout -b feature/new-feature`
3. Make changes and add tests
4. Run tests: `./gradlew test`
5. Submit a pull request

## License

This project is licensed under the MIT License - see the LICENSE file for details.
