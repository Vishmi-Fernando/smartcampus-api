# Smart Campus - Sensor & Room Management API

A JAX-RS (Jersey) RESTful API deployed on Apache Tomcat for the University of Westminster  
**5COSC022W Client-Server Architectures Coursework 2025/26**



## API Design Overview

This API follows REST architectural principles with a clean, logical resource hierarchy that mirrors the physical structure of the Smart Campus. Three core entities are exposed:

- **Rooms** - physical spaces on campus (libraries, labs, etc.)
- **Sensors** - hardware devices deployed inside rooms (temperature, CO2, occupancy)
- **Sensor Readings** - historical measurement logs recorded by each sensor

### Resource Hierarchy

```
/api/v1                                  <- Discovery / HATEOAS root
/api/v1/rooms                            <- Room collection (GET, POST)
/api/v1/rooms/{roomId}                   <- Individual room (GET, DELETE)
/api/v1/sensors                          <- Sensor collection (GET, POST) supports ?type= filter
/api/v1/sensors/{sensorId}               <- Individual sensor (GET, DELETE)
/api/v1/sensors/{sensorId}/readings      <- Sub-resource: historical readings (GET, POST)
```

### Technology Stack
- **Language:** Java 11
- **Framework:** JAX-RS 2.1 (Jersey 2.39.1)
- **JSON:** Jackson via jersey-media-json-jackson
- **Server:** Apache Tomcat 9
- **Build Tool:** Maven
- **Data Storage:** ConcurrentHashMap and ArrayList (no database)

### Key Design Decisions
- All data is stored in static `ConcurrentHashMap` fields for thread-safe in-memory storage
- Exception Mappers handle all error scenarios — no raw stack traces are ever exposed
- A global catch-all `ExceptionMapper<Throwable>` acts as a safety net for unexpected errors
- A JAX-RS filter logs every request and response for observability
- HATEOAS links are provided in the discovery endpoint



## How to Build and Run

### Prerequisites
Make sure you have the following installed:
- Java JDK 11 or higher -> verify with `java -version`
- Maven 3.6 or higher -> verify with `mvn -version`
- Apache Tomcat 9 -> download from https://tomcat.apache.org/download-90.cgi
- Git -> download from https://git-scm.com

### Step 1 - Clone the Repository
Open a terminal and run:
```bash
git clone https://github.com/Vishmi-Fernando/smartcampus-api.git
cd smartcampus-api
```

### Step 2 - Build the Project
```bash
mvn clean package
```
This compiles all source files and produces `target/smartcampus.war`

### Step 3 - Deploy to Tomcat

**On Windows:**
```bash
copy target\smartcampus.war C:\path\to\tomcat\webapps\
```

**On Mac/Linux:**
```bash
cp target/smartcampus.war /path/to/tomcat/webapps/
```

### Step 4 - Start Tomcat

**On Windows:**
```bash
C:\path\to\tomcat\bin\startup.bat
```

**On Mac/Linux:**
```bash
/path/to/tomcat/bin/startup.sh
```

### Step 5 - Verify the API is Running
Open your browser and go to:
```
http://localhost:8080/smartcampus/
```
You should see the Smart Campus API landing page.

Test the API discovery endpoint:
```
http://localhost:8080/smartcampus/api/v1/
```
You should receive a JSON response with API metadata and resource links.



## Sample curl Commands

### 1. Get API Discovery (HATEOAS root)
```bash
curl -X GET http://localhost:8080/smartcampus/api/v1/
```
Expected: 200 OK with API metadata and resource links

### 2. Get All Rooms
```bash
curl -X GET http://localhost:8080/smartcampus/api/v1/rooms
```
Expected: 200 OK with list of all rooms

### 3. Create a New Room
```bash
curl -X POST http://localhost:8080/smartcampus/api/v1/rooms \
  -H "Content-Type: application/json" \
  -d "{\"id\":\"LAB-202\",\"name\":\"Physics Lab\",\"capacity\":25}"
```
Expected: 201 Created with the new room object

### 4. Create a New Sensor linked to an existing room
```bash
curl -X POST http://localhost:8080/smartcampus/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d "{\"id\":\"OCC-001\",\"type\":\"Occupancy\",\"status\":\"ACTIVE\",\"currentValue\":0,\"roomId\":\"LIB-301\"}"
```
Expected: 201 Created with the new sensor object

### 5. Get Sensors filtered by type
```bash
curl -X GET "http://localhost:8080/smartcampus/api/v1/sensors?type=CO2"
```
Expected: 200 OK with only CO2 sensors

### 6. Post a Sensor Reading
```bash
curl -X POST http://localhost:8080/smartcampus/api/v1/sensors/TEMP-001/readings \
  -H "Content-Type: application/json" \
  -d "{\"value\":23.7}"
```
Expected: 201 Created with UUID, timestamp and value

### 7. Attempt to delete a room that has sensors (409 Conflict)
```bash
curl -X DELETE http://localhost:8080/smartcampus/api/v1/rooms/LIB-301
```
Expected: 409 Conflict

### 8. Attempt to create a sensor with invalid roomId (422 Unprocessable Entity)
```bash
curl -X POST http://localhost:8080/smartcampus/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d "{\"id\":\"BAD-001\",\"type\":\"Temperature\",\"status\":\"ACTIVE\",\"currentValue\":0,\"roomId\":\"FAKE-999\"}"
```
Expected: 422 Unprocessable Entity



