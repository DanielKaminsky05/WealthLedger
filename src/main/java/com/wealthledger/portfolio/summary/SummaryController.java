package com.wealthledger.portfolio.summary;

import com.wealthledger.portfolio.summary.SummaryDtos.ClientSummaryResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Summary", description = "Client-level allocation and drift summary")
public class SummaryController {

    private final SummaryService summaryService;

    public SummaryController(SummaryService summaryService) {
        this.summaryService = summaryService;
    }

    @GetMapping("/clients/{clientId}/summary")
    @Operation(summary = "Get a client's allocation summary and drift against targets")
    public ClientSummaryResponse getSummary(@PathVariable Long clientId) {
        return summaryService.getSummary(clientId);
    }
}
