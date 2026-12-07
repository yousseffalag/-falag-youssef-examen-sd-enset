package falag.youssef.beneficiaryservice.commands.dtos;

import falag.youssef.beneficiaryservice.enums.PersonType;

public record CreateBeneficiaryRequestDTO(String nom, String prenom, String rib, PersonType typePersonne) { }
