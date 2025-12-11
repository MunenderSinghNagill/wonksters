package com.payu.wonksters.service;

import com.payu.wonksters.config.ServiceConfig;
import com.payu.wonksters.model.ActiveUser;
import com.payu.wonksters.repository.ActiveUserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class CollaborationService {
    
    private final ActiveUserRepository activeUserRepository;
    private final ServiceConfig serviceConfig;
    private final SimpMessagingTemplate messagingTemplate;
    
    private String getCurrentUserId() {
        return System.getProperty("user.name", "cursor-user") + "-" + 
               ProcessHandle.current().pid();
    }
    
    private String getCurrentUsername() {
        return System.getProperty("user.name", "Unknown");
    }
    
    public String registerAndCheckConcurrent(String serviceId, String action) {
        String userId = getCurrentUserId();
        String username = getCurrentUsername();
        
        // Register current user's activity
        ActiveUser user = ActiveUser.builder()
                .userId(userId)
                .username(username)
                .serviceId(serviceId)
                .action(action)
                .connectedAt(LocalDateTime.now())
                .lastActivity(LocalDateTime.now())
                .build();
        activeUserRepository.save(user);
        
        // Notify others via WebSocket
        messagingTemplate.convertAndSend("/topic/activity/" + serviceId, 
                username + " started " + action + " on " + serviceId);
        
        // Check for other users
        List<ActiveUser> others = activeUserRepository.findByServiceIdAndUserIdNot(serviceId, userId);
        
        if (others.isEmpty()) {
            return "";
        }
        
        var svcConfig = serviceConfig.getServices().get(serviceId);
        String serviceName = svcConfig != null ? svcConfig.getDisplayName() : serviceId;
        
        if (others.size() == 1) {
            ActiveUser other = others.get(0);
            return "⚠️ **Concurrent User Alert**: " + other.getUsername() + 
                   " is also working on " + serviceName + " (" + other.getAction() + ")";
        }
        
        String userList = others.stream()
                .map(u -> u.getUsername() + " (" + u.getAction() + ")")
                .collect(Collectors.joining(", "));
        return "⚠️ **Concurrent Users Alert**: " + others.size() + 
               " users are working on " + serviceName + ": " + userList;
    }
    
    public void unregister() {
        activeUserRepository.deleteById(getCurrentUserId());
    }
    
    public String getCollaborationStatus() {
        // Clean stale users first
        cleanStaleUsers();
        
        List<ActiveUser> allUsers = activeUserRepository.findAll();
        
        if (allUsers.isEmpty()) {
            return "No active users in the environment.";
        }
        
        StringBuilder status = new StringBuilder();
        status.append("# Active Users in Staging Environment\n\n");
        status.append("Total Active: ").append(allUsers.size()).append("\n\n");
        
        // Group by service
        var grouped = allUsers.stream()
                .collect(Collectors.groupingBy(ActiveUser::getServiceId));
        
        for (var entry : grouped.entrySet()) {
            String serviceId = entry.getKey();
            var svcConfig = serviceConfig.getServices().get(serviceId);
            String displayName = svcConfig != null ? svcConfig.getDisplayName() : serviceId;
            
            status.append("## ").append(displayName).append("\n");
            
            for (ActiveUser user : entry.getValue()) {
                String isMe = user.getUserId().equals(getCurrentUserId()) ? " (you)" : "";
                String lastActive = getRelativeTime(user.getLastActivity());
                status.append("- **").append(user.getUsername()).append("**")
                      .append(isMe).append(": ").append(user.getAction())
                      .append(" (active ").append(lastActive).append(")\n");
            }
            
            if (entry.getValue().size() > 1) {
                status.append("\n⚠️ Multiple users on this service - coordinate changes!\n");
            }
            
            status.append("\n");
        }
        
        return status.toString();
    }
    
    public record ServiceLock(boolean locked, String lockedBy, String reason) {}
    
    public ServiceLock checkServiceLock(String serviceId) {
        List<ActiveUser> activeUsers = activeUserRepository.findByServiceIdAndUserIdNot(
                serviceId, getCurrentUserId());
        
        // Check if anyone is deploying
        var deploying = activeUsers.stream()
                .filter(u -> u.getAction().toLowerCase().contains("deploy") || 
                            u.getAction().toLowerCase().contains("rollback"))
                .findFirst();
        
        if (deploying.isPresent()) {
            ActiveUser user = deploying.get();
            return new ServiceLock(true, user.getUsername(), 
                    user.getUsername() + " is currently performing: " + user.getAction());
        }
        
        return new ServiceLock(false, null, null);
    }
    
    public String checkConcurrentUsers(String serviceId) {
        List<ActiveUser> others = activeUserRepository.findByServiceIdAndUserIdNot(
                serviceId, getCurrentUserId());
        
        if (others.isEmpty()) {
            return "";
        }
        
        var svcConfig = serviceConfig.getServices().get(serviceId);
        String serviceName = svcConfig != null ? svcConfig.getDisplayName() : serviceId;
        
        String userList = others.stream()
                .map(u -> u.getUsername() + " (" + u.getAction() + ")")
                .collect(Collectors.joining(", "));
        
        return "⚠️ **Concurrent User Alert**: Users working on " + serviceName + ": " + userList;
    }
    
    @Scheduled(fixedRate = 60000) // Every minute
    public void cleanStaleUsers() {
        LocalDateTime staleTime = LocalDateTime.now().minusMinutes(5);
        activeUserRepository.deleteStaleUsers(staleTime);
    }
    
    private String getRelativeTime(LocalDateTime dateTime) {
        long seconds = ChronoUnit.SECONDS.between(dateTime, LocalDateTime.now());
        
        if (seconds < 60) return "just now";
        if (seconds < 120) return "1 minute ago";
        if (seconds < 3600) return (seconds / 60) + " minutes ago";
        if (seconds < 7200) return "1 hour ago";
        return (seconds / 3600) + " hours ago";
    }
}

