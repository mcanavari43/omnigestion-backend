package com.omnigestion.backend.user;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ModuleConfigRepository extends JpaRepository<ModuleConfig, Long> {

    Optional<ModuleConfig> findByModuleCode(String moduleCode);

}