package ru.spb.itmo.pirsbd.asashina.service;

import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.spb.itmo.pirsbd.asashina.image.search.*;
import ru.spb.itmo.pirsbd.asashina.repository.ImageSearchRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ImageSearchServiceTest {

    @Mock
    private ImageSearchRepository repository;

    @InjectMocks
    private ImageSearchService service;

    @Test
    void searchByImageHappyPathTest() {
        var request = SearchRequest.newBuilder()
                .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{1, 2, 3}))
                .setMaxResults(10)
                .build();
        var expectedProduct = Product.newBuilder()
                .setId("1")
                .setName("Test Product")
                .setDescription("Test Description")
                .setPrice(100.0f)
                .setSimilarityScore(0.95)
                .build();
        when(repository.findProducts(request)).thenReturn(List.of(expectedProduct));
        var responseObserver = new TestStreamObserver<SearchResponse>();

        service.searchByImage(request, responseObserver);

        assertThat(responseObserver.error).isNull();
        assertThat(responseObserver.response).isNotNull();
        assertThat(responseObserver.response.getProductsList()).hasSize(1)
                .map(Product::getId)
                .contains("1");
    }

    @Test
    void searchByImageThrowsValidationExceptionTest() {
        var request = SearchRequest.newBuilder()
                .setImageData(com.google.protobuf.ByteString.EMPTY)
                .setMaxResults(10)
                .build();
        var responseObserver = new TestStreamObserver<SearchResponse>();

        service.searchByImage(request, responseObserver);

        assertThat(responseObserver.error).isNotNull();
        assertThat(((StatusRuntimeException) responseObserver.getError()).getStatus().getCode())
                .isEqualTo(Status.INVALID_ARGUMENT.getCode());
    }

    @Test
    void searchByImageThrowsServerExceptionTest() {
        var request = SearchRequest.newBuilder()
                .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{1, 2, 3}))
                .setMaxResults(10)
                .build();
        when(repository.findProducts(request)).thenThrow(new RuntimeException("Database error"));

        var responseObserver = new TestStreamObserver<SearchResponse>();

        service.searchByImage(request, responseObserver);

        assertThat(responseObserver.error).isNotNull();
        assertThat(((StatusRuntimeException) responseObserver.getError()).getStatus().getCode())
                .isEqualTo(Status.INTERNAL.getCode());
    }

    @Test
    void uploadProductHappyPathTest() {
        var request = UploadProductRequest.newBuilder()
                .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{1, 2, 3}))
                .setName("Test Product")
                .setDescription("Test Description")
                .setPrice(100.0f)
                .build();
        when(repository.saveProduct(request)).thenReturn("test-id-123");
        var responseObserver = new TestStreamObserver<UploadProductResponse>();

        service.uploadProduct(request, responseObserver);

        assertThat(responseObserver.error).isNull();
        assertThat(responseObserver.response).isNotNull();
        assertThat(responseObserver.response.getId()).isEqualTo("test-id-123");
    }

    private static class TestStreamObserver<T> implements io.grpc.stub.StreamObserver<T> {
        private T response;
        private Throwable error;

        @Override
        public void onNext(T value) {
            this.response = value;
        }

        @Override
        public void onError(Throwable t) {
            this.error = t;
        }

        @Override
        public void onCompleted() {
        }

        public Throwable getError() {
            return error;
        }
    }
}