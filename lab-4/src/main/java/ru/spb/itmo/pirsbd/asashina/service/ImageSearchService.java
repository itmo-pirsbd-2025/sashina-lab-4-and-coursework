package ru.spb.itmo.pirsbd.asashina.service;

import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import ru.spb.itmo.pirsbd.asashina.image.search.*;
import ru.spb.itmo.pirsbd.asashina.repository.ImageSearchRepository;
import ru.spb.itmo.pirsbd.asashina.validator.SearchRequestValidator;
import ru.spb.itmo.pirsbd.asashina.validator.UploadProductRequestValidator;

public class ImageSearchService extends ImageSearchServiceGrpc.ImageSearchServiceImplBase {

    private final ImageSearchRepository imageSearchRepository;

    public ImageSearchService(ImageSearchRepository imageSearchRepository) {
        this.imageSearchRepository = imageSearchRepository;
    }

    @Override
    public void searchByImage(SearchRequest request, StreamObserver<SearchResponse> responseObserver) {
        try {
            var validationResult = SearchRequestValidator.validate(request);
            if (!validationResult.isEmpty()) {
                responseObserver.onError(
                        Status.INVALID_ARGUMENT
                                .withDescription("Validation failed: " + String.join(", ", validationResult))
                                .asRuntimeException());
                return;
            }

            var products = imageSearchRepository.findProducts(request);
            responseObserver.onNext(SearchResponse.newBuilder().addAllProducts(products).build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(
                    Status.INTERNAL
                            .withDescription("Search failed: " + e.getMessage())
                            .asRuntimeException());
        }
    }

    @Override
    public void uploadProduct(UploadProductRequest request, StreamObserver<UploadProductResponse> responseObserver) {
        try {
            var validationResult = UploadProductRequestValidator.validate(request);
            if (!validationResult.isEmpty()) {
                responseObserver.onError(
                        Status.INVALID_ARGUMENT
                                .withDescription("Validation failed: " + String.join(", ", validationResult))
                                .asRuntimeException());
                return;
            }

            var id = imageSearchRepository.saveProduct(request);
            responseObserver.onNext(UploadProductResponse.newBuilder().setId(id).build());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(
                    Status.INTERNAL
                            .withDescription("Upload failed: " + e.getMessage())
                            .asRuntimeException());
        }
    }
}
