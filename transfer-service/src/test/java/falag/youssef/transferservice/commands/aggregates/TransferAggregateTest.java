package falag.youssef.transferservice.commands.aggregates;

import falag.youssef.transferservice.commands.commands.CreateTransferCommand;
import falag.youssef.transferservice.enums.TransferStatus;
import falag.youssef.transferservice.enums.TransferType;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class TransferAggregateTest {
    @Test
    void rejectsAmountOfOneHundredOrLess() {
        var command = new CreateTransferCommand("transfer-1", "beneficiary-1", "123456789012345678901234", new BigDecimal("100"), "test", LocalDate.now(), TransferType.NORMAL);
        assertThrows(IllegalArgumentException.class, () -> new TransferAggregate(command));
    }

    @Test
    void rejectsAmountAboveSimulatedAvailableBalance() {
        var command = new CreateTransferCommand("transfer-1", "beneficiary-1", "123456789012345678901234", new BigDecimal("10001"), "test", LocalDate.now(), TransferType.NORMAL);
        assertThrows(IllegalArgumentException.class, () -> new TransferAggregate(command));
    }

    @Test
    void allowsOnlyPendingToFinalStatusTransitions() {
        assertTrue(TransferAggregate.isAllowedTransition(TransferStatus.PENDING, TransferStatus.EXECUTED));
        assertTrue(TransferAggregate.isAllowedTransition(TransferStatus.PENDING, TransferStatus.REJECTED));
        assertTrue(TransferAggregate.isAllowedTransition(TransferStatus.PENDING, TransferStatus.CANCELED));
        assertFalse(TransferAggregate.isAllowedTransition(TransferStatus.PENDING, TransferStatus.PENDING));
        assertFalse(TransferAggregate.isAllowedTransition(TransferStatus.EXECUTED, TransferStatus.CANCELED));
    }
}