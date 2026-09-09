package com.omnigestion.backend.user;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/actions")
public class ActionController {

    @Autowired
    private ActionService actionService;

    @GetMapping
    public List<ActionDTO> getAllActions() {
        return actionService.listActions();
    }

    @PostMapping
    public ActionDTO createAction(@RequestBody ActionDTO dto) {
        return actionService.createAction(dto);
    }
}
