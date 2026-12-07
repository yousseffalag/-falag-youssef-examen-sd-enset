package falag.youssef.transferservice.commands.dtos;
import falag.youssef.transferservice.enums.TransferType;
import java.math.BigDecimal;
import java.time.LocalDate;
public record CreateTransferRequestDTO(String beneficiaryId,String ribCompteDebite,BigDecimal montant,String description,LocalDate date,TransferType type) { }
