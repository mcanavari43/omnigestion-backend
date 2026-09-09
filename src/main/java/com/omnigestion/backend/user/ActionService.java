package com.omnigestion.backend.user;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ActionService {

    @Autowired
    private ActionRepository actionRepository;

    public List<ActionDTO> listActions() {
        return actionRepository.findAll().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public ActionDTO createAction(ActionDTO dto) {
        Action action = new Action();
        action.setCode(dto.getCode());
        action.setCode(dto.getCode());
        action.setModule(dto.getModule());
        action.setDescription(dto.getDescription());

        Action saved = actionRepository.save(action);
        return toDTO(saved);
    }

    public ActionDTO toDTO(Action action) {
        ActionDTO dto = new ActionDTO();
        dto.setId(action.getId());
        dto.setCode(action.getCode());
        dto.setModule(action.getModule());
        dto.setDescription(action.getDescription());
        return dto;
    }
}
