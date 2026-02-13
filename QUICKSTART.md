# Quick Start Guide

## Version Information
- **Apache Camel**: 3.21.0
- **Spring Boot**: 2.7.14
- **Java**: 11 or higher
- **ActiveMQ**: 5.18.2
- **MongoDB Driver**: 4.10.2

## Prerequisites
1. Java 11 or higher
2. Maven 3.6+
3. ActiveMQ (optional - for JMS testing)
4. MongoDB (optional - for database testing)

## Verify Java and Maven Installation

```bash
# Check Java version
java -version
javac -version

# Check Maven version
mvn -version

# If Java is not installed
sudo apt update
sudo apt install openjdk-11-jdk maven -y
```

## Quick Setup (Without External Dependencies)

If you want to quickly test the project without setting up ActiveMQ and MongoDB:

1. **Build the project**
   ```bash
   cd camel-eai-sample
   mvn clean install
   ```

2. **Run with simplified configuration**
   
   Comment out the JMS and MongoDB routes in `OrderIntegrationRoute.java` or run with in-memory components.

## Full Setup (With All Dependencies)

### 1. Install and Start ActiveMQ

**Option A: Using Docker (Recommended)**
```bash
docker run -d --name activemq \
  -p 61616:61616 \
  -p 8161:8161 \
  rmohr/activemq
```

**Option B: Manual Installation**
```bash
# Download from https://activemq.apache.org/
cd ~/Downloads
wget https://archive.apache.org/dist/activemq/5.18.2/apache-activemq-5.18.2-bin.tar.gz
tar -xzf apache-activemq-5.18.2-bin.tar.gz
cd apache-activemq-5.18.2
bin/activemq start
```

Access ActiveMQ Console: http://localhost:8161/admin (admin/admin)

### 2. Install and Start MongoDB

**Option A: Using Docker (Recommended)**
```bash
docker run -d --name mongodb \
  -p 27017:27017 \
  mongo:latest
```

**Option B: Manual Installation**
```bash
# For Ubuntu/Debian
sudo apt-get install -y mongodb-org
sudo systemctl start mongod
sudo systemctl enable mongod
```

### 3. Build and Run the Application

```bash
# Navigate to project directory
cd camel-eai-sample

# Clean and build
mvn clean package

# Run using Maven
mvn spring-boot:run

# OR run the JAR directly
java -jar target/camel-eai-sample-1.0-SNAPSHOT.jar
```

## Testing the Application

### Test 1: File-based Order Processing
The application automatically picks up files from `input/orders/` directory.

Sample files are already provided:
- `input/orders/sample-orders.csv`

Watch the logs to see the orders being processed.

### Test 2: REST API Order Processing

```bash
curl -X POST http://localhost:8080/orders \
  -H "Content-Type: application/json" \
  -d '{
    "orderId": "ORD999",
    "orderType": "PRIORITY",
    "totalAmount": 750.50,
    "customerId": "CUST999"
  }'
```

### Test 3: Batch Processing
Copy the sample batch file to trigger processing:

```bash
cp input/batch/sample-batch.json input/batch/process-batch.json
```

## Monitoring

1. **Application Logs**: Check console output for route execution
2. **ActiveMQ Console**: http://localhost:8161/admin
   - View queues: `priority.orders`, `highvalue.orders`, `standard.orders`
   - Monitor message flow
3. **MongoDB**: Use MongoDB Compass or mongo shell to view data

```bash
# Connect to MongoDB
mongo
use orderDatabase
db.completedOrders.find().pretty()
```

## Troubleshooting

### Maven Build Issues

**Issue**: Dependencies not downloading
```bash
# Clear Maven cache and rebuild
rm -rf ~/.m2/repository
mvn clean install -U
```

**Issue**: Version conflicts
- All versions are now explicitly specified in pom.xml
- Check the `<properties>` section for version numbers

### Application Issues

**Issue**: Application fails to start
- Check if ports 8080, 61616, 27017 are available
- Verify Java version: `java -version` (should be 11+)

**Issue**: JMS connection errors
- Verify ActiveMQ is running: `telnet localhost 61616`
- Check ActiveMQ logs: `tail -f apache-activemq-5.18.2/data/activemq.log`

**Issue**: MongoDB connection errors
- Verify MongoDB is running: `sudo systemctl status mongod`
- Check MongoDB logs: `sudo tail -f /var/log/mongodb/mongod.log`

### Dependency Issues

If you encounter dependency resolution issues:

```bash
# Force update all dependencies
mvn clean install -U

# Display dependency tree to identify conflicts
mvn dependency:tree

# Verify all versions are correctly specified
mvn help:effective-pom
```

## Project Structure

```
camel-eai-sample/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/example/eai/
│   │   │       ├── CamelEaiApplication.java
│   │   │       └── OrderIntegrationRoute.java
│   │   └── resources/
│   │       └── application.properties
├── input/
│   ├── orders/          # Place CSV files here
│   └── batch/           # Place JSON batch files here
├── pom.xml              # FIXED - All versions specified
├── README.md
└── QUICKSTART.md        # This file
```

## Key Dependencies and Versions

All dependency versions are now explicitly specified in `pom.xml`:

- **Camel Components**: 3.21.0
  - camel-file, camel-csv, camel-jackson, camel-jms, etc.
- **Spring Boot**: 2.7.14
- **ActiveMQ**: 5.18.2
- **Jackson (JSON)**: 2.15.2
- **MongoDB Driver**: 4.10.2
- **SLF4J**: 1.7.36
- **Logback**: 1.2.12
- **H2 Database**: 2.1.214 (for testing)

## Running Specific Routes

To test individual routes, you can modify the `OrderIntegrationRoute.java`:

```java
// Comment out routes you don't want to run
// For example, to disable MongoDB:
/*
from("direct:finalizeOrder")
    .routeId("order-finalization")
    .log("Finalizing order: ${header.orderId}")
    .marshal().json()
    .to("mongodb:orderDatabase?collection=completedOrders&operation=insert");
*/
```

## Next Steps

1. Review `OrderIntegrationRoute.java` to understand the routes
2. Check `README.md` for detailed EAI patterns explanation
3. Modify routes to fit your use case
4. Add your own integration endpoints

## Stopping the Application

Press `Ctrl+C` in the terminal running the application.

To stop external services:
```bash
# Stop ActiveMQ
bin/activemq stop

# Stop MongoDB
sudo systemctl stop mongod

# Or if using Docker
docker stop activemq mongodb
docker rm activemq mongodb
```

## Additional Maven Commands

```bash
# Clean build without tests
mvn clean package -DskipTests

# Run with specific profile
mvn spring-boot:run -Pdev

# Generate project reports
mvn site

# Check for dependency updates
mvn versions:display-dependency-updates

# Check for plugin updates
mvn versions:display-plugin-updates
```
