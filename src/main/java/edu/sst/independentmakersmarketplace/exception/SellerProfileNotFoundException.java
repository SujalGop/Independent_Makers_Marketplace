package edu.sst.independentmakersmarketplace.exception;

public class SellerProfileNotFoundException extends RuntimeException {

    public SellerProfileNotFoundException(String message) {
        super(message);
    }

    public SellerProfileNotFoundException(Long id) {
        super("Seller profile not found with id: " + id);
    }
}
