package ru.spb.itmo.pirsbd.asashina;

import io.grpc.ManagedChannel;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import io.grpc.testing.GrpcCleanupRule;
import org.junit.Rule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.spb.itmo.pirsbd.asashina.api.OpenAIApi;
import ru.spb.itmo.pirsbd.asashina.image.search.*;
import ru.spb.itmo.pirsbd.asashina.repository.ImageSearchRepository;
import ru.spb.itmo.pirsbd.asashina.service.ImageSearchService;
import ru.spb.itmo.pirsbd.asashina.storage.ProductStorage;

import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class ImageSearchIntegrationTest {

    @Rule
    public final GrpcCleanupRule grpcCleanup = new GrpcCleanupRule();

    @Mock
    private OpenAIApi openAIApi;

    private ManagedChannel channel;
    private ImageSearchServiceGrpc.ImageSearchServiceBlockingStub blockingStub;

    @BeforeEach
    void setUp() throws IOException {
        var productStorage = new ProductStorage();
        var repository = new ImageSearchRepository(productStorage, openAIApi);

        String serverName = InProcessServerBuilder.generateName();
        grpcCleanup.register(InProcessServerBuilder
                .forName(serverName)
                .directExecutor()
                .addService(new ImageSearchService(repository))
                .build()
                .start());
        channel = grpcCleanup.register(
                InProcessChannelBuilder.forName(serverName)
                        .directExecutor()
                        .build());
        blockingStub = ImageSearchServiceGrpc.newBlockingStub(channel);
    }

    @Test
    void uploadProductAndSearchTest() {
        // Загружаем товар
        var uploadRequest = UploadProductRequest.newBuilder()
                .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{1, 2, 3}))
                .setName("Test Product 1")
                .setDescription("Description 1")
                .setPrice(100.0f)
                .build();
        var embedding1 = new double[]{1.0, 0.0, 0.0, 0.0};
        when(openAIApi.getEmbedding(new byte[]{1, 2, 3})).thenReturn(embedding1);

        var uploadResponse = blockingStub.uploadProduct(uploadRequest);

        assertThat(uploadResponse).isNotNull();
        assertThat(uploadResponse.getId()).isNotBlank();

        // Загружаем второй товар
        var uploadRequest2 = UploadProductRequest.newBuilder()
                .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{4, 5, 6}))
                .setName("Test Product 2")
                .setDescription("Description 2")
                .setPrice(200.0f)
                .build();
        var embedding2 = new double[]{0.0, 1.0, 0.0, 0.0};
        when(openAIApi.getEmbedding(new byte[]{4, 5, 6})).thenReturn(embedding2);

        var uploadResponse2 = blockingStub.uploadProduct(uploadRequest2);

        assertThat(uploadResponse2).isNotNull();
        assertThat(uploadResponse2.getId()).isNotBlank();

        // Ищем продукты
        var searchRequest = SearchRequest.newBuilder()
                .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{7, 8, 9}))
                .setMaxResults(5)
                .build();
        var searchEmbedding = new double[]{0.9, 0.1, 0.0, 0.0};
        when(openAIApi.getEmbedding(new byte[]{7, 8, 9})).thenReturn(searchEmbedding);

        var searchResponse = blockingStub.searchByImage(searchRequest);

        assertThat(searchResponse).isNotNull();
        assertThat(searchResponse.getProductsList()).hasSize(2);
        var firstProduct = searchResponse.getProducts(0);
        var secondProduct = searchResponse.getProducts(1);
        assertThat(firstProduct.getSimilarityScore() > secondProduct.getSimilarityScore()).isTrue();
    }

    @Test
    void concurrentUploadAndSearchTest() throws InterruptedException {
        try (var executor = Executors.newFixedThreadPool(10)) {
            var successCount = new AtomicInteger(0);
            var errorCount = new AtomicInteger(0);

            when(openAIApi.getEmbedding(any()))
                    .thenAnswer(invocation -> {
                        byte[] imageBytes = invocation.getArgument(0);
                        var hash = java.util.Arrays.hashCode(imageBytes); // Хэш-функция для создания "уникального" эмбеддинга
                        return new double[]{
                                Math.sin(hash) * 0.5 + 0.5,
                                Math.cos(hash) * 0.5 + 0.5,
                                0.0,
                                0.0
                        };
                    });

            for (int i = 0; i < 10; i++) {
                final var index = i;
                if (i % 3 == 0) {
                    executor.submit(() -> {
                        try {
                            var request = UploadProductRequest.newBuilder()
                                    .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{(byte) index}))
                                    .setName("Product " + index)
                                    .setDescription("Description " + index)
                                    .setPrice(100.0f + index)
                                    .build();
                            blockingStub.uploadProduct(request);
                            successCount.incrementAndGet();
                        } catch (Exception e) {
                            errorCount.incrementAndGet();
                        }
                    });
                } else {
                    executor.submit(() -> {
                        try {
                            var request = SearchRequest.newBuilder()
                                    .setImageData(com.google.protobuf.ByteString.copyFrom(new byte[]{(byte) index}))
                                    .setMaxResults(5)
                                    .build();
                            blockingStub.searchByImage(request);
                            successCount.incrementAndGet();
                        } catch (Exception e) {
                            errorCount.incrementAndGet();
                        }
                    });
                }
            }

            executor.shutdown();
            boolean terminated = executor.awaitTermination(10, TimeUnit.SECONDS);

            assertThat(terminated).isTrue();
            assertThat(successCount.get() + errorCount.get()).isEqualTo(10);
            assertThat(successCount.get() > 0).isTrue();
        }
    }
}
