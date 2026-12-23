package edu.sst.independentmakersmarketplace.validation;

import edu.sst.independentmakersmarketplace.dto.ProductPatchRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ProductPatchValidator implements ConstraintValidator<ValidProductPatch, ProductPatchRequest> {

    @Override
    public boolean isValid(ProductPatchRequest request, ConstraintValidatorContext context) {
        if (request == null) {
            return true;
        }

        boolean valid = true;
        context.disableDefaultConstraintViolation();

        if (request.isNamePresent() && request.getName() == null) {
            addViolation(context, "name", "Product name must not be null");
            valid = false;
        }
        if (request.isDescriptionPresent() && request.getDescription() == null) {
            addViolation(context, "description", "Description must not be null");
            valid = false;
        }
        if (request.isTagsPresent() && request.getTags() == null) {
            addViolation(context, "tags", "Tags must not be null");
            valid = false;
        }
        if (request.isOwnerIdPresent() && request.getOwnerId() == null) {
            addViolation(context, "ownerId", "Owner ID must not be null");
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
