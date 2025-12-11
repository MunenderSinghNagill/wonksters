package com.payu.wonksters.repository;

import com.payu.wonksters.model.ActiveUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ActiveUserRepository extends JpaRepository<ActiveUser, String> {
    
    List<ActiveUser> findByServiceId(String serviceId);
    
    List<ActiveUser> findByServiceIdAndUserIdNot(String serviceId, String userId);
    
    @Modifying
    @Transactional
    @Query("DELETE FROM ActiveUser a WHERE a.lastActivity < :staleTime")
    void deleteStaleUsers(LocalDateTime staleTime);
    
    @Query("SELECT a FROM ActiveUser a WHERE a.serviceId = :serviceId AND a.action LIKE %:action%")
    List<ActiveUser> findByServiceIdAndActionContaining(String serviceId, String action);
}

