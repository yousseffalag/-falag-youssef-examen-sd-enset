package falag.youssef.transferservice.commands.events;
import falag.youssef.transferservice.enums.*;
import java.math.BigDecimal;
import java.time.LocalDate;
public record TransferCreatedEvent(String id,String beneficiaryId,String ribCompteDebite,BigDecimal montant,String description,LocalDate date,TransferType type,TransferStatus status) { }
