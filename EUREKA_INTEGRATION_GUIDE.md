# Hướng dẫn Tích hợp Eureka, API Gateway và OpenFeign

## 1. Kiến trúc hệ thống

```
┌─────────────────┐
│   Eureka Server │ (Port 8761)
│   (Service      │
│    Registry)    │
└────────┬────────┘
         │
    ┌────┴────┬──────────────┬─────────────┐
    │          │              │             │
┌───┴──┐ ┌────┴────┐ ┌───────┴─────┐ ┌────┴────┐
│ API  │ │  Core   │ │   AI Spring  │ │ (Có thể │
│Gate  │ │Manager  │ │   Service    │ │ thêm    │
│way   │ │Service  │ │              │ │ services│
│(8080)│ │(8082)   │ │   (8001)     │ │ khác)   │
└──────┘ └────┬────┘ └──────────────┘ └─────────┘
       │ Feign │
       │Client │
```

## 2. Services đã cấu hình

### Eureka Server (Port 8761)
- **Tên ứng dụng**: eureka-server
- **Vai trò**: Service Registry - quản lý danh sách các services đang chạy
- **Cấu hình**: `servers/eureka-server/src/main/resources/application.properties`

### API Gateway (Port 8080)
- **Tên ứng dụng**: api-gateway
- **Vai trò**: Điểm vào duy nhất cho tất cả client requests
- **Routing Routes**:
  - `/api/core/**` → core-management-service
  - `/api/training/**` → ai-spring-service
  - `/api/roi/**` → core-management-service
  - `/api/models/**` → core-management-service
- **Cấu hình**: `servers/gateway/src/main/resources/application.properties`

### Core Management Service (Port 8082)
- **Tên ứng dụng**: core-management-service
- **Vai trò**: Quản lý datasets, models, training workflows
- **OpenFeign Client**: AiSpringServiceClient (gọi ai-spring-service)
- **Endpoints**: 
  - `POST /api/training/roi/start` - Khởi động training
  - `GET /api/training/roi/jobs/{jobId}/progress` - Lấy tiến độ
  - `POST /api/training/roi/jobs/{jobId}/callback` - Nhận callback từ ai-spring
- **Cấu hình**: `servers/services/core-management-service/src/main/resources/application.properties`

### AI Spring Service (Port 8001)
- **Tên ứng dụng**: ai-spring-service
- **Vai trò**: Thực thi Python training scripts, báo cáo tiến độ
- **Endpoints**:
  - `POST /api/training/roi/start` - Nhận request training từ core
  - `GET /api/training/roi/jobs/{jobId}/progress` - Trả tiến độ real-time
- **Cấu hình**: `servers/services/ai-spring-service/src/main/resources/application.properties`

## 3. OpenFeign Client

### AiSpringServiceClient
Location: `servers/services/core-management-service/src/main/java/com/example/core_management_service/client/AiSpringServiceClient.java`

```java
@FeignClient(name = "ai-spring-service")
public interface AiSpringServiceClient {
    @PostMapping("/api/training/roi/start")
    Map<String, Object> startTraining(@RequestBody Map<String, Object> trainingRequest);

    @GetMapping("/api/training/roi/jobs/{jobId}/progress")
    Map<String, Object> getTrainingProgress(@PathVariable("jobId") Long jobId);

    @GetMapping("/api/training/roi/jobs/{jobId}/state")
    Map<String, Object> getTrainingState(@PathVariable("jobId") Long jobId);
}
```

**Cách sử dụng**:
- Inject `AiSpringServiceClient` vào service
- Feign sẽ tự động thay thế HTTP calls
- Eureka discovery tự động resolve `ai-spring-service` hostname

## 4. Luồng yêu cầu

### Client → Gateway → Service

```
Frontend (5173)
      │
      │ POST /api/training/roi/start
      ↓
API Gateway (8080)
      │
      │ Route to lb://core-management-service
      ↓
Core Management Service (8082)
      │
      │ Feign call (ai-spring-service)
      ↓
AI Spring Service (8001)
      │
      │ Callback POST /api/training/roi/jobs/{id}/callback
      ↓
Core Management Service (8082)
```

## 5. Cách chạy hệ thống

### Bước 1: Khởi động Eureka Server
```bash
cd servers/eureka-server
./mvnw clean spring-boot:run
```

### Bước 2: Khởi động AI Spring Service
```bash
cd servers/services/ai-spring-service
./mvnw clean spring-boot:run
```

### Bước 3: Khởi động Core Management Service
```bash
cd servers/services/core-management-service
./mvnw clean spring-boot:run
```

### Bước 4: Khởi động API Gateway
```bash
cd servers/gateway
./mvnw clean spring-boot:run
```

### Bước 5: Kiểm tra Eureka Dashboard
Truy cập: http://localhost:8761

Bạn sẽ thấy 3 services đã registered:
- ai-spring-service
- core-management-service
- api-gateway

## 6. Environment Variables

Các biến môi trường cấu hình cho từng service:

### Eureka Server
```
EUREKA_SERVER_URL=http://localhost:8761/eureka/
```

