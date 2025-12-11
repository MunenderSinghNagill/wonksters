package com.payu.wonksters.service;

import com.payu.wonksters.config.ServiceConfig;
import com.payu.wonksters.model.AuditLog;
import com.payu.wonksters.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuditService {
    
    private final AuditLogRepository auditLogRepository;
    private final ServiceConfig serviceConfig;
    
    public String getAuditReport(String serviceId, int hours) {
        LocalDateTime cutoff = LocalDateTime.now().minusHours(hours);
        List<AuditLog> logs;
        
        if (serviceId != null) {
            logs = auditLogRepository.findByServiceIdAndTimestampAfterOrderByTimestampDesc(serviceId, cutoff);
        } else {
            logs = auditLogRepository.findByTimestampAfterOrderByTimestampDesc(cutoff);
        }
        
        if (logs.isEmpty()) {
            return serviceId != null 
                    ? "No configuration changes for service '" + serviceId + "' in the last " + hours + " hours."
                    : "No configuration changes across all services in the last " + hours + " hours.";
        }
        
        StringBuilder report = new StringBuilder();
        report.append("# Audit Report - Last ").append(hours).append(" Hours\n\n");
        report.append("Generated: ").append(LocalDateTime.now()).append("\n");
        report.append("Total Changes: ").append(logs.size()).append("\n\n");
        report.append("---\n\n");
        
        // Group by service
        Map<String, List<AuditLog>> grouped = logs.stream()
                .collect(Collectors.groupingBy(AuditLog::getServiceId, LinkedHashMap::new, Collectors.toList()));
        
        DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss");
        
        for (Map.Entry<String, List<AuditLog>> entry : grouped.entrySet()) {
            String svcId = entry.getKey();
            var svcConfig = serviceConfig.getServices().get(svcId);
            String displayName = svcConfig != null ? svcConfig.getDisplayName() : svcId;
            
            report.append("## ").append(displayName).append("\n\n");
            report.append("| Time | Action | User | Description |\n");
            report.append("|------|--------|------|-------------|\n");
            
            for (AuditLog log : entry.getValue()) {
                report.append("| ").append(log.getTimestamp().format(timeFormatter))
                      .append(" | ").append(log.getAction())
                      .append(" | ").append(log.getUserId())
                      .append(" | ").append(log.getDescription())
                      .append(" |\n");
            }
            
            report.append("\n");
        }
        
        return report.toString();
    }
    
    public Map<String, Long> getAuditSummary(int hours) {
        LocalDateTime cutoff = LocalDateTime.now().minusHours(hours);
        
        Map<String, Long> summary = new LinkedHashMap<>();
        summary.put("total", auditLogRepository.countSince(cutoff));
        summary.put("deployments", auditLogRepository.countByActionSince("DEPLOY", cutoff));
        summary.put("rollbacks", auditLogRepository.countByActionSince("ROLLBACK", cutoff));
        summary.put("configChanges", auditLogRepository.countByActionSince("CONFIG_CHANGE", cutoff));
        summary.put("autoFixes", auditLogRepository.countByActionSince("AUTO_FIX", cutoff));
        
        return summary;
    }
    
    public String getRecentChanges(String serviceId) {
        List<AuditLog> logs = auditLogRepository.findByServiceIdOrderByTimestampDesc(serviceId);
        
        if (logs.isEmpty()) {
            return "No recent changes for " + serviceId;
        }
        
        return logs.stream()
                .limit(10)
                .map(log -> String.format("[%s] %s: %s (by %s)", 
                        log.getTimestamp(), log.getAction(), log.getDescription(), log.getUserId()))
                .collect(Collectors.joining("\n"));
    }
    
    public void logChange(String serviceId, String action, String description) {
        AuditLog log = AuditLog.builder()
                .serviceId(serviceId)
                .action(action)
                .userId(System.getProperty("user.name", "cursor-user"))
                .timestamp(LocalDateTime.now())
                .description(description)
                .build();
        auditLogRepository.save(log);
    }
}

