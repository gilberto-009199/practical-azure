package com.gilberto009199.azure.caso_spring_h2_app_service_with_storage;

import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain.Photo;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain.exceptions.DomainException;
import com.gilberto009199.azure.caso_spring_h2_app_service_with_storage.domain.valueobjects.Description;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DescriptionTests {
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"a", "ab", "  ab  ", "   "})
    void rejectsDescriptionsShorterThanThreeCharacters(String value) {
        DomainException error = assertThrows(DomainException.class, () -> new Description(value));
        assertEquals("A descrição deve ter no mínimo 3 caracteres.", error.getMessage());
    }

    @Test
    void acceptsMinimumLengthAfterRemovingSurroundingWhitespace() {
        assertEquals("Sol", new Description("  Sol  ").value());
    }

    @Test
    void photoCannotBypassDescriptionValidationWithNull() {
        DomainException error = assertThrows(DomainException.class,
                () -> new Photo(null, null, null, false, null));
        assertEquals("A descrição da foto é obrigatória.", error.getMessage());
    }
}
