package com.wealthledger.portfolio.realizedpnl;

import com.wealthledger.portfolio.realizedpnl.RealizedPnlDtos.AccountRealizedPnlResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Realized P&L", description = "Realized gains/losses from settled sells")
public class RealizedPnlController {

    private final RealizedPnlService realizedPnlService;

    public RealizedPnlController(RealizedPnlService realizedPnlService) {
        this.realizedPnlService = realizedPnlService;
    }

    @GetMapping("/accounts/{accountId}/realized-pnl")
    @Operation(summary = "Realized P&L ledger and total for an account")
    public AccountRealizedPnlResponse getForAccount(@PathVariable Long accountId) {
        return realizedPnlService.getForAccount(accountId);
    }
}
