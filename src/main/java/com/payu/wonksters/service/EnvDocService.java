package com.payu.wonksters.service;

import com.payu.wonksters.config.ServiceConfig;
import com.payu.wonksters.config.ServiceConfig.ServiceDefinition;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class EnvDocService {
    
    private final ServiceConfig serviceConfig;
    private final ChatModel chatModel;
    
    public String generateDocumentation(String serviceId, boolean includeArchitecture, 
                                        boolean includeDeployment, boolean includeMonitoring, 
                                        boolean includeTroubleshooting) {
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        
        if (service == null) {
            return "Service '" + serviceId + "' not found";
        }
        
        StringBuilder doc = new StringBuilder();
        doc.append("# ").append(service.getDisplayName()).append(" - Technical Documentation\n\n");
        doc.append("Generated: ").append(LocalDateTime.now()).append("\n\n");
        doc.append("---\n\n");
        
        // Overview section
        doc.append(generateOverview(service));
        
        if (includeArchitecture) {
            doc.append("\n\n---\n\n");
            doc.append(generateArchitecture(service));
        }
        
        if (includeDeployment) {
            doc.append("\n\n---\n\n");
            doc.append(generateDeployment(service));
        }
        
        if (includeMonitoring) {
            doc.append("\n\n---\n\n");
            doc.append(generateMonitoring(service));
        }
        
        if (includeTroubleshooting) {
            doc.append("\n\n---\n\n");
            doc.append(generateTroubleshooting(service));
        }
        
        return doc.toString();
    }
    
    public String generateWithAI(String serviceId, String topic) {
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        
        if (service == null) {
            return "Service '" + serviceId + "' not found";
        }
        
        String codeContext = readServiceCode(service);
        
        String prompt = String.format("""
            You are a technical documentation expert. Generate detailed documentation for the following service:
            
            Service: %s
            Type: %s (deployed on %s)
            Build Tool: %s
            Port: %d
            
            Topic: %s
            
            Service Code Context:
            %s
            
            Generate comprehensive, well-structured documentation in Markdown format.
            Include code examples, diagrams (in ASCII), and best practices.
            """, 
            service.getDisplayName(),
            service.getType().name(),
            service.getType() == ServiceConfig.ServiceType.EKS ? "Kubernetes" : "EC2",
            service.getBuildTool(),
            service.getPort(),
            topic,
            codeContext
        );
        
        try {
            ChatClient chatClient = ChatClient.create(chatModel);
            return chatClient.prompt()
                    .user(prompt)
                    .call()
                    .content();
        } catch (Exception e) {
            log.warn("AI generation failed, using template: {}", e.getMessage());
            return generateDocumentation(serviceId, true, true, true, true);
        }
    }
    
    public String generateComparison() {
        StringBuilder doc = new StringBuilder();
        doc.append("# Staging Environment Services Comparison\n\n");
        doc.append("| Service | Type | Build Tool | Version | Port |\n");
        doc.append("|---------|------|------------|---------|------|\n");
        
        serviceConfig.getServices().forEach((id, service) -> {
            doc.append("| ").append(service.getDisplayName())
               .append(" | ").append(service.getType())
               .append(" | ").append(service.getBuildTool())
               .append(" | ").append(service.getBaseline().getVersion())
               .append(" | ").append(service.getPort())
               .append(" |\n");
        });
        
        return doc.toString();
    }
    
    public String generateFullDocumentation() {
        StringBuilder doc = new StringBuilder();
        doc.append("# Wonksters - Staging Environment Documentation\n\n");
        doc.append("Generated: ").append(LocalDateTime.now()).append("\n\n");
        doc.append("---\n\n");
        
        serviceConfig.getServices().forEach((id, service) -> {
            doc.append(generateDocumentation(id, true, true, true, true));
            doc.append("\n\n---\n\n");
        });
        
        return doc.toString();
    }
    
    private String generateOverview(ServiceDefinition service) {
        StringBuilder sb = new StringBuilder();
        sb.append("## Overview\n\n");
        sb.append("**Service ID:** ").append(service.getId()).append("\n");
        sb.append("**Type:** ").append(service.getType()).append("\n");
        sb.append("**Build Tool:** ").append(service.getBuildTool()).append("\n");
        sb.append("**Current Version:** ").append(service.getBaseline().getVersion()).append("\n");
        sb.append("**Health Endpoint:** ").append(service.getHealthEndpoint()).append("\n");
        sb.append("**Port:** ").append(service.getPort()).append("\n");
        
        if (service.getType() == ServiceConfig.ServiceType.EKS) {
            sb.append("\n### Kubernetes Configuration\n");
            sb.append("- Namespace: ").append(service.getNamespace()).append("\n");
            sb.append("- Deployment: ").append(service.getDeploymentName()).append("\n");
            sb.append("- Cluster: ").append(service.getClusterName()).append("\n");
            sb.append("- Replicas: ").append(service.getBaseline().getReplicas()).append("\n");
            sb.append("- CPU: ").append(service.getBaseline().getCpu()).append("\n");
            sb.append("- Memory: ").append(service.getBaseline().getMemory()).append("\n");
        } else {
            sb.append("\n### EC2 Configuration\n");
            sb.append("- Instance ID: ").append(service.getInstanceId()).append("\n");
        }
        
        return sb.toString();
    }
    
    private String generateArchitecture(ServiceDefinition service) {
        StringBuilder sb = new StringBuilder();
        sb.append("## Architecture\n\n");
        
        if (service.getType() == ServiceConfig.ServiceType.EKS) {
            sb.append("### Kubernetes Architecture\n\n");
            sb.append("```\n");
            sb.append("┌─────────────────────────────────────────────────────────────┐\n");
            sb.append("│                        EKS Cluster                          │\n");
            sb.append("│  ┌─────────────────────────────────────────────────────┐   │\n");
            sb.append("│  │                 Namespace: ").append(String.format("%-20s", service.getNamespace())).append("│   │\n");
            sb.append("│  │  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐ │   │\n");
            sb.append("│  │  │   Pod 1     │  │   Pod 2     │  │   Pod N     │ │   │\n");
            sb.append("│  │  └─────────────┘  └─────────────┘  └─────────────┘ │   │\n");
            sb.append("│  │                          │                         │   │\n");
            sb.append("│  │                   ┌──────┴──────┐                  │   │\n");
            sb.append("│  │                   │   Service   │                  │   │\n");
            sb.append("│  │                   └──────┬──────┘                  │   │\n");
            sb.append("│  └──────────────────────────┼──────────────────────────┘   │\n");
            sb.append("│                      ┌──────┴──────┐                       │\n");
            sb.append("│                      │   Ingress   │                       │\n");
            sb.append("│                      └─────────────┘                       │\n");
            sb.append("└─────────────────────────────────────────────────────────────┘\n");
            sb.append("```\n");
        } else {
            sb.append("### EC2 Architecture\n\n");
            sb.append("```\n");
            sb.append("┌─────────────────────────────────────────────────────────────┐\n");
            sb.append("│                         AWS VPC                             │\n");
            sb.append("│  ┌──────────────────┐      ┌──────────────────┐            │\n");
            sb.append("│  │   Load Balancer  │──────│   EC2 Instance   │            │\n");
            sb.append("│  └──────────────────┘      │   ").append(String.format("%-14s", service.getInstanceId())).append(" │            │\n");
            sb.append("│                            │  ┌────────────┐  │            │\n");
            sb.append("│                            │  │  ").append(String.format("%-8s", service.getId())).append("  │  │            │\n");
            sb.append("│                            │  └────────────┘  │            │\n");
            sb.append("│                            └──────────────────┘            │\n");
            sb.append("└─────────────────────────────────────────────────────────────┘\n");
            sb.append("```\n");
        }
        
        return sb.toString();
    }
    
    private String generateDeployment(ServiceDefinition service) {
        StringBuilder sb = new StringBuilder();
        sb.append("## Deployment\n\n");
        
        String buildCommand = service.getBuildTool() == ServiceConfig.BuildTool.gradle 
                ? "./gradlew clean build -x test" 
                : "mvn clean package -DskipTests";
        
        sb.append("### Build Command\n");
        sb.append("```bash\n");
        sb.append("cd ").append(service.getCodebasePath()).append("\n");
        sb.append(buildCommand).append("\n");
        sb.append("```\n\n");
        
        sb.append("### Deployment Steps\n");
        sb.append("1. Build the artifact\n");
        sb.append("2. Run tests\n");
        sb.append("3. Deploy to ").append(service.getType()).append("\n");
        sb.append("4. Verify health at ").append(service.getHealthEndpoint()).append("\n");
        
        return sb.toString();
    }
    
    private String generateMonitoring(ServiceDefinition service) {
        StringBuilder sb = new StringBuilder();
        sb.append("## Monitoring & Observability\n\n");
        sb.append("### Health Endpoint\n");
        sb.append("`").append(service.getHealthEndpoint()).append("`\n\n");
        sb.append("### Key Metrics\n");
        sb.append("- CPU Usage\n");
        sb.append("- Memory Usage\n");
        sb.append("- Request Latency (p50, p95, p99)\n");
        sb.append("- Error Rate\n");
        sb.append("- Request Throughput\n");
        return sb.toString();
    }
    
    private String generateTroubleshooting(ServiceDefinition service) {
        StringBuilder sb = new StringBuilder();
        sb.append("## Troubleshooting\n\n");
        
        if (service.getType() == ServiceConfig.ServiceType.EKS) {
            sb.append("### Common Issues\n\n");
            sb.append("**1. Pod CrashLoopBackOff**\n");
            sb.append("```bash\n");
            sb.append("kubectl logs -f deployment/").append(service.getDeploymentName())
              .append(" -n ").append(service.getNamespace()).append("\n");
            sb.append("```\n\n");
            sb.append("**2. Service Unreachable**\n");
            sb.append("```bash\n");
            sb.append("kubectl get endpoints -n ").append(service.getNamespace()).append("\n");
            sb.append("```\n");
        } else {
            sb.append("### Common Issues\n\n");
            sb.append("**1. Service Not Responding**\n");
            sb.append("```bash\n");
            sb.append("ssh ").append(service.getInstanceId()).append(" \"systemctl status ")
              .append(service.getId()).append("\"\n");
            sb.append("```\n");
        }
        
        return sb.toString();
    }
    
    private String readServiceCode(ServiceDefinition service) {
        try {
            Path propsPath = Path.of(service.getCodebasePath(), 
                    "src/main/resources/application.properties");
            if (Files.exists(propsPath)) {
                String content = Files.readString(propsPath);
                return content.length() > 2000 ? content.substring(0, 2000) + "..." : content;
            }
        } catch (IOException e) {
            log.warn("Could not read service config: {}", e.getMessage());
        }
        return "Configuration file not accessible";
    }
}

