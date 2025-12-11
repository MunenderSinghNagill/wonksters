package com.payu.wonksters.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "active_users", indexes = {
    @Index(name = "idx_active_users_service", columnList = "serviceId")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActiveUser {
    
    @Id
    private String userId;
    
    @Column(nullable = false)
    private String username;
    
    @Column(nullable = false)
    private String serviceId;
    
    @Column(nullable = false)
    private String action;
    
    @Column(nullable = false)
    private LocalDateTime connectedAt;
    
    @Column(nullable = false)
    private LocalDateTime lastActivity;
}

