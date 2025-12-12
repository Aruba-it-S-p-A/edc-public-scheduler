package edc.exception;

public class ParticipantServiceException extends RuntimeException {

    public ParticipantServiceException(String message) {
        super(message);
    }

    public ParticipantServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
