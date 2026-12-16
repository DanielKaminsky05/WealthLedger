package com.wealthledger.portfolio.config;

import com.wealthledger.portfolio.domain.AppUser;
import com.wealthledger.portfolio.domain.Role;
import com.wealthledger.portfolio.repository.AdvisorRepository;
import com.wealthledger.portfolio.repository.AppUserRepository;
import com.wealthledger.portfolio.repository.ClientRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds the baseline authentication users once the Flyway-managed advisor/client rows exist.
 * Idempotent: each user is created only when its username is absent.
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final AppUserRepository appUserRepository;
    private final AdvisorRepository advisorRepository;
    private final ClientRepository clientRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            AppUserRepository appUserRepository,
            AdvisorRepository advisorRepository,
            ClientRepository clientRepository,
            PasswordEncoder passwordEncoder) {
        this.appUserRepository = appUserRepository;
        this.advisorRepository = advisorRepository;
        this.clientRepository = clientRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        var advisors = advisorRepository.findAll();
        var clients = clientRepository.findAll();

        Long firstAdvisorId = advisors.isEmpty() ? null : advisors.get(0).getId();
        Long secondAdvisorId = advisors.size() < 2 ? null : advisors.get(1).getId();
        Long firstClientId = clients.isEmpty() ? null : clients.get(0).getId();

        int created = 0;
        created += seed("admin", "admin123", Role.ADMIN, null, null);
        created += seed("advisor1", "advisor123", Role.ADVISOR, firstAdvisorId, null);
        if (secondAdvisorId != null) {
            created += seed("advisor2", "advisor123", Role.ADVISOR, secondAdvisorId, null);
        } else {
            created += seed("advisor2", "advisor123", Role.ADVISOR, null, null);
        }
        created += seed("client1", "client123", Role.CLIENT, null, firstClientId);

        log.info("DataInitializer: created {} auth user(s)", created);
    }

    private int seed(String username, String rawPassword, Role role, Long advisorId, Long clientId) {
        if (appUserRepository.findByUsername(username).isPresent()) {
            return 0;
        }
        AppUser user = new AppUser(username, passwordEncoder.encode(rawPassword), role, advisorId, clientId);
        appUserRepository.save(user);
        log.info("Seeded auth user '{}' (role={}, advisorId={}, clientId={})",
                username, role, advisorId, clientId);
        return 1;
    }
}
