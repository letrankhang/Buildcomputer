package com.buildpc.identity.dto;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Pattern;

@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = {})
@Pattern(regexp = "(?:\\+84|0)(?:[ .-]?[0-9]){9,10}")
@ReportAsSingleViolation
public @interface PhoneNumber {

    String message() default "Số điện thoại chưa đúng";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
