package ru.spb.itmo.pirsbd.asashina.repository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.spb.itmo.pirsbd.asashina.api.OpenAIApi;
import ru.spb.itmo.pirsbd.asashina.image.search.Product;
import ru.spb.itmo.pirsbd.asashina.image.search.SearchRequest;
import ru.spb.itmo.pirsbd.asashina.image.search.UploadProductRequest;
import ru.spb.itmo.pirsbd.asashina.storage.ProductStorage;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ImageSearchRepositoryTest {

    @Mock
    private ProductStorage productStorage;

    @Mock
    private OpenAIApi openAIApi;

    @InjectMocks
    private ImageSearchRepository repository;

    @Test
    void saveProductHappyPathTest() {
        var imageBytes = new byte[]{1, 2, 3};
        var request = UploadProductRequest.newBuilder()
                .setImageData(com.google.protobuf.ByteString.copyFrom(imageBytes))
                .setName("Test Product")
                .setDescription("Test Description")
                .setPrice(100.0f)
                .build();
        var embedding = new double[]{0.1, 0.2, 0.3};
        var expectedId = "test-id-123";

        when(openAIApi.getEmbedding(imageBytes)).thenReturn(embedding);
        when(productStorage.saveProduct(request, embedding)).thenReturn(expectedId);

        var result = repository.saveProduct(request);

        assertThat(result).isEqualTo(expectedId);
        verify(openAIApi, times(1)).getEmbedding(imageBytes);
        verify(productStorage, times(1)).saveProduct(request, embedding);
    }

    @Test
    void saveProductLockReleasedTest() {
        var request = UploadProductRequest.newBuilder()
                .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{1}))
                .setName("Test")
                .setDescription("Test")
                .setPrice(100.0f)
                .build();

        when(openAIApi.getEmbedding(new byte[]{1}))
                .thenThrow(new RuntimeException("API Error"));

        assertThrows(RuntimeException.class, () -> repository.saveProduct(request));

        when(openAIApi.getEmbedding(any())).thenReturn(new double[]{1.0});
        assertDoesNotThrow(() -> repository.findProducts(
                SearchRequest.newBuilder()
                        .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{1}))
                        .setMaxResults(10)
                        .build()));
    }

    @Test
    void findProductsHappyPathTest() {
        var imageBytes = new byte[]{1, 2, 3};
        var request = SearchRequest.newBuilder()
                .setImageData(com.google.protobuf.ByteString.copyFrom(imageBytes))
                .setMaxResults(10)
                .build();
        var embedding = new double[]{0.1, 0.2, 0.3};
        var expectedProducts = List.of(
                Product.newBuilder()
                        .setId("1")
                        .setName("Product 1")
                        .build());

        when(openAIApi.getEmbedding(imageBytes)).thenReturn(embedding);
        when(productStorage.findProducts(embedding, 10)).thenReturn(expectedProducts);

        var result = repository.findProducts(request);

        assertThat(result).isEqualTo(expectedProducts);
        verify(openAIApi, times(1)).getEmbedding(imageBytes);
        verify(productStorage, times(1)).findProducts(embedding, 10);
    }

    @Test
    void concurrentAccessTest() throws InterruptedException {
        try (var executor = Executors.newFixedThreadPool(5);) {
            var latch = new CountDownLatch(1);
            var allThreadsReady = new CountDownLatch(5);

            when(openAIApi.getEmbedding(any())).thenReturn(new double[]{0.1});
            when(productStorage.findProducts(any(), anyInt())).thenReturn(List.of());

            var searchRequest = SearchRequest.newBuilder()
                    .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{1}))
                    .setMaxResults(10)
                    .build();
            var uploadRequest = UploadProductRequest.newBuilder()
                    .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{1}))
                    .setName("Test")
                    .setDescription("Test")
                    .setPrice(100.0f)
                    .build();

            for (int i = 0; i < 4; i++) {
                executor.submit(() -> {
                    allThreadsReady.countDown();
                    try {
                        latch.await();
                        repository.findProducts(searchRequest);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }

            executor.submit(() -> {
                allThreadsReady.countDown();
                try {
                    latch.await();
                    repository.saveProduct(uploadRequest);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });

            allThreadsReady.await();
            latch.countDown();

            executor.shutdown();
            boolean terminated = executor.awaitTermination(5, TimeUnit.SECONDS);

            assertThat(terminated).isTrue();
            verify(openAIApi, atLeast(5)).getEmbedding(any());
        }
    }
}