### Core Management Service
```
SERVER_PORT=8082
EUREKA_SERVER_URL=http://localhost:8761/eureka/
DB_URL=jdbc:postgresql://localhost:5432/new_ocr
DB_USERNAME=root
DB_PASSWORD=12345
AI_CALLBACK_SECRET=dev-callback-secret
DATASET_VERSIONS_DIR=uploads/dataset-versions
```

### AI Spring Service
```
SERVER_PORT=8001
EUREKA_SERVER_URL=http://localhost:8761/eureka/
PYTHON_COMMAND=python
TRAIN_SCRIPT_PATH=D:/school/se2_year4/sofware architecture and design/code/servers/services/ai-spring-service/scripts/train_roi.py
CORE_CALLBACK_BASE_URL=http://localhost:8082
CORE_CALLBACK_SECRET=dev-callback-secret
```

### API Gateway
```
EUREKA_SERVER_URL=http://localhost:8761/eureka/
```

## 7. Testing Endpoints

### Qua API Gateway (Khuyên dùng)
```bash
# Start Training
curl -X POST http://localhost:8080/api/training/roi/start \
  -H "Content-Type: application/json" \
  -d '{...}'

# Get Progress
curl http://localhost:8080/api/training/roi/jobs/1/progress
```

### Trực tiếp Service (Testing)
```bash
# Qua Core Service trực tiếp
curl -X POST http://localhost:8082/api/training/roi/start \
  -H "Content-Type: application/json" \
  -d '{...}'

# Qua AI Spring trực tiếp
curl http://localhost:8001/api/training/roi/jobs/1/progress
```

## 8. Logging & Monitoring

### Xem Feign logs
Thêm vào `application.properties`:
```properties
logging.level.com.example.core_management_service=DEBUG
logging.level.org.springframework.cloud.openfeign=DEBUG
```

### Xem Gateway logs
```properties
logging.level.org.springframework.cloud.gateway=DEBUG
```

### Eureka logs
```properties
logging.level.com.netflix.eureka=INFO
```

## 9. Thêm Service mới

Để thêm service mới vào hệ thống:

1. **Pom.xml dependencies**:
```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-openfeign</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-loadbalancer</artifactId>
</dependency>
```

2. **Application class**:
```java
@EnableDiscoveryClient
@EnableFeignClients
@SpringBootApplication
public class MyServiceApplication { }
```

3. **application.properties**:
```properties
spring.application.name=my-service
server.port=8XXX
eureka.client.serviceUrl.defaultZone=http://localhost:8761/eureka/
eureka.instance.preferIpAddress=true
eureka.instance.hostname=localhost
```

4. **Tạo Feign Client nếu cần gọi service khác**

5. **Cấu hình Route trong GatewayRouteConfig.java**:
```java
.route("my-service", r -> r
    .path("/api/myservice/**")
    .uri("lb://my-service"))
```

## 10. Troubleshooting

### Services không register vào Eureka
- Kiểm tra Eureka server đang chạy (http://localhost:8761)
- Kiểm tra `eureka.client.serviceUrl.defaultZone` đúng URL
- Kiểm tra `spring.application.name` không trùng

### Feign call thất bại
- Kiểm tra service đã register vào Eureka
- Kiểm tra Feign client `name` trùng với `spring.application.name`
- Kiểm tra endpoints đúng

### Gateway không route được
- Kiểm tra service tên trong route config (`lb://service-name`)
- Kiểm tra service đã register và health OK
- Kiểm tra path pattern đúng

## 11. Các tệp đã sửa đổi

- ✅ `servers/eureka-server/src/main/resources/application.properties` - Thêm eviction-interval
- ✅ `servers/gateway/src/main/java/com/example/api_gateway/ApiGatewayApplication.java` - Thêm @EnableDiscoveryClient
- ✅ `servers/gateway/src/main/java/com/example/api_gateway/config/GatewayRouteConfig.java` - Thêm routes
- ✅ `servers/gateway/src/main/resources/application.properties` - Thêm Eureka config
- ✅ `servers/services/core-management-service/pom.xml` - Thêm OpenFeign, LoadBalancer
- ✅ `servers/services/core-management-service/src/main/java/com/example/core_management_service/CoreManagementServiceApplication.java` - Thêm @EnableFeignClients
- ✅ `servers/services/core-management-service/src/main/java/com/example/core_management_service/client/AiSpringServiceClient.java` - Tạo Feign client
- ✅ `servers/services/core-management-service/src/main/java/com/example/core_management_service/service/RoiTrainingService.java` - Cập nhật dùng Feign
- ✅ `servers/services/core-management-service/src/main/resources/application.properties` - Cập nhật Eureka config
- ✅ `servers/services/ai-spring-service/pom.xml` - Thêm Eureka dependencies
- ✅ `servers/services/ai-spring-service/src/main/java/com/example/ai_spring_service/AiSpringServiceApplication.java` - Thêm @EnableDiscoveryClient
- ✅ `servers/services/ai-spring-service/src/main/resources/application.properties` - Thêm Eureka config
