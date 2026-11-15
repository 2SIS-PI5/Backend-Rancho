package sptech.school.service.exception;

public class EmailProcessingRejectedException extends RuntimeException {

    public EmailProcessingRejectedException(String message) {
        super(message);
    }
}
