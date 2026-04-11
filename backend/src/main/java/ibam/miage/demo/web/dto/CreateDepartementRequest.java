package ibam.miage.demo.web.dto;

import java.util.List;

public record CreateDepartementRequest(
        String nomDepartement,
        List<String> filieres,
        Long chefDptId
) {
}
