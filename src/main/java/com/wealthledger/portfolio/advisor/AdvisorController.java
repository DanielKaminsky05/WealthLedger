package com.wealthledger.portfolio.advisor;

import com.wealthledger.portfolio.advisor.AdvisorDtos.AdvisorRequest;
import com.wealthledger.portfolio.advisor.AdvisorDtos.AdvisorResponse;
import com.wealthledger.portfolio.common.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/advisors")
@Tag(name = "Advisors", description = "Manage advisors (ADMIN only)")
public class AdvisorController {

    private final AdvisorService advisorService;

    public AdvisorController(AdvisorService advisorService) {
        this.advisorService = advisorService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an advisor")
    public ResponseEntity<AdvisorResponse> create(@Valid @RequestBody AdvisorRequest request) {
        AdvisorResponse body = AdvisorResponse.from(advisorService.create(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @GetMapping
    @Operation(summary = "List advisors")
    public PageResponse<AdvisorResponse> list(Pageable pageable) {
        return PageResponse.from(advisorService.list(pageable), AdvisorResponse::from);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an advisor by id")
    public AdvisorResponse get(@PathVariable Long id) {
        return AdvisorResponse.from(advisorService.get(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an advisor")
    public AdvisorResponse update(@PathVariable Long id, @Valid @RequestBody AdvisorRequest request) {
        return AdvisorResponse.from(advisorService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an advisor")
    public void delete(@PathVariable Long id) {
        advisorService.delete(id);
    }
}
