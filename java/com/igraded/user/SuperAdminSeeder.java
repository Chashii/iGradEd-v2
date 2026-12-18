package com.igraded.user;

import java.security.SecureRandom;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class SuperAdminSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SuperAdminSeeder.class);
    private static final String ALPHABET = "abcdefghjkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final UserRepository users;
    private final UserService userService;
    private final String email;
    private final String configuredPassword;
    private final String resetPassword;

    public SuperAdminSeeder(UserRepository users,
                            UserService userService,
                            @Value("${igraded.superadmin.email}") String email,
                            @Value("${igraded.superadmin.password:}") String configuredPassword,
                            @Value("${igraded.superadmin.reset-password:}") String resetPassword) {
        this.users = users;
        this.userService = userService;
        this.email = email;
        this.configuredPassword = configuredPassword;
        this.resetPassword = resetPassword;
    }

    @Override
    public void run(String... args) {
        java.util.List<AppUser> existing = users.findByRoleOrderByFullNameAsc(Role.SUPER_ADMIN);
        if (!existing.isEmpty()) {
            AppUser admin = existing.get(0);
            if (resetPassword != null && !resetPassword.isBlank()) {
                // Recovery for a lost password. Whoever can start the app with this variable controls the server anyway.
                try {
                    userService.resetPassword(admin.getId(), resetPassword);
                    log.warn("Password changed for Super Admin {}. Now remove IGRADED_SUPERADMIN_RESET_PASSWORD "
                            + "from your environment, or it will be applied again at every start.", admin.getEmail());
                } catch (IllegalArgumentException e) {
                    log.error("Super Admin password was NOT changed: {}", e.getMessage());
                }
            } else {
                log.info("Super Admin account exists: {} (its password is only shown when it is first created; "
                        + "to set a new one, start once with IGRADED_SUPERADMIN_RESET_PASSWORD)", admin.getEmail());
            }
            return;
        }
        if (userService.emailTaken(email)) {
            log.warn("No Super Admin exists, but {} is already registered as another account. "
                    + "Set IGRADED_SUPERADMIN_EMAIL to a different address and restart.", email);
            return;
        }

        boolean generated = configuredPassword == null || configuredPassword.isBlank();
        String password = generated ? randomPassword() : configuredPassword;
        userService.create("Super Admin", email, password, Role.SUPER_ADMIN);

        if (generated) {
            log.warn("""

                    ============================================================
                     First Super Admin created. Save this now, it is shown once.
                       Email:    {}
                       Password: {}
                    ============================================================
                    """, email, password);
        } else {
            log.info("First Super Admin created: {}", email);
        }
    }

    private static String randomPassword() {
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 16; i++) {
            sb.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
