package com.buildpc.identity.dto;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = NewPassword.Validator.class)
public @interface NewPassword {

    String message() default "Mật khẩu phải có từ 10 đến 128 ký tự";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<NewPassword, String> {

        private static final Set<String> COMMON = load();

        @Override
        public boolean isValid(String password, ConstraintValidatorContext context) {
            if (password == null || password.length() < 10 || password.length() > 128) {
                return false;
            }
            if (COMMON.contains(password.toLowerCase(Locale.ROOT))) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate("Mật khẩu này quá phổ biến, vui lòng chọn mật khẩu khác")
                        .addConstraintViolation();
                return false;
            }
            return true;
        }

        private static Set<String> load() {
            try (var reader = new BufferedReader(new InputStreamReader(
                    NewPassword.class.getResourceAsStream("/security/common-passwords.txt"),
                    StandardCharsets.UTF_8))) {
                return reader.lines().collect(Collectors.toUnmodifiableSet());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }
}
