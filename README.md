# Apache Camel EAI Sample Project

This project demonstrates Enterprise Application Integration (EAI) patterns using Apache Camel.

## Overview

The sample implements an order processing system that integrates multiple systems and demonstrates common EAI patterns.

## EAI Patterns Implemented

### 1. **Content-Based Router**
Routes messages to different destinations based on message content:
- Priority orders → `jms:queue:priority.orders`
- High-value orders (>$1000) → `jms:queue:highvalue.orders`
- Standard orders → `jms:queue:standard.orders`

### 2. **Message Translator**
Transforms messages between different formats:
- CSV to JSON conversion
- Custom transformation with processors

### 3. **Splitter**
Breaks down batch files into individual messages for processing:
- Processes large batch files one order at a time
- Supports parallel processing and streaming

### 4. **Content Enricher**
Adds additional data to messages:
- Enriches orders with customer data from external service
- Maintains message flow while adding context

### 5. **Dead Letter Channel**
Error handling pattern for failed messages:
- Automatic retry with exponential backoff
- Failed messages sent to error queue
- Maximum 3 retry attempts

### 6. **Aggregator**
Combines related messages:
- Aggregates order status updates
- Groups by order ID
- Completion based on size or timeout

### 7. **Recipient List (Multicast)**
Sends messages to multiple endpoints:
- Email notification
- Inventory update
- Warehouse notification

### 8. **Message Endpoint**
Multiple integration points:
- File-based intake
- REST API intake
- JMS queues
- HTTP endpoints
- Database endpoints

## Architecture

```
Input Sources:
├── File System (CSV files)
├── REST API (JSON)
└── Batch Files

     ↓

Main Processing:
├── Customer Enrichment
├── Content-Based Routing
└── Error Handling

     ↓

Output Destinations:
├── JMS Queues (Priority, High-Value, Standard)
├── Email Service
├── HTTP Inventory Service
├── Warehouse Queue
└── MongoDB Database
```

## Routes Explained

### Route 1: File-based Order Intake
- Monitors `input/orders` directory
- Converts CSV to JSON
- Sends to main processing

### Route 2: REST API Order Intake
- Exposes POST endpoint `/orders`
- Accepts JSON payloads
- Sends to main processing

### Route 3: Main Order Processing
- Enriches with customer data
- Routes based on order type and value
- Multicasts to notification channels

### Route 4: Batch Processing
- Handles large batch files
- Splits into individual orders
- Parallel processing for performance

### Route 5-8: Supporting Services
- Customer enrichment
- Email notifications
- Inventory updates
- Warehouse notifications

### Route 9: Status Aggregation
- Collects order status updates
- Aggregates by order ID
- Triggers finalization

### Route 10: Order Finalization
- Saves completed orders to MongoDB
- Final step in order lifecycle

### Route 11: Scheduled Cleanup
- Timer-based cleanup task
- Removes old completed orders
- Runs hourly

## Prerequisites

- Java 11 or higher
- Maven 3.6+
- ActiveMQ (for JMS queues)
- MongoDB (for data persistence)

## Setup Instructions

1. **Start ActiveMQ**
   ```bash
   # Download and start ActiveMQ
   cd apache-activemq-5.17.0
   bin/activemq start
   ```

2. **Start MongoDB**
   ```bash
   mongod --dbpath /path/to/data
   ```

3. **Build the Project**
   ```bash
   mvn clean install
   ```

4. **Run the Application**
   ```bash
   mvn spring-boot:run
   ```

## Testing the Routes

### Test File-based Intake
Create a CSV file in `input/orders/`:
```csv
orderId,orderType,totalAmount,customerId
001,PRIORITY,500,C001
002,STANDARD,1500,C002
```

### Test REST API Intake
```bash
curl -X POST http://localhost:8080/orders \
  -H "Content-Type: application/json" \
  -d '{
    "orderId": "003",
    "orderType": "PRIORITY",
    "totalAmount": 750,
    "customerId": "C003"
  }'
```

### Test Batch Processing
Create a JSON file in `input/batch/`:
```json
{
  "orders": [
    {
      "orderId": "004",
      "orderType": "STANDARD",
      "totalAmount": 250,
      "customerId": "C004"
    },
    {
      "orderId": "005",
      "orderType": "PRIORITY",
      "totalAmount": 2000,
      "customerId": "C005"
    }
  ]
}
```

## Monitoring

- Access ActiveMQ Console: http://localhost:8161/admin
- View logs for route execution
- Monitor JMS queues for message flow

## Key Benefits of This EAI Pattern Implementation

1. **Decoupling**: Systems communicate through intermediary (Camel routes)
2. **Flexibility**: Easy to add new integration points
3. **Reliability**: Error handling and retry mechanisms
4. **Scalability**: Parallel processing and async messaging
5. **Maintainability**: Clear separation of concerns
6. **Monitoring**: Built-in logging and tracking

## Extending the Sample

You can extend this sample by:
- Adding more integration endpoints (FTP, SFTP, Kafka, etc.)
- Implementing wire tap pattern for auditing
- Adding message transformation with XSLT or custom processors
- Implementing claim check pattern for large payloads
- Adding circuit breaker for external service calls
- Implementing saga pattern for distributed transactions

## References

- [Apache Camel Documentation](https://camel.apache.org/manual/)
- [Enterprise Integration Patterns](https://www.enterpriseintegrationpatterns.com/)
- [Spring Boot with Camel](https://camel.apache.org/camel-spring-boot/latest/)
