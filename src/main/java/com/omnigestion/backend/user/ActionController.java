package com.omnigestion.backend.user;

import com.omnigestion.backend.ForbiddenException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/actions")
public class ActionController {

    @Autowired
    private ActionService actionService;

    @Autowired
    private UserService userService;

    private void requireOwner(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        if (userId == null || !userService.isOwner(userId)) {
            throw new ForbiddenException("Solo el Dueño puede gestionar acciones");
        }
    }

    @GetMapping
    public List<ActionDTO> getAllActions(HttpServletRequest request) {
        requireOwner(request);
        return actionService.listActions();
    }

    @PostMapping
    public ActionDTO createAction(@RequestBody ActionDTO dto, HttpServletRequest request) {
        requireOwner(request);
        return actionService.createAction(dto);
    }
}
