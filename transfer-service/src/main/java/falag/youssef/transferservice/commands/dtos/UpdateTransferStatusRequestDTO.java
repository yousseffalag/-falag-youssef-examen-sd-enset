package falag.youssef.transferservice.commands.dtos;
import falag.youssef.transferservice.enums.TransferStatus;
public record UpdateTransferStatusRequestDTO(TransferStatus status) { }
