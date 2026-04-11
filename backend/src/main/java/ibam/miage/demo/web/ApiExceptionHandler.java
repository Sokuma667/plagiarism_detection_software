package ibam.miage.demo.web;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Map<String, String> handleDataIntegrity(DataIntegrityViolationException ex) {
        String message = "Conflit de données (doublon ou contrainte unique)";
        if (ex.getMostSpecificCause() != null && ex.getMostSpecificCause().getMessage() != null) {
            String detail = ex.getMostSpecificCause().getMessage();
            if (detail.contains("email")) {
                message = "Email déjà utilisé";
            } else if (detail.contains("INE") || detail.toLowerCase().contains("ine")) {
                message = "INE déjà utilisé";
            }
        }
        return Map.of("error", message);
    }
}
