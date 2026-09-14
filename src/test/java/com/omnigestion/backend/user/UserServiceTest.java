package com.omnigestion.backend.user;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private UserPermissionRepository userPermissionRepository;
    @Mock
    private ActionRepository actionRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void ownerShouldHaveAccessWithoutExplicitPermissions() {
        User owner = new User();
        owner.setId(1L);
        owner.setRole("owner");

        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));

        boolean result = userService.hasPermission(1L, "expense.create");

        assertTrue(result);
    }

    @Test
    void employeeWithoutPermissionShouldBeDenied() {
        User employee = new User();
        employee.setId(2L);
        employee.setRole("employee");

        when(userRepository.findById(2L)).thenReturn(Optional.of(employee));
        when(userPermissionRepository.findByUserId(2L)).thenReturn(new ArrayList<>());

        boolean result = userService.hasPermission(2L, "expense.create");

        assertFalse(result);
    }

}