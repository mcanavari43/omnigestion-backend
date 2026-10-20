package com.omnigestion.backend.business;

import com.omnigestion.backend.ForbiddenException;
import com.omnigestion.backend.user.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/business-config")
public class BusinessConfigController {

    @Autowired
    private BusinessConfigService businessConfigService;

    @Autowired
    private UserService userService;

    // Any authenticated user: tickets of every role show the business data
    @GetMapping
    public BusinessConfigDTO getConfig() {
        return businessConfigService.getConfig();
    }

    @PutMapping
    public BusinessConfigDTO updateConfig(@RequestBody BusinessConfigDTO dto, HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (userId == null || !userService.isOwner(userId)) {
            throw new ForbiddenException("Solo el Dueño puede modificar los datos del negocio");
        }
        return businessConfigService.updateConfig(dto);
    }

}
