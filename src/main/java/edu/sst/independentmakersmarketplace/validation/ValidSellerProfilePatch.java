package edu.sst.independentmakersmarketplace.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = SellerProfilePatchValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidSellerProfilePatch {
    String message() default "Invalid seller profile patch payload";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
