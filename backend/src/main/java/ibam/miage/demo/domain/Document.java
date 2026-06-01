package ibam.miage.demo.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "documents")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titre;

    @Lob
    private String contenuBrut;

    private String empreinteNumerique;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentStatus statut = DocumentStatus.SOUMIS;

    private LocalDateTime dateSoumission = LocalDateTime.now();

    @Column(nullable = false)
    private boolean validePourComparaison = false;

    @ManyToOne(optional = true)
    @JoinColumn(name = "etudiant_id", nullable = true)
    private Etudiant etudiant;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "verificateur_chef_id")
    private ChefDpt verificateurChef;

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

    @Column(columnDefinition = "TEXT")
    private String themeExtrait;

    public Long getId() {
        return id;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getThemeExtrait() {
        return themeExtrait;
    }

    public void setThemeExtrait(String themeExtrait) {
        this.themeExtrait = themeExtrait;
    }

    public String getContenuBrut() {
        return contenuBrut;
    }

    public void setContenuBrut(String contenuBrut) {
        this.contenuBrut = contenuBrut;
    }

    public String getEmpreinteNumerique() {
        return empreinteNumerique;
    }

    public void setEmpreinteNumerique(String empreinteNumerique) {
        this.empreinteNumerique = empreinteNumerique;
    }

    public DocumentStatus getStatut() {
        return statut;
    }

    public void setStatut(DocumentStatus statut) {
        this.statut = statut;
    }

    public LocalDateTime getDateSoumission() {
        return dateSoumission;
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

    public ChefDpt getVerificateurChef() {
        return verificateurChef;
    }

    public void setVerificateurChef(ChefDpt verificateurChef) {
        this.verificateurChef = verificateurChef;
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
