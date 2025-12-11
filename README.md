# Wonksters

**Java Spring Boot + Spring AI Environment Management Tool**

Manage your staging services directly from Cursor via MCP or through REST APIs.

## 🎯 Services Managed

| Service | Platform | Build Tool | Port | Codebase |
|---------|----------|------------|------|----------|
| Storecard | EKS | Gradle | 8080 | `/backend/storecard` |
| RE (Recommendation Engine) | EKS | Gradle | 8090 | `/backend/recommendationengine` |
| API Layer | EC2 | Maven | 8085 | `/backend/apilayer` |
| OTP Authentication | EC2 | Gradle | 8013 | `/backend/otp-authentication` |

## ✨ Features

### 1. Env Deploy
Deploy services using baseline configuration with Maven or Gradle support.

### 2. Env Doctor
Diagnose and auto-fix environment issues (EKS pods, EC2 instances).

### 3. Env Doc (Spring AI)
AI-powered documentation generation using Spring AI + OpenAI.

### 4. Audit (24h)
Track all configuration changes with user attribution.

### 5. Collaboration
Real-time concurrent user awareness via WebSocket.

### 6. Codebase Tools
Explore service code, configs, endpoints, and dependencies.

## 🚀 Quick Start

### 1. Build the Project

```bash
cd /Users/munender.nagill/workspace/payments/wonksters
./gradlew build
```

### 2. Run as REST API Server

```bash
./gradlew bootRun
```

Access at: http://localhost:8888

### 3. Configure for Cursor MCP

Add to `~/.cursor/mcp.json`:

```json
{
  "mcpServers": {
    "wonksters": {
      "command": "java",
      "args": ["-cp", "build/libs/wonksters.jar", "com.payu.wonksters.mcp.McpServerRunner"],
      "cwd": "/Users/munender.nagill/workspace/payments/wonksters"
    }
  }
}
```

Or using Gradle:

```json
{
  "mcpServers": {
    "wonksters": {
      "command": "./gradlew",
      "args": ["mcp", "-q", "--console=plain"],
      "cwd": "/Users/munender.nagill/workspace/payments/wonksters"
    }
  }
}
```

## 🔌 REST API Endpoints

### Services
- `GET /api/v1/services` - List all services
- `GET /api/v1/services/{id}` - Get service details

### Deployment
- `POST /api/v1/deploy/{id}` - Deploy service
- `POST /api/v1/rollback/{id}` - Rollback service
- `GET /api/v1/status` - Get deployment status

### Doctor
- `GET /api/v1/doctor/diagnose/{id}` - Diagnose service
- `POST /api/v1/doctor/heal/{id}?autoFix=true` - Heal service
- `GET /api/v1/doctor/checkall` - Check all services

### Documentation
- `GET /api/v1/doc/{id}` - Generate documentation
- `GET /api/v1/doc/ai/{id}?topic=deployment` - AI-generated docs
- `GET /api/v1/doc/compare` - Compare services

### Audit
- `GET /api/v1/audit` - View audit log
- `GET /api/v1/audit/summary` - Audit summary

### Collaboration
- `GET /api/v1/who` - Active users
- `GET /api/v1/lock/{id}` - Check lock status

### Codebase
- `GET /api/v1/code/{id}/info` - Codebase info
- `GET /api/v1/code/{id}/config?profile=staging` - Read config
- `GET /api/v1/code/{id}/structure` - Directory tree
- `GET /api/v1/code/{id}/controllers` - List controllers
- `GET /api/v1/code/{id}/endpoints` - List endpoints
- `GET /api/v1/code/{id}/dependencies` - Show dependencies

## 🛠️ MCP Tools (via Cursor)

Ask me naturally:
- "List all staging services"
- "Deploy storecard"
- "Check health of RE"
- "Generate docs for apilayer"
- "Show config for otp-service"
- "Who is working on staging?"

## 📁 Project Structure

```
wonksters/
├── build.gradle                 # Gradle build config
├── src/main/java/com/payu/wonksters/
│   ├── WonkstersApplication.java
│   ├── config/
│   │   ├── ServiceConfig.java   # Service definitions
│   │   └── WebSocketConfig.java
│   ├── controller/
│   │   └── WonkstersController.java
│   ├── dto/
│   │   ├── DeploymentResult.java
│   │   ├── DoctorResult.java
│   │   └── HealthResult.java
│   ├── mcp/
│   │   └── McpServerRunner.java # MCP Server for Cursor
│   ├── model/
│   │   ├── ActiveUser.java
│   │   └── AuditLog.java
│   ├── repository/
│   │   ├── ActiveUserRepository.java
│   │   └── AuditLogRepository.java
│   └── service/
│       ├── EnvDeployService.java
│       ├── EnvDoctorService.java
│       ├── EnvDocService.java   # Spring AI integration
│       ├── AuditService.java
│       ├── CollaborationService.java
│       └── CodebaseService.java
└── src/main/resources/
    └── application.yml          # Configuration
```

## 🔧 Configuration

### Spring AI (OpenAI)

Set your OpenAI API key:

```bash
export OPENAI_API_KEY=sk-your-key-here
```

### AWS Integration

For production AWS integration:

```bash
export AWS_ACCESS_KEY_ID=your_key
export AWS_SECRET_ACCESS_KEY=your_secret
export AWS_REGION=ap-south-1
```

## 📊 Technologies

- **Spring Boot 3.3** - Application framework
- **Spring AI** - AI/LLM integration (OpenAI)
- **Spring Data JPA** - Database access (H2)
- **Spring WebSocket** - Real-time collaboration
- **AWS SDK** - EKS/EC2 management
- **Fabric8 Kubernetes Client** - K8s operations
- **Gradle** - Build tool

---

Built with ❤️ for the Payments Team
