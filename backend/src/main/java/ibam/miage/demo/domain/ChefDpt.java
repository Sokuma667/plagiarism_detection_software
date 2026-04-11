package ibam.miage.demo.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "chef_dpt")
public class ChefDpt extends Utilisateur {

    @JsonIgnore
    @OneToOne(mappedBy = "chefDpt")
    private Departement departement;

    @JsonIgnore
    @OneToMany(mappedBy = "validateurChef")
    private List<Theme> themesValides = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "verificateurChef")
    private List<Document> documentsVerifies = new ArrayList<>();

    public Departement getDepartement() {
        return departement;
    }

    public void setDepartement(Departement departement) {
        this.departement = departement;
    }

    public List<Theme> getThemesValides() {
        return themesValides;
    }

    public List<Document> getDocumentsVerifies() {
        return documentsVerifies;
    }
}
