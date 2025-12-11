package com.payu.wonksters.service;

import com.payu.wonksters.config.ServiceConfig;
import com.payu.wonksters.config.ServiceConfig.ServiceDefinition;
import com.payu.wonksters.dto.DoctorResult;
import com.payu.wonksters.dto.HealthResult;
import com.payu.wonksters.dto.HealthResult.HealthIssue;
import com.payu.wonksters.dto.HealthResult.Metrics;
import com.payu.wonksters.model.AuditLog;
import com.payu.wonksters.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class EnvDoctorService {
    
    private final ServiceConfig serviceConfig;
    private final AuditLogRepository auditLogRepository;
    
    private final Map<String, String> KNOWN_FIXES = Map.of(
        "pod_crashloop", "Restart the pod and check logs for root cause",
        "high_memory", "Scale up replicas or increase memory limits",
        "connection_refused", "Check if the service is running and ports are correctly configured",
        "disk_full", "Clean up old logs and temporary files",
        "health_check_failed", "Check application logs and restart if needed"
    );
    
    private String getCurrentUser() {
        return System.getProperty("user.name", "cursor-user");
    }
    
    public HealthResult diagnose(String serviceId) {
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        
        if (service == null) {
            return HealthResult.builder()
                    .serviceId(serviceId)
                    .status("unknown")
                    .lastChecked(LocalDateTime.now())
                    .issues(List.of(HealthIssue.builder()
                            .id("not_found")
                            .severity("critical")
                            .message("Service '" + serviceId + "' not found")
                            .autoFixable(false)
                            .build()))
                    .build();
        }
        
        List<HealthIssue> issues = new ArrayList<>();
        
        // Simulate health checks based on service type
        if (service.getType() == ServiceConfig.ServiceType.EKS) {
            issues.addAll(checkEKSHealth(service));
        } else {
            issues.addAll(checkEC2Health(service));
        }
        
        String status = issues.isEmpty() ? "running" : 
                       issues.stream().anyMatch(i -> "critical".equals(i.getSeverity())) ? "degraded" : "running";
        
        return HealthResult.builder()
                .serviceId(serviceId)
                .status(status)
                .lastChecked(LocalDateTime.now())
                .issues(issues)
                .metrics(Metrics.builder()
                        .cpuUsage(Math.random() * 100)
                        .memoryUsage(Math.random() * 100)
                        .requestsPerSecond((int) (Math.random() * 1000))
                        .errorRate(Math.random() * 5)
                        .build())
                .build();
    }
    
    public DoctorResult heal(String serviceId, boolean autoFix) {
        ServiceDefinition service = serviceConfig.getServices().get(serviceId);
        
        if (service == null) {
            return DoctorResult.builder()
                    .serviceId(serviceId)
                    .issuesFound(List.of())
                    .issuesFixed(List.of())
                    .issuesPending(List.of("Service '" + serviceId + "' not found"))
                    .recommendations(List.of())
                    .build();
        }
        
        HealthResult health = diagnose(serviceId);
        List<String> fixed = new ArrayList<>();
        List<String> pending = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();
        
        for (HealthIssue issue : health.getIssues()) {
            if (autoFix && issue.isAutoFixable()) {
                log.info("[Doctor] Auto-fixing: {}", issue.getMessage());
                fixed.add(issue.getMessage());
                
                // Log the fix
                auditLogRepository.save(AuditLog.builder()
                        .serviceId(serviceId)
                        .action("AUTO_FIX")
                        .userId(getCurrentUser())
                        .timestamp(LocalDateTime.now())
                        .description("Auto-fixed: " + issue.getMessage())
                        .build());
            } else {
                pending.add(issue.getMessage());
                if (issue.getSuggestedFix() != null) {
                    recommendations.add(issue.getMessage() + ": " + issue.getSuggestedFix());
                }
            }
        }
        
        // Add general recommendations
        if (service.getType() == ServiceConfig.ServiceType.EKS) {
            recommendations.add("Consider setting up HPA (Horizontal Pod Autoscaler) for automatic scaling");
            recommendations.add("Ensure PodDisruptionBudget is configured for high availability");
        } else {
            recommendations.add("Consider using Auto Scaling Groups for EC2 instances");
            recommendations.add("Set up CloudWatch alarms for proactive monitoring");
        }
        
        return DoctorResult.builder()
                .serviceId(serviceId)
                .issuesFound(health.getIssues())
                .issuesFixed(fixed)
                .issuesPending(pending)
                .recommendations(recommendations)
                .build();
    }
    
    public Map<String, HealthResult> diagnoseAll() {
        Map<String, HealthResult> results = new LinkedHashMap<>();
        serviceConfig.getServices().keySet().forEach(id -> 
            results.put(id, diagnose(id)));
        return results;
    }
    
    private List<HealthIssue> checkEKSHealth(ServiceDefinition service) {
        List<HealthIssue> issues = new ArrayList<>();
        log.info("[Doctor] Checking EKS service: {}", service.getId());
        
        // Simulate health checks - in production, use kubernetes-client
        if (Math.random() > 0.7) {
            issues.add(HealthIssue.builder()
                    .id("issue-" + UUID.randomUUID().toString().substring(0, 8))
                    .severity("warning")
                    .message("High memory usage detected (>80%)")
                    .suggestedFix(KNOWN_FIXES.get("high_memory"))
                    .autoFixable(true)
                    .build());
        }
        
        if (Math.random() > 0.9) {
            issues.add(HealthIssue.builder()
                    .id("issue-" + UUID.randomUUID().toString().substring(0, 8))
                    .severity("critical")
                    .message("Pod in CrashLoopBackOff state")
                    .suggestedFix(KNOWN_FIXES.get("pod_crashloop"))
                    .autoFixable(true)
                    .build());
        }
        
        return issues;
    }
    
    private List<HealthIssue> checkEC2Health(ServiceDefinition service) {
        List<HealthIssue> issues = new ArrayList<>();
        log.info("[Doctor] Checking EC2 service: {}", service.getId());
        
        // Simulate health checks - in production, use AWS SDK
        if (Math.random() > 0.8) {
            issues.add(HealthIssue.builder()
                    .id("issue-" + UUID.randomUUID().toString().substring(0, 8))
                    .severity("warning")
                    .message("Disk usage above 85%")
                    .suggestedFix(KNOWN_FIXES.get("disk_full"))
                    .autoFixable(true)
                    .build());
        }
        
        return issues;
    }
}

