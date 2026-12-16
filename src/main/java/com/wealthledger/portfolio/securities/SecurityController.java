package com.wealthledger.portfolio.securities;

import com.wealthledger.portfolio.common.PageResponse;
import com.wealthledger.portfolio.securities.SecurityDtos.SecurityRequest;
import com.wealthledger.portfolio.securities.SecurityDtos.SecurityResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/securities")
@Tag(name = "Securities", description = "Manage the tradable securities master")
public class SecurityController {

    private final SecurityService securityService;

    public SecurityController(SecurityService securityService) {
        this.securityService = securityService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a new security")
    public SecurityResponse create(@Valid @RequestBody SecurityRequest request) {
        return SecurityResponse.from(securityService.create(request));
    }

    @GetMapping
    @Operation(summary = "List securities")
    public PageResponse<SecurityResponse> list(Pageable pageable) {
        return PageResponse.from(securityService.list(pageable), SecurityResponse::from);
    }

    @GetMapping("/{symbol}")
    @Operation(summary = "Get a security by symbol")
    public SecurityResponse get(@PathVariable String symbol) {
        return SecurityResponse.from(securityService.get(symbol));
    }

    @PutMapping("/{symbol}")
    @Operation(summary = "Update a security")
    public SecurityResponse update(@PathVariable String symbol, @Valid @RequestBody SecurityRequest request) {
        return SecurityResponse.from(securityService.update(symbol, request));
    }

    @DeleteMapping("/{symbol}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a security")
    public void delete(@PathVariable String symbol) {
        securityService.delete(symbol);
    }
}
