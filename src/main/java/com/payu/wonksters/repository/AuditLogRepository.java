package com.payu.wonksters.repository;

import com.payu.wonksters.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, String> {
    
    List<AuditLog> findByTimestampAfterOrderByTimestampDesc(LocalDateTime timestamp);
    
    List<AuditLog> findByServiceIdAndTimestampAfterOrderByTimestampDesc(String serviceId, LocalDateTime timestamp);
    
    List<AuditLog> findByServiceIdOrderByTimestampDesc(String serviceId);
    
    @Query("SELECT COUNT(a) FROM AuditLog a WHERE a.timestamp >= :since AND a.action = :action")
    long countByActionSince(String action, LocalDateTime since);
    
    @Query("SELECT COUNT(a) FROM AuditLog a WHERE a.timestamp >= :since")
    long countSince(LocalDateTime since);
}

