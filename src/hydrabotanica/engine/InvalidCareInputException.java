package hydrabotanica.engine;

public class InvalidCareInputException extends RuntimeException {
    public InvalidCareInputException(String message) {
        super(message);
    }
}