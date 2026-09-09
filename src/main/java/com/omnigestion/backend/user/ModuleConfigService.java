package com.omnigestion.backend.user;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ModuleConfigService {

    @Autowired
    private ModuleConfigRepository moduleConfigRepository;

    public List<ModuleConfig> listModules() {
        return moduleConfigRepository.findAll();
    }

    public ModuleConfig toggleModule(String moduleCode, boolean enabled) {
        ModuleConfig config = moduleConfigRepository.findByModuleCode(moduleCode)
                .orElseGet(() -> {
                    ModuleConfig newConfig = new ModuleConfig();
                    newConfig.setModuleCode(moduleCode);
                    return newConfig;
                });

        config.setEnabled(enabled);
        return moduleConfigRepository.save(config);
    }

}