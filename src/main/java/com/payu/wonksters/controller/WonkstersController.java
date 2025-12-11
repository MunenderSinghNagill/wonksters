package com.payu.wonksters.controller;

import com.payu.wonksters.config.ServiceConfig;
import com.payu.wonksters.dto.DeploymentResult;
import com.payu.wonksters.dto.DoctorResult;
import com.payu.wonksters.dto.HealthResult;
import com.payu.wonksters.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class WonkstersController {
    
    private final EnvDeployService deployService;
    private final EnvDoctorService doctorService;
    private final EnvDocService docService;
    private final AuditService auditService;
    private final CollaborationService collaborationService;
    private final CodebaseService codebaseService;
    private final ServiceConfig serviceConfig;
    
    // === Service Management ===
    
    @GetMapping("/services")
    public ResponseEntity<Map<String, ServiceConfig.ServiceDefinition>> listServices() {
        return ResponseEntity.ok(serviceConfig.getServices());
    }
    
    @GetMapping("/services/{serviceId}")
    public ResponseEntity<ServiceConfig.ServiceDefinition> getService(@PathVariable String serviceId) {
        var service = serviceConfig.getServices().get(serviceId);
        if (service == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(service);
    }
    
    // === Deployment ===
    
    @PostMapping("/deploy/{serviceId}")
    public ResponseEntity<DeploymentResult> deploy(
            @PathVariable String serviceId,
            @RequestParam(defaultValue = "true") boolean useBaseline,
            @RequestParam(required = false) String version,
            @RequestParam(defaultValue = "false") boolean dryRun) {
        return ResponseEntity.ok(deployService.deploy(serviceId, useBaseline, version, null, dryRun));
    }
    
    @PostMapping("/rollback/{serviceId}")
    public ResponseEntity<DeploymentResult> rollback(
            @PathVariable String serviceId,
            @RequestParam(required = false) String snapshotId) {
        return ResponseEntity.ok(deployService.rollback(serviceId, snapshotId));
    }
    
    @GetMapping("/status")
    public ResponseEntity<String> getStatus(@RequestParam(required = false) String serviceId) {
        return ResponseEntity.ok(deployService.getDeploymentStatus(serviceId));
    }
    
    // === Doctor ===
    
    @GetMapping("/doctor/diagnose/{serviceId}")
    public ResponseEntity<HealthResult> diagnose(@PathVariable String serviceId) {
        return ResponseEntity.ok(doctorService.diagnose(serviceId));
    }
    
    @PostMapping("/doctor/heal/{serviceId}")
    public ResponseEntity<DoctorResult> heal(
            @PathVariable String serviceId,
            @RequestParam(defaultValue = "false") boolean autoFix) {
        return ResponseEntity.ok(doctorService.heal(serviceId, autoFix));
    }
    
    @GetMapping("/doctor/checkall")
    public ResponseEntity<Map<String, HealthResult>> checkAll() {
        return ResponseEntity.ok(doctorService.diagnoseAll());
    }
    
    // === Documentation ===
    
    @GetMapping("/doc/{serviceId}")
    public ResponseEntity<String> generateDoc(@PathVariable String serviceId) {
        return ResponseEntity.ok(docService.generateDocumentation(serviceId, true, true, true, true));
    }
    
    @GetMapping("/doc/compare")
    public ResponseEntity<String> compareServices() {
        return ResponseEntity.ok(docService.generateComparison());
    }
    
    @GetMapping("/doc/full")
    public ResponseEntity<String> fullDocumentation() {
        return ResponseEntity.ok(docService.generateFullDocumentation());
    }
    
    @GetMapping("/doc/ai/{serviceId}")
    public ResponseEntity<String> generateWithAI(
            @PathVariable String serviceId,
            @RequestParam(defaultValue = "overview") String topic) {
        return ResponseEntity.ok(docService.generateWithAI(serviceId, topic));
    }
    
    // === Audit ===
    
    @GetMapping("/audit")
    public ResponseEntity<String> getAudit(
            @RequestParam(required = false) String serviceId,
            @RequestParam(defaultValue = "24") int hours) {
        return ResponseEntity.ok(auditService.getAuditReport(serviceId, hours));
    }
    
    @GetMapping("/audit/summary")
    public ResponseEntity<Map<String, Long>> getAuditSummary(
            @RequestParam(defaultValue = "24") int hours) {
        return ResponseEntity.ok(auditService.getAuditSummary(hours));
    }
    
    // === Collaboration ===
    
    @GetMapping("/who")
    public ResponseEntity<String> getActiveUsers() {
        return ResponseEntity.ok(collaborationService.getCollaborationStatus());
    }
    
    @GetMapping("/lock/{serviceId}")
    public ResponseEntity<CollaborationService.ServiceLock> checkLock(@PathVariable String serviceId) {
        return ResponseEntity.ok(collaborationService.checkServiceLock(serviceId));
    }
    
    // === Codebase ===
    
    @GetMapping("/code/{serviceId}/info")
    public ResponseEntity<String> getCodeInfo(@PathVariable String serviceId) {
        return ResponseEntity.ok(codebaseService.getCodebaseInfo(serviceId));
    }
    
    @GetMapping("/code/{serviceId}/config")
    public ResponseEntity<String> getConfig(
            @PathVariable String serviceId,
            @RequestParam(required = false) String profile) {
        return ResponseEntity.ok(codebaseService.readConfig(serviceId, profile));
    }
    
    @GetMapping("/code/{serviceId}/structure")
    public ResponseEntity<String> getStructure(@PathVariable String serviceId) {
        return ResponseEntity.ok(codebaseService.getStructure(serviceId));
    }
    
    @GetMapping("/code/{serviceId}/build-status")
    public ResponseEntity<String> getBuildStatus(@PathVariable String serviceId) {
        return ResponseEntity.ok(codebaseService.checkBuildStatus(serviceId));
    }
    
    @GetMapping("/code/{serviceId}/search")
    public ResponseEntity<List<String>> search(
            @PathVariable String serviceId,
            @RequestParam String term) {
        return ResponseEntity.ok(codebaseService.searchInService(serviceId, term));
    }
    
    @GetMapping("/code/{serviceId}/controllers")
    public ResponseEntity<List<String>> getControllers(@PathVariable String serviceId) {
        return ResponseEntity.ok(codebaseService.getControllers(serviceId));
    }
    
    @GetMapping("/code/{serviceId}/endpoints")
    public ResponseEntity<String> getEndpoints(@PathVariable String serviceId) {
        return ResponseEntity.ok(codebaseService.getEndpoints(serviceId));
    }
    
    @GetMapping("/code/{serviceId}/dependencies")
    public ResponseEntity<String> getDependencies(@PathVariable String serviceId) {
        return ResponseEntity.ok(codebaseService.getDependencies(serviceId));
    }
    
    @GetMapping("/code/{serviceId}/build-command")
    public ResponseEntity<String> getBuildCommand(@PathVariable String serviceId) {
        return ResponseEntity.ok(codebaseService.getBuildCommand(serviceId));
    }
    
    @GetMapping("/code/{serviceId}/test-command")
    public ResponseEntity<String> getTestCommand(@PathVariable String serviceId) {
        return ResponseEntity.ok(codebaseService.getTestCommand(serviceId));
    }
}

