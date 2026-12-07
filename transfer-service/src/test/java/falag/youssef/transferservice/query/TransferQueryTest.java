package falag.youssef.transferservice.query;

import falag.youssef.transferservice.commands.events.TransferCreatedEvent;
import falag.youssef.transferservice.commands.events.TransferStatusUpdatedEvent;
import falag.youssef.transferservice.enums.TransferStatus;
import falag.youssef.transferservice.enums.TransferType;
import falag.youssef.transferservice.query.controllers.TransferQueryController;
import falag.youssef.transferservice.query.entities.Transfer;
import falag.youssef.transferservice.query.handlers.TransferEventHandler;
import falag.youssef.transferservice.query.repositories.TransferRepository;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TransferQueryTest {

    @Test
    void createdEventBuildsTransferReadModel() {
        TransferRepository repository = mock(TransferRepository.class);
        TransferEventHandler handler = new TransferEventHandler(repository);
        var event = new TransferCreatedEvent("transfer-1", "beneficiary-1", "123456789012345678901234",
                new BigDecimal("250"), "rent", LocalDate.of(2026, 12, 7), TransferType.NORMAL, TransferStatus.PENDING);

        handler.on(event);

        var captor = org.mockito.ArgumentCaptor.forClass(Transfer.class);
        verify(repository).save(captor.capture());
        assertEquals("transfer-1", captor.getValue().getTransferId());
        assertEquals("beneficiary-1", captor.getValue().getBeneficiaryId());
        assertEquals(new BigDecimal("250"), captor.getValue().getMontant());
        assertEquals(TransferStatus.PENDING, captor.getValue().getStatus());
    }

    @Test
    void statusEventUpdatesTransferProjection() {
        TransferRepository repository = mock(TransferRepository.class);
        Transfer transfer = new Transfer();
        transfer.setTransferId("transfer-1");
        transfer.setStatus(TransferStatus.PENDING);
        when(repository.findByTransferId("transfer-1")).thenReturn(Optional.of(transfer));

        new TransferEventHandler(repository).on(new TransferStatusUpdatedEvent("transfer-1", TransferStatus.EXECUTED));

        assertEquals(TransferStatus.EXECUTED, transfer.getStatus());
        verify(repository).save(transfer);
    }

    @Test
    void queryControllerListsTransfersForBeneficiary() {
        TransferRepository repository = mock(TransferRepository.class);
        Transfer transfer = new Transfer();
        transfer.setTransferId("transfer-1");
        transfer.setBeneficiaryId("beneficiary-1");
        when(repository.findAll()).thenReturn(List.of(transfer));

        var result = new TransferQueryController(repository).byBeneficiary("beneficiary-1");

        assertEquals(List.of(transfer), result);
    }
}
