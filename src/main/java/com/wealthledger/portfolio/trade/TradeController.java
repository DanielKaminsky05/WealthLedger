package com.wealthledger.portfolio.trade;

import com.wealthledger.portfolio.common.PageResponse;
import com.wealthledger.portfolio.trade.TradeDtos.TradeRequest;
import com.wealthledger.portfolio.trade.TradeDtos.TradeResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Trades", description = "Place and settle trades on an account")
public class TradeController {

    private final TradeService tradeService;

    public TradeController(TradeService tradeService) {
        this.tradeService = tradeService;
    }

    @PostMapping("/accounts/{accountId}/trades")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Place a trade on an account")
    public TradeResponse place(@PathVariable Long accountId, @Valid @RequestBody TradeRequest request) {
        return TradeResponse.from(tradeService.placeTrade(accountId, request));
    }

    @PostMapping("/trades/{id}/settle")
    @Operation(summary = "Settle a pending trade")
    public TradeResponse settle(@PathVariable Long id) {
        return TradeResponse.from(tradeService.settle(id));
    }

    @GetMapping("/trades/{id}")
    @Operation(summary = "Get a trade by id")
    public TradeResponse get(@PathVariable Long id) {
        return TradeResponse.from(tradeService.get(id));
    }

    @GetMapping("/accounts/{accountId}/trades")
    @Operation(summary = "List trades for an account")
    public PageResponse<TradeResponse> listByAccount(@PathVariable Long accountId, Pageable pageable) {
        return PageResponse.from(tradeService.listByAccount(accountId, pageable), TradeResponse::from);
    }
}
