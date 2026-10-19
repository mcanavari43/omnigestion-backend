package com.omnigestion.backend;

import com.omnigestion.backend.user.Action;
import com.omnigestion.backend.user.ActionRepository;
import com.omnigestion.backend.user.User;
import com.omnigestion.backend.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    @Autowired
    private ActionRepository actionRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${app.owner.name:Juan Perez}")
    private String ownerName;

    @Value("${app.owner.username:juan.perez}")
    private String ownerUsername;

    @Value("${app.owner.password:1234}")
    private String ownerPassword;

    @Override
    public void run(String... args) {
        loadDefaultActions();
        ensureOwnerExists();
    }

    private void loadDefaultActions() {
        Set<String> existing = actionRepository.findAll().stream()
                .map(Action::getCode)
                .collect(Collectors.toSet());

        List<String[]> defaults = List.of(
                new String[]{"product.view", "Productos", "Ver productos y stock"},
                new String[]{"stock.adjust", "Productos", "Ajustar stock"},
                new String[]{"product.edit", "Productos", "Crear, editar y eliminar productos"},
                new String[]{"sale.create", "POS", "Registrar venta"},
                new String[]{"sale.cancel", "POS", "Cancelar venta"},
                new String[]{"sale.view", "POS", "Ver historial de ventas"},
                new String[]{"pending_order.manage", "POS", "Ver y marcar pedidos pendientes"},
                new String[]{"expense.view", "Gastos", "Ver gastos"},
                new String[]{"expense.create", "Gastos", "Registrar gasto"}
        );

        for (String[] d : defaults) {
            if (!existing.contains(d[0])) {
                Action action = new Action();
                action.setCode(d[0]);
                action.setModule(d[1]);
                action.setDescription(d[2]);
                actionRepository.save(action);
            }
        }
    }

    private void ensureOwnerExists() {
        boolean hasOwner = userRepository.findAll().stream()
                .anyMatch(u -> "owner".equals(u.getRole())
                        && Boolean.TRUE.equals(u.getActive())
                        && !Boolean.TRUE.equals(u.getDeleted()));
        if (hasOwner) {
            log.info("Owner already present, skipping owner initialization");
            return;
        }

        Optional<User> existing = userRepository.findByUsername(ownerUsername);
        if (existing.isPresent()) {
            // Keep the existing password: legacy plain-text passwords are migrated on login
            User user = existing.get();
            user.setRole("owner");
            user.setActive(true);
            user.setDeleted(false);
            user.setDeletionReason(null);
            userRepository.save(user);
            log.info("No usable owner found, promoted and reactivated existing user '{}'", ownerUsername);
            return;
        }

        User created = new User();
        created.setName(ownerName);
        created.setUsername(ownerUsername);
        created.setPasswordHash(passwordEncoder.encode(ownerPassword));
        created.setRole("owner");
        created.setActive(true);
        created.setDeleted(false);
        userRepository.save(created);
        log.info("No usable owner found, created owner '{}'", ownerUsername);
    }
}