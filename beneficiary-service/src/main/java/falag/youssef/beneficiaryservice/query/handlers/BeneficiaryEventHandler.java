package falag.youssef.beneficiaryservice.query.handlers;

import falag.youssef.beneficiaryservice.commands.events.BeneficiaryCreatedEvent;
import falag.youssef.beneficiaryservice.query.entities.Beneficiary;
import falag.youssef.beneficiaryservice.query.repositories.BeneficiaryRepository;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Service;

@Service
public class BeneficiaryEventHandler {
    private final BeneficiaryRepository repository;
    public BeneficiaryEventHandler(BeneficiaryRepository repository) { this.repository = repository; }
    @EventHandler public void on(BeneficiaryCreatedEvent event) {
        Beneficiary item = new Beneficiary(); item.setBeneficiaryId(event.id()); item.setNom(event.nom());
        item.setPrenom(event.prenom()); item.setRib(event.rib()); item.setTypePersonne(event.typePersonne()); repository.save(item);
    }
}
