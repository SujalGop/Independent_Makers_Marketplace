package edu.sst.independentmakersmarketplace.exception;

public class DuplicateSellerProfileEmailException extends RuntimeException {

    public DuplicateSellerProfileEmailException(String message) {
        super(message);
    }

    public DuplicateSellerProfileEmailException(String message, Throwable cause) {
        super(message, cause);
    }
}
