package falag.youssef.beneficiaryservice.query;

import falag.youssef.beneficiaryservice.commands.events.BeneficiaryCreatedEvent;
import falag.youssef.beneficiaryservice.enums.PersonType;
import falag.youssef.beneficiaryservice.query.controllers.BeneficiaryQueryController;
import falag.youssef.beneficiaryservice.query.entities.Beneficiary;
import falag.youssef.beneficiaryservice.query.handlers.BeneficiaryEventHandler;
import falag.youssef.beneficiaryservice.query.repositories.BeneficiaryRepository;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BeneficiaryQueryTest {

    @Test
    void eventProjectionPersistsBeneficiaryReadModel() {
        BeneficiaryRepository repository = mock(BeneficiaryRepository.class);
        BeneficiaryEventHandler handler = new BeneficiaryEventHandler(repository);
        var event = new BeneficiaryCreatedEvent(
                "beneficiary-1", "Martin", "Sara", "123456789012345678901234", PersonType.PHYSICAL);

        handler.on(event);

        var captor = org.mockito.ArgumentCaptor.forClass(Beneficiary.class);
        verify(repository).save(captor.capture());
        assertEquals("beneficiary-1", captor.getValue().getBeneficiaryId());
        assertEquals("Martin", captor.getValue().getNom());
        assertEquals("Sara", captor.getValue().getPrenom());
        assertEquals(PersonType.PHYSICAL, captor.getValue().getTypePersonne());
    }

    @Test
    void queryControllerReturnsBeneficiaryById() {
        BeneficiaryRepository repository = mock(BeneficiaryRepository.class);
        Beneficiary beneficiary = new Beneficiary();
        beneficiary.setBeneficiaryId("beneficiary-1");
        when(repository.findByBeneficiaryId("beneficiary-1")).thenReturn(Optional.of(beneficiary));

        var response = new BeneficiaryQueryController(repository).byId("beneficiary-1");

        assertSame(beneficiary, response.getBody());
        assertTrue(response.getStatusCode().is2xxSuccessful());
    }
}
