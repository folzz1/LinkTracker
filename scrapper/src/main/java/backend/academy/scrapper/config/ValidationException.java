package backend.academy.scrapper.config;

public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}
