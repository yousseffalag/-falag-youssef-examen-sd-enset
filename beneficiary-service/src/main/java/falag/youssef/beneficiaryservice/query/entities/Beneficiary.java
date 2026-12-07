package falag.youssef.beneficiaryservice.query.entities;

import falag.youssef.beneficiaryservice.enums.PersonType;
import jakarta.persistence.*;

@Entity
public class Beneficiary {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long pk;
    @Column(unique = true, nullable = false) private String beneficiaryId;
    private String nom;
    private String prenom;
    private String rib;
    @Enumerated(EnumType.STRING) private PersonType typePersonne;
    public Beneficiary() { }
    public Long getPk() { return pk; }
    public String getBeneficiaryId() { return beneficiaryId; }
    public void setBeneficiaryId(String value) { beneficiaryId = value; }
    public String getNom() { return nom; }
    public void setNom(String value) { nom = value; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String value) { prenom = value; }
    public String getRib() { return rib; }
    public void setRib(String value) { rib = value; }
    public PersonType getTypePersonne() { return typePersonne; }
    public void setTypePersonne(PersonType value) { typePersonne = value; }
}
