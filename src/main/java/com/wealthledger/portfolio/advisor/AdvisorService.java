package com.wealthledger.portfolio.advisor;

import com.wealthledger.portfolio.advisor.AdvisorDtos.AdvisorRequest;
import com.wealthledger.portfolio.audit.AuditService;
import com.wealthledger.portfolio.domain.Advisor;
import com.wealthledger.portfolio.error.ConflictException;
import com.wealthledger.portfolio.error.NotFoundException;
import com.wealthledger.portfolio.repository.AdvisorRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** CRUD operations over {@link Advisor}, with audit logging on every write. */
@Service
public class AdvisorService {

    private final AdvisorRepository advisorRepository;
    private final AuditService auditService;

    public AdvisorService(AdvisorRepository advisorRepository, AuditService auditService) {
        this.advisorRepository = advisorRepository;
        this.auditService = auditService;
    }

    @Transactional
    public Advisor create(AdvisorRequest request) {
        if (advisorRepository.existsByEmail(request.email())) {
            throw new ConflictException("Advisor email already in use: " + request.email());
        }
        Advisor advisor = advisorRepository.save(new Advisor(request.name(), request.email()));
        auditService.record("CREATE", "Advisor", advisor.getId());
        return advisor;
    }

    @Transactional(readOnly = true)
    public Page<Advisor> list(Pageable pageable) {
        return advisorRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Advisor get(Long id) {
        return advisorRepository.findById(id).orElseThrow(() -> NotFoundException.of("Advisor", id));
    }

    @Transactional
    public Advisor update(Long id, AdvisorRequest request) {
        Advisor advisor = get(id);
        if (!advisor.getEmail().equals(request.email()) && advisorRepository.existsByEmail(request.email())) {
            throw new ConflictException("Advisor email already in use: " + request.email());
        }
        advisor.setName(request.name());
        advisor.setEmail(request.email());
        Advisor saved = advisorRepository.save(advisor);
        auditService.record("UPDATE", "Advisor", saved.getId());
        return saved;
    }

    @Transactional
    public void delete(Long id) {
        Advisor advisor = get(id);
        advisorRepository.delete(advisor);
        auditService.record("DELETE", "Advisor", id);
    }
}
