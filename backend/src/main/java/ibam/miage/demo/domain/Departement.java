package ibam.miage.demo.domain;

import jakarta.persistence.*;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "departements")
public class Departement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nomDepartement;

    @ElementCollection(targetClass = Filiere.class, fetch = FetchType.EAGER)
    @CollectionTable(name = "departement_filieres", joinColumns = @JoinColumn(name = "departement_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "filiere", nullable = false)
    private Set<Filiere> filieres = new HashSet<>();

    @OneToOne
    @JoinColumn(name = "chef_dpt_id")
    private ChefDpt chefDpt;

    public Long getId() {
        return id;
    }

    public String getNomDepartement() {
        return nomDepartement;
    }

    public void setNomDepartement(String nomDepartement) {
        this.nomDepartement = nomDepartement;
    }

    public Set<Filiere> getFilieres() {
        return filieres;
    }

    public void setFilieres(Set<Filiere> filieres) {
        this.filieres = filieres;
    }

    public ChefDpt getChefDpt() {
        return chefDpt;
    }

    public void setChefDpt(ChefDpt chefDpt) {
        this.chefDpt = chefDpt;
    }
}
