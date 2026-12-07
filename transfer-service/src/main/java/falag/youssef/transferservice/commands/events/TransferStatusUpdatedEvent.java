package falag.youssef.transferservice.commands.events;
import falag.youssef.transferservice.enums.TransferStatus;
public record TransferStatusUpdatedEvent(String id,TransferStatus status) { }
