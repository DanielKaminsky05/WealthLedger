package com.wealthledger.portfolio.securities;

import com.wealthledger.portfolio.audit.AuditService;
import com.wealthledger.portfolio.domain.Security;
import com.wealthledger.portfolio.error.ConflictException;
import com.wealthledger.portfolio.error.NotFoundException;
import com.wealthledger.portfolio.repository.SecurityRepository;
import com.wealthledger.portfolio.securities.SecurityDtos.SecurityRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** CRUD operations over {@link Security} (keyed by symbol), with audit logging on every write. */
@Service
public class SecurityService {

    private final SecurityRepository securityRepository;
    private final AuditService auditService;

    public SecurityService(SecurityRepository securityRepository, AuditService auditService) {
        this.securityRepository = securityRepository;
        this.auditService = auditService;
    }

    @Transactional
    public Security create(SecurityRequest request) {
        if (securityRepository.existsById(request.symbol())) {
            throw new ConflictException("Security already exists: " + request.symbol());
        }
        Security security = securityRepository.save(new Security(
                request.symbol(),
                request.name(),
                request.assetClass(),
                request.lastPrice(),
                request.priceDate()));
        auditService.record("CREATE", "Security", security.getSymbol());
        return security;
    }

    @Transactional(readOnly = true)
    public Page<Security> list(Pageable pageable) {
        return securityRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Security get(String symbol) {
        return securityRepository.findById(symbol).orElseThrow(() -> NotFoundException.of("Security", symbol));
    }

    @Transactional
    public Security update(String symbol, SecurityRequest request) {
        Security security = get(symbol);
        security.setName(request.name());
        security.setAssetClass(request.assetClass());
        security.setLastPrice(request.lastPrice());
        security.setPriceDate(request.priceDate());
        Security saved = securityRepository.save(security);
        auditService.record("UPDATE", "Security", saved.getSymbol());
        return saved;
    }

    @Transactional
    public void delete(String symbol) {
        Security security = get(symbol);
        securityRepository.delete(security);
        auditService.record("DELETE", "Security", symbol);
    }
}
