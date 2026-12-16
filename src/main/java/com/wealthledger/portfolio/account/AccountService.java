package com.wealthledger.portfolio.account;

import com.wealthledger.portfolio.account.AccountDtos.AccountRequest;
import com.wealthledger.portfolio.audit.AuditService;
import com.wealthledger.portfolio.domain.Account;
import com.wealthledger.portfolio.domain.Client;
import com.wealthledger.portfolio.domain.Role;
import com.wealthledger.portfolio.error.NotFoundException;
import com.wealthledger.portfolio.repository.AccountRepository;
import com.wealthledger.portfolio.repository.ClientRepository;
import com.wealthledger.portfolio.security.AccessGuard;
import com.wealthledger.portfolio.security.CurrentUser;
import com.wealthledger.portfolio.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** CRUD operations over {@link Account}, scoped by role and audit-logged on every write. */
@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final ClientRepository clientRepository;
    private final AccessGuard accessGuard;
    private final CurrentUser currentUser;
    private final AuditService auditService;

    public AccountService(
            AccountRepository accountRepository,
            ClientRepository clientRepository,
            AccessGuard accessGuard,
            CurrentUser currentUser,
            AuditService auditService) {
        this.accountRepository = accountRepository;
        this.clientRepository = clientRepository;
        this.accessGuard = accessGuard;
        this.currentUser = currentUser;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public Page<Account> list(Pageable pageable) {
        UserPrincipal p = currentUser.require();
        return switch (p.getRole()) {
            case ADMIN -> accountRepository.findAll(pageable);
            case ADVISOR -> accountRepository.findByClientAdvisorId(p.getAdvisorId(), pageable);
            case CLIENT -> accountRepository.findByClientId(p.getClientId(), pageable);
        };
    }

    @Transactional(readOnly = true)
    public Account get(Long id) {
        UserPrincipal p = currentUser.require();
        Account account = accountRepository.findById(id).orElseThrow(() -> NotFoundException.of("Account", id));
        accessGuard.checkAccountAccess(account, p);
        return account;
    }

    @Transactional
    public Account create(AccountRequest request) {
        UserPrincipal p = currentUser.require();
        Client client = clientRepository.findById(request.clientId())
                .orElseThrow(() -> NotFoundException.of("Client", request.clientId()));
        if (p.getRole() == Role.ADVISOR) {
            accessGuard.checkClientAccess(client, p);
        }
        Account account = accountRepository.save(new Account(client, request.type(), request.cashBalance()));
        auditService.record("CREATE", "Account", account.getId());
        return account;
    }

    @Transactional
    public Account update(Long id, AccountRequest request) {
        Account account = get(id);
        account.setType(request.type());
        account.setCashBalance(request.cashBalance());
        Account saved = accountRepository.save(account);
        auditService.record("UPDATE", "Account", saved.getId());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Account account = get(id);
        accountRepository.delete(account);
        auditService.record("DELETE", "Account", id);
    }
}
