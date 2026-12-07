package falag.youssef.transferservice.commands.commands;
import falag.youssef.transferservice.enums.TransferType;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
import java.math.BigDecimal;
import java.time.LocalDate;
public record CreateTransferCommand(@TargetAggregateIdentifier String id,String beneficiaryId,String ribCompteDebite,BigDecimal montant,String description,LocalDate date,TransferType type) { }
