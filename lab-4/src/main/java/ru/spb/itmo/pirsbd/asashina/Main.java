package ru.spb.itmo.pirsbd.asashina;

import com.openai.client.okhttp.OpenAIOkHttpClient;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.protobuf.services.ProtoReflectionServiceV1;
import ru.spb.itmo.pirsbd.asashina.api.OpenAIApi;
import ru.spb.itmo.pirsbd.asashina.repository.ImageSearchRepository;
import ru.spb.itmo.pirsbd.asashina.service.ImageSearchService;
import ru.spb.itmo.pirsbd.asashina.storage.ProductStorage;

import java.io.IOException;
import java.util.logging.Logger;

public class Main {

    private static final Logger log = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) throws IOException, InterruptedException {
        var storage = new ProductStorage();
        var openAiApi = new OpenAIApi(OpenAIOkHttpClient.fromEnv());
        var repository = new ImageSearchRepository(storage, openAiApi);

        Server server = ServerBuilder
                .forPort(8080)
                .addService(new ImageSearchService(repository))
                .addService(ProtoReflectionServiceV1.newInstance())
                .build();

        server.start();
        log.info("Server started, listening on 8080");
        server.awaitTermination();
    }

}