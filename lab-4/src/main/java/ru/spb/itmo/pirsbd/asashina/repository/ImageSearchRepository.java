package ru.spb.itmo.pirsbd.asashina.repository;

import ru.spb.itmo.pirsbd.asashina.api.OpenAIApi;
import ru.spb.itmo.pirsbd.asashina.image.search.Product;
import ru.spb.itmo.pirsbd.asashina.image.search.SearchRequest;
import ru.spb.itmo.pirsbd.asashina.image.search.UploadProductRequest;
import ru.spb.itmo.pirsbd.asashina.storage.ProductStorage;

import java.util.List;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class ImageSearchRepository {

    private final ProductStorage productStorage;
    private final OpenAIApi openAIApi;

    private final ReadWriteLock rwLock = new ReentrantReadWriteLock();
    private final Lock readLock = rwLock.readLock();
    private final Lock writeLock = rwLock.writeLock();

    public ImageSearchRepository(ProductStorage productStorage, OpenAIApi openAIApi) {
        this.productStorage = productStorage;
        this.openAIApi = openAIApi;
    }

    public String saveProduct(UploadProductRequest uploadProductRequest) {
        var embedding = openAIApi.getEmbedding(uploadProductRequest.getImageData().toByteArray());
        writeLock.lock();
        try {
            return productStorage.saveProduct(uploadProductRequest, embedding);
        } finally {
            writeLock.unlock();
        }
    }

    public List<Product> findProducts(SearchRequest searchRequest) {
        var embedding = openAIApi.getEmbedding(searchRequest.getImageData().toByteArray());
        readLock.lock();
        try {
            return productStorage.findProducts(embedding, searchRequest.getMaxResults());
        } finally {
            readLock.unlock();
        }
    }
}
