package ibam.miage.demo.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "directeur_adj")
public class DirecteurAdjoint extends Utilisateur {

    @JsonIgnore
    @OneToMany(mappedBy = "validateurDA")
    private List<Theme> themesValides = new ArrayList<>();

    public List<Theme> getThemesValides() {
        return themesValides;
    }
}
