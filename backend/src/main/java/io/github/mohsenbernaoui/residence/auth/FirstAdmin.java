package io.github.mohsenbernaoui.residence.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Administrators cannot sign up. The first one comes from the environment. */
@Component
class FirstAdmin implements ApplicationRunner {

    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final String email;
    private final String password;

    FirstAdmin(AccountRepository accounts, PasswordEncoder passwords,
            @Value("${residence.admin.email}") String email, @Value("${residence.admin.password}") String password) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!email.isBlank() && !password.isBlank() && accounts.findByEmail(email).isEmpty()) {
            accounts.save(new Account(email, passwords.encode(password), "Site", "Admin", Role.ADMIN));
        }
    }
}
