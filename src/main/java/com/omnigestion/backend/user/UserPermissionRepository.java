package com.omnigestion.backend.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserPermissionRepository  extends JpaRepository<UserPermission, Long> {
    List<UserPermission> findByUserId(Long userId);
}
