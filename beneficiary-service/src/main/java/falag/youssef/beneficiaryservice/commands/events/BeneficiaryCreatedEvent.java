package falag.youssef.beneficiaryservice.commands.events;

import falag.youssef.beneficiaryservice.enums.PersonType;

public record BeneficiaryCreatedEvent(String id, String nom, String prenom, String rib, PersonType typePersonne) { }
