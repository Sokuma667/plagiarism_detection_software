package ibam.miage.demo.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "themes")
public class Theme {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String intitule;

    private LocalDateTime dateSoumission = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ThemeStatus statut = ThemeStatus.SOUMIS;

    @Column(nullable = false)
    private boolean validePourComparaison = false;

    @ManyToOne(optional = false)
    @JoinColumn(name = "etudiant_id")
    private Etudiant etudiant;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "validateur_chef_id")
    private ChefDpt validateurChef;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "validateur_da_id")
    private DirecteurAdjoint validateurDA;

    @Column(columnDefinition = "TEXT")
    private String rapportChef;

    @Column(columnDefinition = "TEXT")
    private String rapportDA;

    @Column(columnDefinition = "TEXT")
    private String rapportFinal;

    public Long getId() {
        return id;
    }

    public String getIntitule() {
        return intitule;
    }

    public void setIntitule(String intitule) {
        this.intitule = intitule;
    }

    public LocalDateTime getDateSoumission() {
        return dateSoumission;
    }

    public ThemeStatus getStatut() {
        return statut;
    }

    public void setStatut(ThemeStatus statut) {
        this.statut = statut;
    }

    public boolean isValidePourComparaison() {
        return validePourComparaison;
    }

    public void setValidePourComparaison(boolean validePourComparaison) {
        this.validePourComparaison = validePourComparaison;
    }

    public Etudiant getEtudiant() {
        return etudiant;
    }

    public void setEtudiant(Etudiant etudiant) {
        this.etudiant = etudiant;
    }

    public ChefDpt getValidateurChef() {
        return validateurChef;
    }

    public void setValidateurChef(ChefDpt validateurChef) {
        this.validateurChef = validateurChef;
    }

    public DirecteurAdjoint getValidateurDA() {
        return validateurDA;
    }

    public void setValidateurDA(DirecteurAdjoint validateurDA) {
        this.validateurDA = validateurDA;
    }

    public String getRapportChef() {
        return rapportChef;
    }

    public void setRapportChef(String rapportChef) {
        this.rapportChef = rapportChef;
    }

    public String getRapportDA() {
        return rapportDA;
    }

    public void setRapportDA(String rapportDA) {
        this.rapportDA = rapportDA;
    }

    public String getRapportFinal() {
        return rapportFinal;
    }

    public void setRapportFinal(String rapportFinal) {
        this.rapportFinal = rapportFinal;
    }
}
