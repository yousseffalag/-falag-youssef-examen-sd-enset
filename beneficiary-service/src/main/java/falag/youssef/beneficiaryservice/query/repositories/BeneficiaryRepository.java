package falag.youssef.beneficiaryservice.query.repositories;

import falag.youssef.beneficiaryservice.query.entities.Beneficiary;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> { Optional<Beneficiary> findByBeneficiaryId(String id); }
