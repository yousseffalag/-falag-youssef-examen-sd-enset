package falag.youssef.transferservice.commands.controllers;
import falag.youssef.transferservice.commands.commands.*;
import falag.youssef.transferservice.commands.dtos.*;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
@RestController @RequestMapping("/api/transfers/commands") public class TransferCommandController {
 private final CommandGateway gateway; public TransferCommandController(CommandGateway gateway){this.gateway=gateway;}
 @PostMapping("/create") public CompletableFuture<ResponseEntity<String>> create(@RequestBody CreateTransferRequestDTO d){String id=UUID.randomUUID().toString();var c=new CreateTransferCommand(id,d.beneficiaryId(),d.ribCompteDebite(),d.montant(),d.description(),d.date()==null?LocalDate.now():d.date(),d.type());return gateway.send(c).thenApply(v->ResponseEntity.status(HttpStatus.CREATED).body(id)).exceptionally(e->ResponseEntity.badRequest().body(message(e)));}
 @PutMapping("/{id}/status") public CompletableFuture<ResponseEntity<String>> status(@PathVariable String id,@RequestBody UpdateTransferStatusRequestDTO d){return gateway.send(new UpdateTransferStatusCommand(id,d.status())).thenApply(v->ResponseEntity.ok("Statut mis a jour")).exceptionally(e->ResponseEntity.badRequest().body(message(e)));}
 private String message(Throwable e){Throwable c=e;while(c.getCause()!=null)c=c.getCause();return c.getMessage();}
}
