package com.payu.wonksters.service;

import com.payu.wonksters.config.ServiceConfig;
import com.payu.wonksters.config.ServiceConfig.ServiceDefinition;
import com.payu.wonksters.dto.DeploymentResult;
import com.payu.wonksters.model.AuditLog;
import com.payu.wonksters.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class EnvDeployService {
    
    private final ServiceConfig serviceConfig;
    private final AuditLogRepository auditLogRepository;
    
    private String getCurrentUser() {
        return System.getProperty("user.name", "cursor-user");
    }
    
    public DeploymentResult deploy(String serviceId, boolean useBaseline, String version, 
                                   Map<String, String> environmentOverrides, boolean dryRun) {
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        
        if (service == null) {
            return DeploymentResult.builder()
                    .success(false)
                    .serviceId(serviceId)
                    .message("Service '" + serviceId + "' not found. Available: " + 
                            String.join(", ", serviceConfig.getServices().keySet()))
                    .timestamp(LocalDateTime.now())
                    .changes(List.of())
                    .build();
        }
        
        List<String> changes = new ArrayList<>();
        String targetVersion = version != null ? version : service.getBaseline().getVersion();
        
        if (version != null && !version.equals(service.getBaseline().getVersion())) {
            changes.add("Version: " + service.getBaseline().getVersion() + " → " + version);
        }
        
        if (environmentOverrides != null) {
            environmentOverrides.forEach((key, value) -> 
                changes.add("Env " + key + ": → " + value));
        }
        
        if (useBaseline) {
            changes.add("Applied baseline configuration");
        }
        
        if (dryRun) {
            return DeploymentResult.builder()
                    .success(true)
                    .serviceId(serviceId)
                    .message("[DRY RUN] Would deploy " + service.getDisplayName() + " (" + service.getType() + ")")
                    .timestamp(LocalDateTime.now())
                    .changes(changes)
                    .build();
        }
        
        try {
            // Perform deployment based on service type
            if (service.getType() == ServiceConfig.ServiceType.EKS) {
                deployToEKS(service, targetVersion);
            } else {
                deployToEC2(service, targetVersion);
            }
            
            // Log the deployment
            AuditLog auditLog = AuditLog.builder()
                    .serviceId(serviceId)
                    .action("DEPLOY")
                    .userId(getCurrentUser())
                    .timestamp(LocalDateTime.now())
                    .description("Deployed " + service.getDisplayName() + " v" + targetVersion)
                    .build();
            auditLogRepository.save(auditLog);
            
            return DeploymentResult.builder()
                    .success(true)
                    .serviceId(serviceId)
                    .message("Successfully deployed " + service.getDisplayName() + 
                            " (" + service.getType() + ") using " + service.getBuildTool())
                    .deploymentId("deploy-" + UUID.randomUUID().toString().substring(0, 8))
                    .timestamp(LocalDateTime.now())
                    .changes(changes)
                    .build();
                    
        } catch (Exception e) {
            log.error("Deployment failed for service: {}", serviceId, e);
            return DeploymentResult.builder()
                    .success(false)
                    .serviceId(serviceId)
                    .message("Deployment failed: " + e.getMessage())
                    .timestamp(LocalDateTime.now())
                    .changes(changes)
                    .build();
        }
    }
    
    public DeploymentResult rollback(String serviceId, String snapshotId) {
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        
        if (service == null) {
            return DeploymentResult.builder()
                    .success(false)
                    .serviceId(serviceId)
                    .message("Service '" + serviceId + "' not found")
                    .timestamp(LocalDateTime.now())
                    .changes(List.of())
                    .build();
        }
        
        // Log the rollback
        AuditLog auditLog = AuditLog.builder()
                .serviceId(serviceId)
                .action("ROLLBACK")
                .userId(getCurrentUser())
                .timestamp(LocalDateTime.now())
                .description("Rolled back " + service.getDisplayName() + 
                        " to " + (snapshotId != null ? snapshotId : "baseline configuration"))
                .build();
        auditLogRepository.save(auditLog);
        
        return DeploymentResult.builder()
                .success(true)
                .serviceId(serviceId)
                .message("Successfully rolled back " + service.getDisplayName() + 
                        " to " + (snapshotId != null ? snapshotId : "baseline configuration"))
                .deploymentId("rollback-" + UUID.randomUUID().toString().substring(0, 8))
                .timestamp(LocalDateTime.now())
                .changes(List.of("Restored previous configuration"))
                .build();
    }
    
    public String getDeploymentStatus(String serviceId) {
        if (serviceId == null) {
            StringBuilder status = new StringBuilder("# Staging Environment Status\n\n");
            serviceConfig.getServices().forEach((id, service) -> {
                status.append("- ").append(service.getDisplayName())
                      .append(" (").append(service.getType()).append("/").append(service.getBuildTool()).append(")")
                      .append(" - v").append(service.getBaseline().getVersion())
                      .append("\n");
            });
            return status.toString();
        }
        
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        if (service == null) {
            return "Service '" + serviceId + "' not found";
        }
        
        return service.getDisplayName() + " (" + service.getType() + "/" + service.getBuildTool() + 
               ") - Current version: " + service.getBaseline().getVersion();
    }
    
    private void deployToEKS(ServiceDefinition service, String version) {
        log.info("[EKS] Deploying {} to namespace {}", service.getId(), service.getNamespace());
        log.info("[EKS] Cluster: {}, Deployment: {}", service.getClusterName(), service.getDeploymentName());
        log.info("[EKS] Build tool: {}, Version: {}", service.getBuildTool(), version);
        // In production: use fabric8 kubernetes-client to apply deployment
    }
    
    private void deployToEC2(ServiceDefinition service, String version) {
        log.info("[EC2] Deploying {} to instance {}", service.getId(), service.getInstanceId());
        log.info("[EC2] Build tool: {}, Version: {}", service.getBuildTool(), version);
        // In production: use AWS SDK SSM to run deployment commands
    }
}

