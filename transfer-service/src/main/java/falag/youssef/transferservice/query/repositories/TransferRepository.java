package falag.youssef.transferservice.query.repositories;
import falag.youssef.transferservice.query.entities.Transfer;import org.springframework.data.jpa.repository.JpaRepository;import java.util.Optional;
public interface TransferRepository extends JpaRepository<Transfer,Long>{Optional<Transfer> findByTransferId(String id);}
