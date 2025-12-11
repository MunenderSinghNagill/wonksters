package com.payu.wonksters.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Data
@Configuration
@ConfigurationProperties(prefix = "wonksters")
public class ServiceConfig {
    
    private Map<String, ServiceDefinition> services;
    
    @Data
    public static class ServiceDefinition {
        private String id;
        private String displayName;
        private ServiceType type;
        private BuildTool buildTool;
        private String namespace;
        private String deploymentName;
        private String clusterName;
        private String instanceId;
        private String healthEndpoint;
        private int port;
        private String codebasePath;
        private BaselineConfig baseline;
    }
    
    @Data
    public static class BaselineConfig {
        private String version;
        private Integer replicas;
        private String cpu;
        private String memory;
    }
    
    public enum ServiceType {
        EKS, EC2
    }
    
    public enum BuildTool {
        maven, gradle
    }
}

