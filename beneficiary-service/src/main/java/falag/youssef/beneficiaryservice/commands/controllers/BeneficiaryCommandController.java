package falag.youssef.beneficiaryservice.commands.controllers;

import falag.youssef.beneficiaryservice.commands.commands.CreateBeneficiaryCommand;
import falag.youssef.beneficiaryservice.commands.dtos.CreateBeneficiaryRequestDTO;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/beneficiaries/commands")
public class BeneficiaryCommandController {
    private final CommandGateway commandGateway;
    public BeneficiaryCommandController(CommandGateway commandGateway) { this.commandGateway = commandGateway; }

    @PostMapping("/create")
    public CompletableFuture<ResponseEntity<String>> create(@RequestBody CreateBeneficiaryRequestDTO request) {
        String id = UUID.randomUUID().toString();
        return commandGateway.send(new CreateBeneficiaryCommand(id, request.nom(), request.prenom(), request.rib(), request.typePersonne()))
                .thenApply(ignored -> ResponseEntity.status(HttpStatus.CREATED).body(id))
                .exceptionally(error -> ResponseEntity.badRequest().body(rootMessage(error)));
    }
    private String rootMessage(Throwable error) { Throwable cause = error; while (cause.getCause() != null) cause = cause.getCause(); return cause.getMessage(); }
}
