package com.wealthledger.portfolio.position;

import com.wealthledger.portfolio.position.PositionDtos.PositionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Positions", description = "Priced holdings for an account")
public class PositionController {

    private final PositionService positionService;

    public PositionController(PositionService positionService) {
        this.positionService = positionService;
    }

    @GetMapping("/accounts/{accountId}/positions")
    @Operation(summary = "List priced positions for an account")
    public List<PositionResponse> getPositions(@PathVariable Long accountId) {
        return positionService.getPositions(accountId);
    }
}
