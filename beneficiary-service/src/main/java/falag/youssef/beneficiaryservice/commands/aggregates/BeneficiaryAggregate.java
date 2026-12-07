package falag.youssef.beneficiaryservice.commands.aggregates;

import falag.youssef.beneficiaryservice.commands.commands.CreateBeneficiaryCommand;
import falag.youssef.beneficiaryservice.commands.events.BeneficiaryCreatedEvent;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;

@Aggregate
public class BeneficiaryAggregate {
    @AggregateIdentifier private String id;
    private String rib;
    public BeneficiaryAggregate() { }

    @CommandHandler
    public BeneficiaryAggregate(CreateBeneficiaryCommand command) {
        if (command.nom() == null || command.nom().isBlank() || command.prenom() == null || command.prenom().isBlank())
            throw new IllegalArgumentException("Le nom et le prénom sont obligatoires");
        if (command.typePersonne() == null) throw new IllegalArgumentException("Le type de personne est obligatoire");
        if (!validerRibViaServiceExterne(command.rib())) throw new IllegalArgumentException("RIB invalide (24 chiffres attendus)");
        AggregateLifecycle.apply(new BeneficiaryCreatedEvent(command.id(), command.nom(), command.prenom(), command.rib(), command.typePersonne()));
    }

    // Simulation locale de l'appel REST au service de validation bancaire.
    private boolean validerRibViaServiceExterne(String value) { return value != null && value.matches("\\d{24}"); }

    @EventSourcingHandler
    public void on(BeneficiaryCreatedEvent event) { this.id = event.id(); this.rib = event.rib(); }
}
