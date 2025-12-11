package com.payu.wonksters.mcp;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.payu.wonksters.config.ServiceConfig;
import com.payu.wonksters.dto.DeploymentResult;
import com.payu.wonksters.dto.DoctorResult;
import com.payu.wonksters.dto.HealthResult;
import com.payu.wonksters.service.*;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ApplicationContext;

import java.io.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * MCP Server Runner for Cursor integration.
 * This class provides a stdio-based MCP server that Cursor can connect to.
 */
public class McpServerRunner {
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    private EnvDeployService deployService;
    private EnvDoctorService doctorService;
    private EnvDocService docService;
    private AuditService auditService;
    private CollaborationService collaborationService;
    private CodebaseService codebaseService;
    private ServiceConfig serviceConfig;
    
    public static void main(String[] args) {
        // Start Spring context
        ApplicationContext context = SpringApplication.run(
                com.payu.wonksters.WonkstersApplication.class, args);
        
        McpServerRunner runner = new McpServerRunner();
        runner.deployService = context.getBean(EnvDeployService.class);
        runner.doctorService = context.getBean(EnvDoctorService.class);
        runner.docService = context.getBean(EnvDocService.class);
        runner.auditService = context.getBean(AuditService.class);
        runner.collaborationService = context.getBean(CollaborationService.class);
        runner.codebaseService = context.getBean(CodebaseService.class);
        runner.serviceConfig = context.getBean(ServiceConfig.class);
        
        runner.run();
    }
    
