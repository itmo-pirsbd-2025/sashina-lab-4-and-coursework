package ru.spb.itmo.pirsbd.asashina.validator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.spb.itmo.pirsbd.asashina.image.search.UploadProductRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UploadProductRequestValidatorTest {

    @Test
    void validateValidRequestTest() {
        var request = UploadProductRequest.newBuilder()
                .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{1, 2, 3}))
                .setName("Test Product")
                .setDescription("Test Description")
                .setPrice(100.0f)
                .build();

        var errors = UploadProductRequestValidator.validate(request);

        assertThat(errors).isEmpty();
    }

    @Test
    void validateWhenNameEmptyRequestTest() {
        var request = UploadProductRequest.newBuilder()
                .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{1, 2, 3}))
                .setName("   ")
                .setDescription("Test Description")
                .setPrice(100.0f)
                .build();

        var errors = UploadProductRequestValidator.validate(request);

        assertThat(errors).isNotEmpty()
                .contains("name must not be blank");
    }

    @ParameterizedTest
    @ValueSource(floats = {0.0f, -100.0f})
    void validateWhenPriceInvalidRequestTest(float invalidPrice) {
        var request = UploadProductRequest.newBuilder()
                .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{1, 2, 3}))
                .setName("Test Product")
                .setDescription("Test Description")
                .setPrice(invalidPrice)
                .build();

        var errors = UploadProductRequestValidator.validate(request);

        assertThat(errors).isNotEmpty()
                .contains("price must be greater than 0");
    }
}