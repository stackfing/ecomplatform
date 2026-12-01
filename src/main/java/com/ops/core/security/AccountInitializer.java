package com.ops.core.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AccountInitializer implements ApplicationRunner {
    private final UserAccountRepository repository;
    private final PasswordEncoder encoder;
    private final String username;
    private final String password;

    public AccountInitializer(UserAccountRepository repository, PasswordEncoder encoder,
                              @Value("${app.admin.username}") String username,
                              @Value("${app.admin.password}") String password) {
        this.repository = repository;
        this.encoder = encoder;
        this.username = username;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) return;
        if (password == null || password.isBlank()) {
            throw new IllegalStateException("ADMIN_PASSWORD must be set before the first startup");
        }
        UserAccount account = new UserAccount();
        account.setUsername(username);
        account.setPasswordHash(encoder.encode(password));
        account.setRole("ADMIN");
        repository.save(account);
    }
}
