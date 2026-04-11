package ibam.miage.demo.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
@Table(name = "rapports")
public class Rapport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Lob
    private String listesSources;

    @Lob
    private String partiesConcernees;

    @JsonIgnore
    @OneToOne
    @JoinColumn(name = "verification_id", nullable = false)
    private Verification verification;

    public Long getId() {
        return id;
    }

    public String getListesSources() {
        return listesSources;
    }

    public void setListesSources(String listesSources) {
        this.listesSources = listesSources;
    }

    public String getPartiesConcernees() {
        return partiesConcernees;
    }

    public void setPartiesConcernees(String partiesConcernees) {
        this.partiesConcernees = partiesConcernees;
    }

    public Verification getVerification() {
        return verification;
    }

    public void setVerification(Verification verification) {
        this.verification = verification;
    }
}
