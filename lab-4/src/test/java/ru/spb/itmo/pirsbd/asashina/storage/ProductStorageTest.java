package ru.spb.itmo.pirsbd.asashina.storage;

import org.junit.jupiter.api.Test;
import ru.spb.itmo.pirsbd.asashina.image.search.Product;
import ru.spb.itmo.pirsbd.asashina.image.search.UploadProductRequest;

import static org.assertj.core.api.Assertions.assertThat;

class ProductStorageTest {

    private final ProductStorage productStorage = new ProductStorage();

    @Test
    void saveProductHappyPathTest() {
        var request = UploadProductRequest.newBuilder()
                .setName("Test Product")
                .setDescription("Test Description")
                .setPrice(100.0f)
                .build();
        var embedding = new double[]{0.1, 0.2, 0.3};

        var id = productStorage.saveProduct(request, embedding);

        assertThat(id).isNotBlank();
    }

    @Test
    void findProductsHappyPathTest() {
        var request1 = UploadProductRequest.newBuilder()
                .setName("Product 1")
                .setDescription("Desc 1")
                .setPrice(100.0f)
                .build();
        var request2 = UploadProductRequest.newBuilder()
                .setName("Product 2")
                .setDescription("Desc 2")
                .setPrice(200.0f)
                .build();
        var embedding1 = new double[]{1.0, 0.0, 0.0};
        var embedding2 = new double[]{0.5, 0.5, 0.0};
        var searchEmbedding = new double[]{1.0, 0.0, 0.0};
        var id1 = productStorage.saveProduct(request1, embedding1);
        var id2 = productStorage.saveProduct(request2, embedding2);

        var result = productStorage.findProducts(searchEmbedding, 10);

        assertThat(result).hasSize(2)
                .map(Product::getId)
                .contains(id1, id2);
        assertThat(result.get(0).getSimilarityScore() > result.get(1).getSimilarityScore()).isTrue();
    }

    @Test
    void findProductsCheckLimitTest() {
        for (int i = 0; i < 15; i++) {
            var request = UploadProductRequest.newBuilder()
                    .setName("Product " + i)
                    .setDescription("Desc " + i)
                    .setPrice(100.0f + i)
                    .build();
            var embedding = new double[]{1.0, 0.0, 0.0};
            productStorage.saveProduct(request, embedding);
        }
        var searchEmbedding = new double[]{1.0, 0.0, 0.0};

        var result = productStorage.findProducts(searchEmbedding, 5);

        assertThat(result).hasSize(5);
    }
}