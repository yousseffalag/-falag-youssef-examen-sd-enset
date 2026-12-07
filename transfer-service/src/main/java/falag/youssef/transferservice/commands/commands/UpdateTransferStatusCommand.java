package falag.youssef.transferservice.commands.commands;
import falag.youssef.transferservice.enums.TransferStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;
public record UpdateTransferStatusCommand(@TargetAggregateIdentifier String id,TransferStatus status) { }