## Report - Answers to Coursework Questions

### Part 1.1

By default, JAX-RS creates a **new instance of each resource class for every incoming HTTP request** (per-request scope). This means instance variables are not shared between requests and cannot hold state across calls.

This has a critical architectural implication for in-memory data: if state were stored in instance fields, every request would see an empty, fresh data structure. To solve this, our data store uses **static ConcurrentHashMap fields** shared across all instances of all resource classes. ConcurrentHashMap is used rather than a plain HashMap because it provides thread-safe reads and writes without explicit synchronized blocks, preventing race conditions when multiple requests arrive concurrently and attempt to read/write the same map.

### Part 1.2 

HATEOAS (Hypermedia As The Engine Of Application State) means that API responses include **links to related resources and available actions**, rather than just raw data. For example, the discovery endpoint returns links to /api/v1/rooms and /api/v1/sensors.

This benefits client developers because they do not need to hardcode or memorise URL structures. The API becomes self-documenting at runtime — clients discover navigation paths from responses themselves. This decouples clients from server URL structures, meaning the server can change paths without breaking clients that follow links, and reduces the cognitive overhead of reading static documentation.

### Part 2.1 

Returning **only IDs** minimises payload size, which is useful when there are thousands of rooms, but forces clients to make N additional requests to fetch each room's details — known as the N+1 problem — increasing total latency and server load.

Returning **full objects** increases payload size per response but eliminates extra round-trips, making it more efficient for clients that need all data. For most campus management use cases where room lists are consumed in full such as a dashboard, returning full objects is the better design. For very large collections, a combination of pagination and full objects is ideal.

### Part 2.2 

Yes, DELETE is **idempotent** in this implementation. Idempotency means that performing the same operation multiple times produces the same server state as doing it once.

First DELETE on an existing room with no sensors removes the room and state changes. Second DELETE on the same roomId finds nothing and returns 404 Not Found. The state does not change again because there is nothing to remove. The server state after both calls is identical — the room is absent. The response code changes from 200 to 404, but the state effect is the same, satisfying REST's definition of idempotency.

### Part 3.1 

The @Consumes(MediaType.APPLICATION_JSON) annotation tells JAX-RS that this endpoint only accepts requests with a Content-Type: application/json header.

If a client sends text/plain or application/xml, JAX-RS automatically returns HTTP 415 Unsupported Media Type before the resource method is ever invoked. The framework inspects the Content-Type request header, finds no matching @Consumes value among registered resource methods, and rejects the request. The developer does not need to write any manual content-type checking inside the method.

### Part 3.2 

Using @QueryParam for GET /api/v1/sensors?type=CO2 is superior to a path segment like /api/v1/sensors/type/CO2 for filtering because:

Path segments identify specific resources or entities. Query parameters express constraints or modifications to a collection retrieval. Filtering is not a resource — it is a search criterion. Query parameters are naturally optional, so without the type parameter the endpoint returns all sensors. A path-segment approach would require a separate route entirely. Multiple filters can be combined easily such as ?type=CO2&status=ACTIVE while path segments cannot do this without complex routing logic. REST best practice reserves path segments for resource identification and query strings for filtering, sorting, and pagination.

### Part 4.1 

The Sub-Resource Locator pattern uses a method with @Path but no HTTP verb annotation to delegate request handling to a separate class at runtime. JAX-RS calls the locator method to get an object, then dispatches the remaining path to that object.

The architectural benefits are separation of concerns where SensorResource handles sensor CRUD and SensorReadingResource handles reading history so each class has one focused job. Large APIs with deeply nested paths would become unmanageable in a single class and delegation keeps each class short and testable. The sub-resource class can be instantiated and tested in isolation. Adding more endpoints under /readings/ only requires changes to SensorReadingResource and not the parent class.

### Part 5.2 

A 404 Not Found response means the requested URL or endpoint itself does not exist. In this scenario the URL /api/v1/sensors is perfectly valid and was found by the server.

The problem is that the JSON body contains a roomId field referencing a room that does not exist. The request was syntactically correct with valid JSON and the correct endpoint, but the business logic validation failed because a referenced entity is missing. HTTP 422 Unprocessable Entity communicates precisely this — the server understood the request and parsed the JSON but cannot process it because the data inside is semantically invalid. This gives clients much more actionable feedback than a generic 404.

### Part 5.4 

Exposing raw Java stack traces to external API clients is a serious security vulnerability. Stack traces reveal exact class names, package structures, and library names which attackers cross-reference with public CVE databases to find known exploits in those exact versions. Internal architecture is disclosed through class names and method call chains which reveal the internal design of the application. File system paths in traces can guide directory traversal attacks. Attackers can reconstruct the code's decision paths to craft inputs that trigger specific branches they can exploit.

The Global Exception Mapper solves this by logging full details server-side only and returning a generic, safe message to the client.

### Part 5.5 

Using JAX-RS filters for cross-cutting concerns like logging is superior to manual Logger.info() calls in every resource method. One filter class logs every request and response so there is no repeated boilerplate in every method. Filters are guaranteed to fire for every request including future endpoints added by other developers so consistency is ensured. Resource methods stay focused on business logic while the filter handles the observability concern independently. Changing log format, log level, or adding correlation IDs requires a change in one place only. Filters run even when exceptions are thrown while method-level logging may be skipped if an exception occurs before the log statement.


