package my.umt.guardroster.service;

/** A business-rule or validation failure with a message suitable for the administrator. */
public class ServiceException extends Exception {
    public ServiceException(String message) {
        super(message);
    }
}
