package ibam.miage.demo.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "verifications")
public class Verification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime dateAnalyse = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VerificationType typeAnalyse;

    private Double scorePlagiatLocal;

    private Double scorePlagiatIA;

    private Double scorePlagiatInternet;
    
    private String statutAnalyse = "PENDING";
    
    private Integer progression = 0;
    
    private String messageStatus = "";

    private String titre;

    @Column(columnDefinition = "LONGTEXT")
    private String contenuBrut;

    @JsonIgnore
    @ManyToOne(optional = false)
    @JoinColumn(name = "etudiant_id")
    private Etudiant etudiant;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "document_id")
    private Document document;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "theme_id")
    private Theme theme;

    @OneToOne(mappedBy = "verification", cascade = CascadeType.ALL, orphanRemoval = true)
    private Rapport rapport;

    public Long getId() {
        return id;
    }

    public LocalDateTime getDateAnalyse() {
        return dateAnalyse;
    }

    public VerificationType getTypeAnalyse() {
        return typeAnalyse;
    }

    public void setTypeAnalyse(VerificationType typeAnalyse) {
        this.typeAnalyse = typeAnalyse;
    }

    public Double getScorePlagiatLocal() {
        return scorePlagiatLocal;
    }

    public void setScorePlagiatLocal(Double scorePlagiatLocal) {
        this.scorePlagiatLocal = scorePlagiatLocal;
    }

    public Double getScorePlagiatIA() {
        return scorePlagiatIA;
    }

    public void setScorePlagiatIA(Double scorePlagiatIA) {
        this.scorePlagiatIA = scorePlagiatIA;
    }

    public Double getScorePlagiatInternet() {
        return scorePlagiatInternet;
    }

    public void setScorePlagiatInternet(Double scorePlagiatInternet) {
        this.scorePlagiatInternet = scorePlagiatInternet;
    }

    public Etudiant getEtudiant() {
        return etudiant;
    }

    public void setEtudiant(Etudiant etudiant) {
        this.etudiant = etudiant;
    }

    public Document getDocument() {
        return document;
    }

    public void setDocument(Document document) {
        this.document = document;
    }

    public Theme getTheme() {
        return theme;
    }

    public void setTheme(Theme theme) {
        this.theme = theme;
    }

    public Rapport getRapport() {
        return rapport;
    }

    public void setRapport(Rapport rapport) {
        this.rapport = rapport;
    }

    public String getStatutAnalyse() {
        return statutAnalyse;
    }

    public void setStatutAnalyse(String statutAnalyse) {
        this.statutAnalyse = statutAnalyse;
    }

    public Integer getProgression() {
        return progression;
    }

    public void setProgression(Integer progression) {
        this.progression = progression;
    }

    public String getMessageStatus() {
        return messageStatus;
    }

    public void setMessageStatus(String messageStatus) {
        this.messageStatus = messageStatus;
    }

    public String getTitre() {
        return titre;
    }

    public void setTitre(String titre) {
        this.titre = titre;
    }

    public String getContenuBrut() {
        return contenuBrut;
    }

    public void setContenuBrut(String contenuBrut) {
        this.contenuBrut = contenuBrut;
    }
}
