package com.buildpc.identity.dto;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Why: mail libraries cut non-ASCII characters, so a code could reach another mailbox than the stored one.
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = {})
@NotBlank
@Email
@Size(max = 254)
@Pattern(regexp = "[!-~]+")
@ReportAsSingleViolation
public @interface EmailAddress {

    String message() default "Email chưa đúng";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
