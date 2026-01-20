package ru.spb.itmo.pirsbd.asashina.storage;

import ru.spb.itmo.pirsbd.asashina.image.search.Product;
import ru.spb.itmo.pirsbd.asashina.image.search.UploadProductRequest;

import java.util.*;

public class ProductStorage {

    private static final int MAX_PAGE_SIZE = 100;

    private final Map<String, ProductData> idToProducts = new HashMap<>();
    private final Map<String, double[]> idToEmbeddings = new HashMap<>();

    public String saveProduct(UploadProductRequest request, double[] embedding) {
        var id = UUID.randomUUID().toString();
        var product = new ProductData(id, request.getName(), request.getDescription(), request.getPrice());;
        idToProducts.put(id, product);
        idToEmbeddings.put(id, embedding);
        return id;
    }

    public List<Product> findProducts(double[] embedding, int limit) {
        List<Product> results = new ArrayList<>();
        for (var entry : idToEmbeddings.entrySet()) {
            var similarity = cosSimilarity(embedding, entry.getValue());
            var productData = idToProducts.get(entry.getKey());
            results.add(fromDataToProduct(productData, similarity));
        }
        return results.stream()
                .sorted((a, b) -> Double.compare(b.getSimilarityScore(), a.getSimilarityScore()))
                .limit(limit == 0 ? MAX_PAGE_SIZE : limit)
                .toList();
    }

    private static double cosSimilarity(double[] a, double[] b) {
        var dotProduct = 0.0d;
        var normA = 0.0d;
        var normB = 0.0d;

        for (var i = 0; i < a.length; i++) {
            dotProduct += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }

        return (dotProduct / (Math.sqrt(normA) * Math.sqrt(normB)));
    }

    private static Product fromDataToProduct(ProductData productData, double similarity) {
        return Product.newBuilder()
                .setId(productData.getId())
                .setName(productData.getName())
                .setDescription(productData.getDescription())
                .setPrice(productData.getPrice())
                .setSimilarityScore(similarity)
                .build();
    }

}
