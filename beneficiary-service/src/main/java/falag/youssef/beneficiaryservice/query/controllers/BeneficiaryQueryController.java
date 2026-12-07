package falag.youssef.beneficiaryservice.query.controllers;

import falag.youssef.beneficiaryservice.query.entities.Beneficiary;
import falag.youssef.beneficiaryservice.query.repositories.BeneficiaryRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/beneficiaries/queries")
public class BeneficiaryQueryController {
    private final BeneficiaryRepository repository;
    public BeneficiaryQueryController(BeneficiaryRepository repository) { this.repository = repository; }
    @GetMapping("/all") public List<Beneficiary> all() { return repository.findAll(); }
    @GetMapping("/{id}") public ResponseEntity<Beneficiary> byId(@PathVariable String id) {
        return repository.findByBeneficiaryId(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }
}
