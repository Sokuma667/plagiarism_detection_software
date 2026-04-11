package ibam.miage.demo.web.dto;

public record CheckUniqueResponse(
        boolean emailUsed,
        boolean ineUsed
) {
}
