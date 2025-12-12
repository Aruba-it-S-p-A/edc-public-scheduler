# EDC Scheduler

## Description

EDC Scheduler is a Spring Boot application that monitors and synchronizes the status of **Participants** and **Credentials** in an EDC (Eclipse Dataspace Connector) ecosystem. The application performs periodic polling to verify entity status and automatically updates the local database when changes are detected.

### Key Features

- **Participant Monitoring**: Periodically verifies the status of participants undergoing provisioning/deprovisioning
- **Credential Monitoring**: Checks the status of requested credentials and updates their state (ISSUED, REVOKED, EXPIRED)
- **Automatic Synchronization**: Synchronizes local state with the remote EDC system state
- **Error Handling**: Handles transient errors with retry mechanisms and marks entities with irreversible errors

## Technologies

- **Java 21**: Programming language
- **Spring Boot 3.4.4**: Main framework
- **Spring Data JPA**: Data persistence
- **Spring WebFlux**: Reactive programming
- **MySQL 8**: Production database
- **H2**: In-memory database for testing
- **Lombok**: Boilerplate code reduction
- **Spring Security**: Application security
- **Spring Actuator**: Monitoring and metrics
- **Maven**: Dependency management and build

## Requirements

- Java 21 or higher
- Maven 3.6+ or higher
- MySQL 8.0+ (for production)
- Access to EDC Identity Hub API

## Configuration

### Configuration Files

The main configuration file is `src/main/resources/application.yml`. The main sections are:

#### Database

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/edc_db?useSSL=false&serverTimezone=UTC
    username: root
    password: password
    driver-class-name: com.mysql.cj.jdbc.Driver
```

#### EDC API Configuration

```yaml
edc:
  api:
    base-url: https://edc-organizationA.io
    key: <your-api-key>
    client:
      base-timeout: 5000   # connection timeout (ms)
      read-timeout: 10000  # response read timeout (ms)
      retry:
        max-attempts: 3    # retry attempts in case of error
        backoff-ms: 2000   # interval between attempts (ms)
```

#### Scheduler Configuration

```yaml
edc:
  scheduler:
    polling:
      delay: 5000   # polling interval (ms)
```

### Environment Variables

Configuration can be overridden using environment variables or Spring profiles.

## Installation

### Project Build

```bash
mvn clean install
```

### Local Execution

```bash
mvn spring-boot:run
```

Or by running the JAR:

```bash
java -jar target/edc-scheduler-1.0.0.jar
```

### Docker

The project includes a `Dockerfile` for containerization:

```bash
# Build the image
docker build -t edc-scheduler:1.0.0 .

# Run the container
docker run -p 8080:8080 edc-scheduler:1.0.0
```

## Project Structure

```
edc-scheduler/
├── src/
│   ├── main/
│   │   ├── java/edc/
│   │   │   ├── config/              # Spring configurations
│   │   │   │   ├── JacksonConfig.java
│   │   │   │   ├── SecurityConfig.java
│   │   │   │   ├── VirtualThreadSchedulerConfig.java
│   │   │   │   ├── WebClientConfig.java
│   │   │   │   └── SchedulerCheck.java
│   │   │   ├── dto/                 # Data Transfer Objects
│   │   │   │   ├── CredentialResponse.java
│   │   │   │   ├── ParticipantResponse.java
│   │   │   │   └── ErrorResponse.java
│   │   │   ├── entity/              # JPA entities
│   │   │   │   ├── BaseEntity.java
│   │   │   │   ├── Participant.java
│   │   │   │   ├── Credential.java
│   │   │   │   └── JsonConverter.java
│   │   │   ├── exception/           # Custom exceptions
│   │   │   │   ├── ParticipantServiceException.java
│   │   │   │   └── CredentialNotFoundException.java
│   │   │   ├── repository/          # JPA repositories
│   │   │   │   ├── ParticipantRepository.java
│   │   │   │   └── CredentialRepository.java
│   │   │   ├── service/             # Business logic
│   │   │   │   ├── AbstractStatusScheduler.java
│   │   │   │   ├── ParticipantStatusScheduler.java
│   │   │   │   ├── CredentialStatusScheduler.java
│   │   │   │   ├── ParticipantService.java
│   │   │   │   ├── CredentialService.java
│   │   │   │   └── EdcClient.java
│   │   │   ├── util/                # Utilities
│   │   │   │   └── DateTimeUtils.java
│   │   │   └── EdcSchedulerApplication.java
│   │   └── resources/
│   │       ├── application.yml       # Main configuration
│   │       └── application-test.yml  # Test configuration
│   └── test/                         # Tests
├── pom.xml
├── Dockerfile
└── README.md
```

## Detailed Features

### Participant Scheduler

The `ParticipantStatusScheduler` monitors participants with status:
- `PROVISION_IN_PROGRESS`: Provisioning in progress
- `DEPROVISION_IN_PROGRESS`: Deprovisioning in progress

The scheduler:
1. Retrieves participants in these states from the database
2. Queries the EDC API to obtain the updated status
3. Updates the local status if different from the remote one
4. Handles errors by marking entities as `ERROR` or `PROVISION_FAILED`

### Credential Scheduler

The `CredentialStatusScheduler` monitors credentials with status:
- `REQUESTED`: Requested credentials

The scheduler:
1. Retrieves requested credentials from the database
2. Queries the EDC API to obtain the updated status
3. Updates the local status (ISSUED, REVOKED, EXPIRED)
4. Sets the issuance date when a credential is issued

### EDC Client

The `EdcClient` handles communications with the EDC API:
- **getAllParticipants**: Retrieves all participants of a dataspace
- **getParticipantByDid**: Retrieves a specific participant by DID
- **getCredentialByID**: Retrieves a specific credential

The client includes:
- Configurable timeout handling
- Retry mechanism for transient errors
- HTTP error handling (4xx, 5xx)
- Operation logging

## Database

### Entity Schema

#### Participant

- `id`: Primary ID
- `external_id`: Unique external ID
- `name`: Participant name (unique)
- `description`: Optional description
- `did`: Decentralized Identifier
- `host`: Participant host
- `metadata`: Metadata in JSON format
- `current_operation`: Current operation status
- `created_at`: Creation date
- `updated_at`: Last update date

#### Credential

- `id`: Primary ID
- `external_id`: Unique external ID
- `request_id`: Request ID
- `issuer_did`: Issuer DID
- `holder_pid`: Holder PID
- `participant_id`: Participant reference
- `credential_type`: Credential type (MembershipCredential, DataProcessorCredential)
- `format`: Format (VC1_0_JWT)
- `status`: Credential status
- `issued_at`: Issuance date
- `expires_at`: Expiration date
- `credential_hash`: Credential hash
- `created_at`: Creation date
- `updated_at`: Last update date

## Actuator Endpoints

The application exposes Spring Actuator endpoints for monitoring:

- `/actuator/health`: Application health status
- `/actuator/info`: Application information
- `/actuator/metrics`: Application metrics

## Security

The application uses Spring Security with:
- Form-based authentication for interface access
- H2 console accessible only in test environment
- CSRF configuration disabled only for H2 console

## Logging

Logging is configured to show:
- INFO level logs for the `edc` package
- Hibernate SQL logs
- SQL parameter binding logs

## Development

### Test Profile

To run the application in test mode with H2:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=test
```

### Virtual Threads

The application uses Java 21 Virtual Threads to improve scheduler performance. Configuration is in `VirtualThreadSchedulerConfig`.

### Reactive Programming

Status update operations use Reactor (Mono/Flux) to handle asynchronous and non-blocking operations.
