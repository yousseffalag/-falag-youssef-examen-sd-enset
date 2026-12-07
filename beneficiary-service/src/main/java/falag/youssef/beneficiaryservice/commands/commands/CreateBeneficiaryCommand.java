package falag.youssef.beneficiaryservice.commands.commands;

import falag.youssef.beneficiaryservice.enums.PersonType;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record CreateBeneficiaryCommand(@TargetAggregateIdentifier String id, String nom, String prenom, String rib, PersonType typePersonne) { }
