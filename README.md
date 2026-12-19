
# ChronoTrace

ChronoTrace is an application performance monitoring (APM)
platform designed to capture, analyze and visualize HTTP
requests and method-level execution performance.

## Features

- HTTP request monitoring
- Unique trace and span ID generation
- Spring AOP-based method instrumentation
- Parent-child execution tree reconstruction
- Asynchronous trace processing
- Thread-safe bounded event queue
- Transactional batch persistence
- Slow request and error detection
- P50, P95 and P99 latency analytics
- Endpoint-wise performance analysis
- Method-level bottleneck detection
- Time-series performance analytics

## Technology Stack

### Backend
- Java 21
- Spring Boot
- Spring AOP
- Spring Data JPA
- Hibernate
- Maven
- Java Concurrency

### Database
- PostgreSQL

### Frontend (Planned)
- React
- TypeScript
- Tailwind CSS
- Recharts

## Architecture

```mermaid
flowchart TD
    A[HTTP Request] --> B[Request Trace Filter]
    B --> C[Spring AOP Instrumentation]
    C --> D[Business Logic]
    C --> E[Asynchronous Trace Queue]
    B --> E
    E --> F[Background Worker]
    F --> G[PostgreSQL]
    G --> H[Analytics Engine]
    H --> I[REST APIs]
    I --> J[React Dashboard - Planned]
```

## REST APIs

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /api/demo/fast | Fast request simulation |
| GET | /api/demo/slow | Slow request simulation |
| GET | /api/demo/orders | Nested method execution |
| GET | /api/demo/error | Error simulation |
| GET | /api/traces | Retrieve request traces |
| GET | /api/traces/{traceId}/methods | Retrieve method traces |
| GET | /api/traces/{traceId}/tree | Execution hierarchy |
| GET | /api/traces/queue/stats | Queue statistics |
| GET | /api/analytics/summary | Performance summary |
| GET | /api/analytics/endpoints | Endpoint analytics |
| GET | /api/analytics/bottlenecks | Method bottlenecks |
| GET | /api/analytics/trend | Performance trends |

## Local Setup

### Prerequisites

- Java 21
- Maven
- PostgreSQL
- Git

### Database Configuration

Create a PostgreSQL database:

```sql
CREATE DATABASE chronotrace;
```

Configure the DB_PASSWORD environment variable.

Windows PowerShell:

```powershell
$env:DB_PASSWORD = "your_password"
```

Start the application:

```bash
mvn spring-boot:run
```

The application runs on:

http://localhost:8080

## Development Roadmap

- [x] Spring Boot and PostgreSQL setup
- [x] HTTP request monitoring
- [x] Method-level AOP instrumentation
- [x] Parent-child span tracking
- [x] Asynchronous trace storage
- [x] Performance analytics implementation
- [ ] React monitoring dashboard
- [ ] Controlled request replay
- [ ] AI-powered root cause analysis
- [ ] Docker and CI/CD deployment

## Current Limitations

- Instrumentation is limited to selected application methods.
- Pending trace events are stored in memory.
- Failed persistence batches are not automatically retried.
- Analytics may be eventually consistent.
- Production authentication and authorization are not implemented.

## Author

Somesh Sharma
