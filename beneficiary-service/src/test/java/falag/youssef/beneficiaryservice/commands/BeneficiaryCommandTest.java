package falag.youssef.beneficiaryservice.commands;

import falag.youssef.beneficiaryservice.commands.aggregates.BeneficiaryAggregate;
import falag.youssef.beneficiaryservice.commands.commands.CreateBeneficiaryCommand;
import falag.youssef.beneficiaryservice.commands.controllers.BeneficiaryCommandController;
import falag.youssef.beneficiaryservice.commands.dtos.CreateBeneficiaryRequestDTO;
import falag.youssef.beneficiaryservice.enums.PersonType;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import java.util.concurrent.CompletableFuture;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BeneficiaryCommandTest {

    @Test
    void createDispatchesCommandAndReturnsCreatedId() {
        CommandGateway gateway = mock(CommandGateway.class);
        doReturn(CompletableFuture.completedFuture(null)).when(gateway).send(any(CreateBeneficiaryCommand.class));
        BeneficiaryCommandController controller = new BeneficiaryCommandController(gateway);

        var response = controller.create(new CreateBeneficiaryRequestDTO(
                "Martin", "Sara", "123456789012345678901234", PersonType.PHYSICAL)).join();

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        verify(gateway).send(argThat(command -> command instanceof CreateBeneficiaryCommand c
                && c.nom().equals("Martin") && c.prenom().equals("Sara")
                && c.rib().equals("123456789012345678901234")));
    }

    @Test
    void aggregateRejectsMalformedRibBeforeCreatingEvent() {
        var command = new CreateBeneficiaryCommand(
                "beneficiary-1", "Martin", "Sara", "12345678901234567890123", PersonType.PHYSICAL);

        var error = assertThrows(IllegalArgumentException.class, () -> new BeneficiaryAggregate(command));

        assertTrue(error.getMessage().contains("RIB invalide"));
    }
}
