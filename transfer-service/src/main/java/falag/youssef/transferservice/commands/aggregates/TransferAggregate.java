package falag.youssef.transferservice.commands.aggregates;
import falag.youssef.transferservice.commands.commands.*;
import falag.youssef.transferservice.enums.TransferStatus;
import falag.youssef.transferservice.commands.events.*;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;
import java.math.BigDecimal;
@Aggregate public class TransferAggregate {
 @AggregateIdentifier private String id; private TransferStatus status; public TransferAggregate() { }
 @CommandHandler public TransferAggregate(CreateTransferCommand c) {
  if(c.montant()==null||c.montant().compareTo(new BigDecimal("100"))<=0)throw new IllegalArgumentException("Montant doit être supérieur à 100 DH");
  if(c.type()==null||c.beneficiaryId()==null||c.beneficiaryId().isBlank())throw new IllegalArgumentException("Type et bénéficiaire obligatoires");
  if(!soldeDisponible(c.ribCompteDebite(),c.montant()))throw new IllegalArgumentException("Solde insuffisant ou RIB invalide");
  AggregateLifecycle.apply(new TransferCreatedEvent(c.id(),c.beneficiaryId(),c.ribCompteDebite(),c.montant(),c.description(),c.date(),c.type(),TransferStatus.PENDING));
 }
 // Simulation de consultation REST : solde fictif plafonné à 10 000 DH.
 private boolean soldeDisponible(String rib,BigDecimal montant){return rib!=null&&rib.matches("\\d{24}")&&montant.compareTo(new BigDecimal("10000"))<=0;}
 @CommandHandler public void handle(UpdateTransferStatusCommand c) {
  if(status!=TransferStatus.PENDING) throw new IllegalStateException("Only PENDING transfers may change status");
  if(!isAllowedTransition(status,c.status())) throw new IllegalArgumentException("Transition interdite");
  AggregateLifecycle.apply(new TransferStatusUpdatedEvent(c.id(),c.status()));
 }
 static boolean isAllowedTransition(TransferStatus current,TransferStatus next) {
  return current==TransferStatus.PENDING && (next==TransferStatus.EXECUTED || next==TransferStatus.REJECTED || next==TransferStatus.CANCELED);
 }
 @EventSourcingHandler public void on(TransferCreatedEvent e){id=e.id();status=e.status();}
 @EventSourcingHandler public void on(TransferStatusUpdatedEvent e){status=e.status();}
}