    public void run() {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        PrintWriter writer = new PrintWriter(System.out, true);
        
        System.err.println("Wonksters MCP Server started");
        
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                try {
                    JsonNode request = objectMapper.readTree(line);
                    JsonNode response = handleRequest(request);
                    writer.println(objectMapper.writeValueAsString(response));
                } catch (Exception e) {
                    System.err.println("Error processing request: " + e.getMessage());
                    ObjectNode error = objectMapper.createObjectNode();
                    error.put("jsonrpc", "2.0");
                    error.putNull("id");
                    ObjectNode errorObj = error.putObject("error");
                    errorObj.put("code", -32603);
                    errorObj.put("message", e.getMessage());
                    writer.println(objectMapper.writeValueAsString(error));
                }
            }
        } catch (IOException e) {
            System.err.println("IO Error: " + e.getMessage());
        }
    }
    
    private JsonNode handleRequest(JsonNode request) {
        String method = request.get("method").asText();
        JsonNode id = request.get("id");
        JsonNode params = request.get("params");
        
        ObjectNode response = objectMapper.createObjectNode();
        response.put("jsonrpc", "2.0");
        response.set("id", id);
        
        try {
            switch (method) {
                case "initialize":
                    response.set("result", handleInitialize());
                    break;
                case "tools/list":
                    response.set("result", handleListTools());
                    break;
                case "tools/call":
                    response.set("result", handleToolCall(params));
                    break;
                case "resources/list":
                    response.set("result", handleListResources());
                    break;
                case "resources/read":
                    response.set("result", handleReadResource(params));
                    break;
                default:
                    ObjectNode error = response.putObject("error");
                    error.put("code", -32601);
                    error.put("message", "Method not found: " + method);
            }
        } catch (Exception e) {
            ObjectNode error = response.putObject("error");
            error.put("code", -32603);
            error.put("message", e.getMessage());
        }
        
        return response;
    }
    
    private JsonNode handleInitialize() {
        ObjectNode result = objectMapper.createObjectNode();
        result.put("protocolVersion", "2024-11-05");
        
        ObjectNode capabilities = result.putObject("capabilities");
        capabilities.putObject("tools");
        capabilities.putObject("resources");
        
        ObjectNode serverInfo = result.putObject("serverInfo");
        serverInfo.put("name", "wonksters");
        serverInfo.put("version", "1.0.0");
        
        return result;
    }
    
    private JsonNode handleListTools() {
        ObjectNode result = objectMapper.createObjectNode();
        ArrayNode tools = result.putArray("tools");
        
        // Add all tools
        addTool(tools, "env_deploy", "Deploy a service to staging environment using baseline configuration",
                Map.of("service", "string", "version", "string", "useBaseline", "boolean", "dryRun", "boolean"));
        addTool(tools, "env_rollback", "Rollback a service to its previous configuration",
                Map.of("service", "string", "snapshotId", "string"));
        addTool(tools, "env_status", "Get deployment status of services",
                Map.of("service", "string"));
        addTool(tools, "env_doctor_diagnose", "Diagnose health issues for a service",
                Map.of("service", "string"));
        addTool(tools, "env_doctor_heal", "Attempt to fix issues in a service",
                Map.of("service", "string", "autoFix", "boolean"));
        addTool(tools, "env_doctor_checkall", "Health check all services", Map.of());
        addTool(tools, "env_doc_generate", "Generate documentation for a service",
                Map.of("service", "string"));
        addTool(tools, "env_doc_compare", "Compare all services", Map.of());
        addTool(tools, "env_audit", "View audit log", Map.of("service", "string", "hours", "integer"));
        addTool(tools, "env_audit_summary", "Get audit summary", Map.of("hours", "integer"));
        addTool(tools, "env_who", "See active users", Map.of());
        addTool(tools, "env_lock_check", "Check if service is locked", Map.of("service", "string"));
        addTool(tools, "env_list", "List all services", Map.of());
        addTool(tools, "env_info", "Get service info", Map.of("service", "string"));
        addTool(tools, "code_info", "Get codebase info", Map.of("service", "string"));
        addTool(tools, "code_config", "Read service config", Map.of("service", "string", "profile", "string"));
        addTool(tools, "code_structure", "Show directory structure", Map.of("service", "string"));
        addTool(tools, "code_build_status", "Check build artifacts", Map.of("service", "string"));
        addTool(tools, "code_search", "Search in codebase", Map.of("service", "string", "term", "string"));
        addTool(tools, "code_controllers", "List controllers", Map.of("service", "string"));
        addTool(tools, "code_endpoints", "List API endpoints", Map.of("service", "string"));
        addTool(tools, "code_dependencies", "Show dependencies", Map.of("service", "string"));
        addTool(tools, "code_build_command", "Get build command", Map.of("service", "string"));
        addTool(tools, "code_test_command", "Get test command", Map.of("service", "string"));
        
        return result;
    }
    
    private void addTool(ArrayNode tools, String name, String description, Map<String, String> params) {
        ObjectNode tool = tools.addObject();
        tool.put("name", name);
        tool.put("description", description);
        
        ObjectNode inputSchema = tool.putObject("inputSchema");
        inputSchema.put("type", "object");
        ObjectNode properties = inputSchema.putObject("properties");
        
        for (Map.Entry<String, String> entry : params.entrySet()) {
            ObjectNode prop = properties.putObject(entry.getKey());
            prop.put("type", entry.getValue());
        }
    }
    
    private JsonNode handleToolCall(JsonNode params) {
        String toolName = params.get("name").asText();
        JsonNode args = params.get("arguments");
        
        String result = executeToolCall(toolName, args);
        
        ObjectNode response = objectMapper.createObjectNode();
        ArrayNode content = response.putArray("content");
        ObjectNode textContent = content.addObject();
        textContent.put("type", "text");
        textContent.put("text", result);
        
        return response;
    }
    
    private String executeToolCall(String toolName, JsonNode args) {
        String serviceId = args != null && args.has("service") ? args.get("service").asText() : null;
        
        switch (toolName) {
            case "env_deploy": {
                boolean useBaseline = !args.has("useBaseline") || args.get("useBaseline").asBoolean();
                String version = args.has("version") ? args.get("version").asText() : null;
                boolean dryRun = args.has("dryRun") && args.get("dryRun").asBoolean();
                
                String concurrent = collaborationService.registerAndCheckConcurrent(serviceId, "deploying");
                var lock = collaborationService.checkServiceLock(serviceId);
                
                if (lock.locked()) {
                    return "🔒 **Service Locked**: " + lock.reason();
                }
                
                DeploymentResult result = deployService.deploy(serviceId, useBaseline, version, null, dryRun);
                String response = result.isSuccess() 
                        ? "✅ **Deployment Successful**\n\n" + result.getMessage()
                        : "❌ **Deployment Failed**\n\n" + result.getMessage();
                
                if (!result.getChanges().isEmpty()) {
                    response += "\n\n**Changes:**\n" + String.join("\n", 
                            result.getChanges().stream().map(c -> "- " + c).toList());
                }
                
                return concurrent.isEmpty() ? response : concurrent + "\n\n---\n\n" + response;
            }
            
            case "env_rollback": {
                String snapshotId = args.has("snapshotId") ? args.get("snapshotId").asText() : null;
                DeploymentResult result = deployService.rollback(serviceId, snapshotId);
                return result.isSuccess() 
                        ? "✅ **Rollback Successful**\n\n" + result.getMessage()
                        : "❌ **Rollback Failed**\n\n" + result.getMessage();
            }
            
            case "env_status":
                return deployService.getDeploymentStatus(serviceId);
            
            case "env_doctor_diagnose": {
                collaborationService.registerAndCheckConcurrent(serviceId, "diagnosing");
                HealthResult health = doctorService.diagnose(serviceId);
                return formatHealthResult(health);
            }
            
            case "env_doctor_heal": {
                boolean autoFix = args.has("autoFix") && args.get("autoFix").asBoolean();
                DoctorResult result = doctorService.heal(serviceId, autoFix);
                return formatDoctorResult(result);
            }
            
            case "env_doctor_checkall": {
                Map<String, HealthResult> results = doctorService.diagnoseAll();
                StringBuilder sb = new StringBuilder("# Full Environment Health Check\n\n");
                results.forEach((id, health) -> {
                    String icon = "running".equals(health.getStatus()) ? "🟢" : 
                                 "degraded".equals(health.getStatus()) ? "🟡" : "🔴";
                    sb.append("## ").append(icon).append(" ").append(id).append("\n");
                    sb.append("- Status: ").append(health.getStatus()).append("\n");
                    sb.append("- Issues: ").append(health.getIssues().size()).append("\n\n");
                });
                return sb.toString();
            }
            
            case "env_doc_generate":
                return docService.generateDocumentation(serviceId, true, true, true, true);
            
            case "env_doc_compare":
                return docService.generateComparison();
            
            case "env_audit": {
                int hours = args.has("hours") ? args.get("hours").asInt() : 24;
                return auditService.getAuditReport(serviceId, hours);
            }
            
            case "env_audit_summary": {
                int hours = args.has("hours") ? args.get("hours").asInt() : 24;
                Map<String, Long> summary = auditService.getAuditSummary(hours);
                StringBuilder sb = new StringBuilder("# Audit Summary (Last " + hours + " Hours)\n\n");
                summary.forEach((k, v) -> sb.append("- **").append(k).append(":** ").append(v).append("\n"));
                return sb.toString();
            }
            
            case "env_who":
                return collaborationService.getCollaborationStatus();
            
            case "env_lock_check": {
                var lock = collaborationService.checkServiceLock(serviceId);
                if (lock.locked()) {
                    return "🔒 **Service Locked**\n\n" + lock.reason();
                }
                String concurrent = collaborationService.checkConcurrentUsers(serviceId);
                return concurrent.isEmpty() 
                        ? "🔓 **Service Available**\n\nNo one else is working on " + serviceId
                        : concurrent;
            }
            
            case "env_list": {
                StringBuilder sb = new StringBuilder("# Staging Environment Services\n\n");
                sb.append("| Service | Type | Build Tool | Version | Port |\n");
                sb.append("|---------|------|------------|---------|------|\n");
                serviceConfig.getServices().forEach((id, svc) -> {
                    sb.append("| ").append(svc.getDisplayName())
                      .append(" | ").append(svc.getType())
                      .append(" | ").append(svc.getBuildTool())
                      .append(" | ").append(svc.getBaseline().getVersion())
                      .append(" | ").append(svc.getPort())
                      .append(" |\n");
                });
                return sb.toString();
            }
            
            case "env_info": {
                var svc = serviceConfig.getServices().get(serviceId);
                if (svc == null) return "Service '" + serviceId + "' not found";
                
                StringBuilder sb = new StringBuilder("# " + svc.getDisplayName() + "\n\n");
                sb.append("**ID:** ").append(svc.getId()).append("\n");
                sb.append("**Type:** ").append(svc.getType()).append("\n");
                sb.append("**Build Tool:** ").append(svc.getBuildTool()).append("\n");
                sb.append("**Version:** ").append(svc.getBaseline().getVersion()).append("\n");
                sb.append("**Port:** ").append(svc.getPort()).append("\n");
                sb.append("**Health:** ").append(svc.getHealthEndpoint()).append("\n");
                sb.append("**Codebase:** ").append(svc.getCodebasePath()).append("\n");
                return sb.toString();
            }
            
            case "code_info":
                return codebaseService.getCodebaseInfo(serviceId);
            
            case "code_config": {
                String profile = args.has("profile") ? args.get("profile").asText() : null;
                String config = codebaseService.readConfig(serviceId, profile);
                return "# " + serviceId + " Configuration\n\n```properties\n" + config + "\n```";
            }
            
            case "code_structure":
                return "# " + serviceId + " Structure\n\n```\n" + 
                       codebaseService.getStructure(serviceId) + "\n```";
            
            case "code_build_status":
                return codebaseService.checkBuildStatus(serviceId);
            
            case "code_search": {
                String term = args.get("term").asText();
                List<String> results = codebaseService.searchInService(serviceId, term);
                return "# Search Results for '" + term + "'\n\n" + 
                       String.join("\n", results.stream().map(r -> "- " + r).toList());
            }
            
            case "code_controllers": {
                List<String> controllers = codebaseService.getControllers(serviceId);
                return "# Controllers in " + serviceId + "\n\n" + 
                       String.join("\n", controllers.stream().map(c -> "- " + c).toList());
            }
            
            case "code_endpoints":
                return "# API Endpoints in " + serviceId + "\n\n```java\n" + 
                       codebaseService.getEndpoints(serviceId) + "\n```";
            
            case "code_dependencies":
                return "# Dependencies for " + serviceId + "\n\n```\n" + 
                       codebaseService.getDependencies(serviceId) + "\n```";
            
            case "code_build_command":
                return "# Build Command\n\n```bash\n" + 
                       codebaseService.getBuildCommand(serviceId) + "\n```";
            
            case "code_test_command":
                return "# Test Command\n\n```bash\n" + 
                       codebaseService.getTestCommand(serviceId) + "\n```";
            
            default:
                return "Unknown tool: " + toolName;
        }
    }
    
    private JsonNode handleListResources() {
        ObjectNode result = objectMapper.createObjectNode();
        ArrayNode resources = result.putArray("resources");
        
        serviceConfig.getServices().forEach((id, svc) -> {
            ObjectNode resource = resources.addObject();
            resource.put("uri", "wonksters://service/" + id);
            resource.put("name", svc.getDisplayName());
            resource.put("description", svc.getType() + " service using " + svc.getBuildTool());
            resource.put("mimeType", "application/json");
        });
        
        return result;
    }
    
    private JsonNode handleReadResource(JsonNode params) {
        String uri = params.get("uri").asText();
        String serviceId = uri.replace("wonksters://service/", "");
        
        var svc = serviceConfig.getServices().get(serviceId);
        
        ObjectNode result = objectMapper.createObjectNode();
        ArrayNode contents = result.putArray("contents");
        ObjectNode content = contents.addObject();
        content.put("uri", uri);
        content.put("mimeType", "application/json");
        content.put("text", svc != null ? objectMapper.valueToTree(svc).toString() : "{}");
        
        return result;
    }
    
    private String formatHealthResult(HealthResult health) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Health Diagnosis: ").append(health.getServiceId()).append("\n\n");
        
        String icon = "running".equals(health.getStatus()) ? "🟢" : 
                     "degraded".equals(health.getStatus()) ? "🟡" : "🔴";
        sb.append("**Status:** ").append(icon).append(" ").append(health.getStatus()).append("\n\n");
        
        if (health.getMetrics() != null) {
            sb.append("## Metrics\n");
            sb.append("- CPU: ").append(String.format("%.1f", health.getMetrics().getCpuUsage())).append("%\n");
            sb.append("- Memory: ").append(String.format("%.1f", health.getMetrics().getMemoryUsage())).append("%\n");
            sb.append("- RPS: ").append(health.getMetrics().getRequestsPerSecond()).append("\n\n");
        }
        
        if (health.getIssues().isEmpty()) {
            sb.append("✅ No issues found!");
        } else {
            sb.append("## Issues (").append(health.getIssues().size()).append(")\n\n");
            for (var issue : health.getIssues()) {
                String issueIcon = "critical".equals(issue.getSeverity()) ? "🔴" : 
                                  "warning".equals(issue.getSeverity()) ? "🟡" : "ℹ️";
                sb.append(issueIcon).append(" **").append(issue.getSeverity().toUpperCase()).append("**: ")
                  .append(issue.getMessage()).append("\n");
                if (issue.getSuggestedFix() != null) {
                    sb.append("   → Fix: ").append(issue.getSuggestedFix()).append("\n");
                }
            }
        }
        
        return sb.toString();
    }
    
    private String formatDoctorResult(DoctorResult result) {
        StringBuilder sb = new StringBuilder();
        sb.append("# Healing Report: ").append(result.getServiceId()).append("\n\n");
        
        if (!result.getIssuesFixed().isEmpty()) {
            sb.append("## ✅ Issues Fixed\n");
            result.getIssuesFixed().forEach(i -> sb.append("- ").append(i).append("\n"));
            sb.append("\n");
        }
        
        if (!result.getIssuesPending().isEmpty()) {
            sb.append("## ⏳ Issues Pending\n");
            result.getIssuesPending().forEach(i -> sb.append("- ").append(i).append("\n"));
            sb.append("\n");
        }
        
        if (!result.getRecommendations().isEmpty()) {
            sb.append("## 💡 Recommendations\n");
            result.getRecommendations().forEach(r -> sb.append("- ").append(r).append("\n"));
        }
        
        return sb.toString();
    }
}

