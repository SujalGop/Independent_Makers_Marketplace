package edu.sst.independentmakersmarketplace.validation;

import edu.sst.independentmakersmarketplace.dto.SellerProfilePatchRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class SellerProfilePatchValidator implements ConstraintValidator<ValidSellerProfilePatch, SellerProfilePatchRequest> {

    @Override
    public boolean isValid(SellerProfilePatchRequest request, ConstraintValidatorContext context) {
        if (request == null) {
            return true;
        }

        boolean valid = true;
        context.disableDefaultConstraintViolation();

        if (request.isShopNamePresent() && request.getShopName() == null) {
            addViolation(context, "shopName", "Shop name must not be null");
            valid = false;
        }
        if (request.isEmailPresent() && request.getEmail() == null) {
            addViolation(context, "email", "Contact email must not be null");
            valid = false;
        }
        if (request.isDescriptionPresent() && request.getDescription() == null) {
            addViolation(context, "description", "Description must not be null");
            valid = false;
        }
        if (request.isCategoriesPresent() && request.getCategories() == null) {
            addViolation(context, "categories", "Categories must not be null");
            valid = false;
        }

        return valid;
    }

    private void addViolation(ConstraintValidatorContext context, String field, String message) {
        context.buildConstraintViolationWithTemplate(message)
                .addPropertyNode(field)
                .addConstraintViolation();
    }
}
