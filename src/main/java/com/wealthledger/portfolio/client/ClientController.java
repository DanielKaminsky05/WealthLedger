package com.wealthledger.portfolio.client;

import com.wealthledger.portfolio.client.ClientDtos.ClientRequest;
import com.wealthledger.portfolio.client.ClientDtos.ClientResponse;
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
@RequestMapping("/clients")
@Tag(name = "Clients", description = "Manage clients, scoped by caller role")
public class ClientController {

    private final ClientService clientService;

    public ClientController(ClientService clientService) {
        this.clientService = clientService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create a client")
    public ResponseEntity<ClientResponse> create(@Valid @RequestBody ClientRequest request) {
        ClientResponse body = ClientResponse.from(clientService.create(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @GetMapping
    @Operation(summary = "List clients")
    public PageResponse<ClientResponse> list(Pageable pageable) {
        return PageResponse.from(clientService.list(pageable), ClientResponse::from);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a client by id")
    public ClientResponse get(@PathVariable Long id) {
        return ClientResponse.from(clientService.get(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a client")
    public ClientResponse update(@PathVariable Long id, @Valid @RequestBody ClientRequest request) {
        return ClientResponse.from(clientService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a client")
    public void delete(@PathVariable Long id) {
        clientService.delete(id);
    }
}
