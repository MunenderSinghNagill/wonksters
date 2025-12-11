package com.payu.wonksters.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HealthResult {
    private String serviceId;
    private String status;
    private LocalDateTime lastChecked;
    private List<HealthIssue> issues;
    private Metrics metrics;
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HealthIssue {
        private String id;
        private String severity; // critical, warning, info
        private String message;
        private String suggestedFix;
        private boolean autoFixable;
    }
    
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Metrics {
        private double cpuUsage;
        private double memoryUsage;
        private int requestsPerSecond;
        private double errorRate;
    }
}

