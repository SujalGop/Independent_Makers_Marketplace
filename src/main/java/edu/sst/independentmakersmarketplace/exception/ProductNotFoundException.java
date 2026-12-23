package edu.sst.independentmakersmarketplace.exception;

public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(String message) {
        super(message);
    }

    public ProductNotFoundException(Long id) {
        super("Product listing not found with id: " + id);
    }
}
