package ru.spb.itmo.pirsbd.asashina.validator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import ru.spb.itmo.pirsbd.asashina.image.search.SearchRequest;

import static org.assertj.core.api.Assertions.assertThat;

class SearchRequestValidatorTest {

    @Test
    void validateValidRequestTest() {
        var request = SearchRequest.newBuilder()
                .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{1, 2, 3}))
                .setMaxResults(10)
                .build();

        var errors = SearchRequestValidator.validate(request);

        assertThat(errors).isEmpty();
    }

    @Test
    void validateWhenImageDataEmptyRequestTest() {
        var request = SearchRequest.newBuilder()
                .setImageData(com.google.protobuf.ByteString.EMPTY)
                .setMaxResults(10)
                .build();

        var errors = SearchRequestValidator.validate(request);

        assertThat(errors).hasSize(1)
                .contains("image_data must not be empty");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -100})
    void validateWhenLimitInvalidRequestTest(int invalidLimit) {
        var request = SearchRequest.newBuilder()
                .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{1, 2, 3}))
                .setMaxResults(invalidLimit)
                .build();

        var errors = SearchRequestValidator.validate(request);

        assertThat(errors).hasSize(1)
                .contains("limit must be greater than 0");
    }
}