package com.wealthledger.portfolio.client;

import com.wealthledger.portfolio.audit.AuditService;
import com.wealthledger.portfolio.client.ClientDtos.ClientRequest;
import com.wealthledger.portfolio.domain.Advisor;
import com.wealthledger.portfolio.domain.Client;
import com.wealthledger.portfolio.domain.Role;
import com.wealthledger.portfolio.error.NotFoundException;
import com.wealthledger.portfolio.repository.AdvisorRepository;
import com.wealthledger.portfolio.repository.ClientRepository;
import com.wealthledger.portfolio.security.AccessGuard;
import com.wealthledger.portfolio.security.CurrentUser;
import com.wealthledger.portfolio.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** CRUD operations over {@link Client}, scoped by the caller's role. */
@Service
public class ClientService {

    private final ClientRepository clientRepository;
    private final AdvisorRepository advisorRepository;
    private final AccessGuard accessGuard;
    private final CurrentUser currentUser;
    private final AuditService auditService;

    public ClientService(
            ClientRepository clientRepository,
            AdvisorRepository advisorRepository,
            AccessGuard accessGuard,
            CurrentUser currentUser,
            AuditService auditService) {
        this.clientRepository = clientRepository;
        this.advisorRepository = advisorRepository;
        this.accessGuard = accessGuard;
        this.currentUser = currentUser;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<Client> list(Pageable pageable) {
        UserPrincipal principal = currentUser.require();
        Long scope = accessGuard.advisorScope(principal);
        if (scope == null) {
            return clientRepository.findAll(pageable);
        }
        return clientRepository.findByAdvisorId(scope, pageable);
    }

    @Transactional(readOnly = true)
    public Client get(Long id) {
        Client client = clientRepository.findById(id).orElseThrow(() -> NotFoundException.of("Client", id));
        accessGuard.checkClientAccess(client, currentUser.require());
        return client;
    }

    @Transactional
    public Client create(ClientRequest request) {
        UserPrincipal principal = currentUser.require();
        Long advisorId = request.advisorId();
        if (principal.getRole() == Role.ADVISOR) {
            advisorId = principal.getAdvisorId();
        }
        Advisor advisor = advisorRepository.findById(advisorId)
                .orElseThrow(() -> NotFoundException.of("Advisor", request.advisorId()));
        Client client = clientRepository.save(new Client(request.name(), advisor, request.riskProfile()));
        auditService.record("CREATE", "Client", client.getId());
        return client;
    }

    @Transactional
    public Client update(Long id, ClientRequest request) {
        UserPrincipal principal = currentUser.require();
        Client client = clientRepository.findById(id).orElseThrow(() -> NotFoundException.of("Client", id));
        accessGuard.checkClientAccess(client, principal);
        client.setName(request.name());
        client.setRiskProfile(request.riskProfile());
        if (principal.getRole() == Role.ADMIN) {
            Advisor advisor = advisorRepository.findById(request.advisorId())
                    .orElseThrow(() -> NotFoundException.of("Advisor", request.advisorId()));
            client.setAdvisor(advisor);
        }
        Client saved = clientRepository.save(client);
        auditService.record("UPDATE", "Client", saved.getId());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Client client = clientRepository.findById(id).orElseThrow(() -> NotFoundException.of("Client", id));
        accessGuard.checkClientAccess(client, currentUser.require());
        clientRepository.delete(client);
        auditService.record("DELETE", "Client", id);
    }
}
