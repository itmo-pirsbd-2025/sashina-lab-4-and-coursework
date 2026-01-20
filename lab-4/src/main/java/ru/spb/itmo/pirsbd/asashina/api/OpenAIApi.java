package ru.spb.itmo.pirsbd.asashina.api;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.embeddings.EmbeddingCreateParams;

public class OpenAIApi {

    private static final String MODEL_NAME = "text-embedding-3-large";

    private final OpenAIClient openAIClient = OpenAIOkHttpClient.fromEnv();

    public double[] getEmbedding(byte[] imageBytes) {
        var params = EmbeddingCreateParams.builder()
                .encodingFormat(EmbeddingCreateParams.EncodingFormat.FLOAT)
                .input(new String(imageBytes))
                .model(MODEL_NAME)
                .build();
        try {
            var response = openAIClient.embeddings().create(params);
            if (response.data().isEmpty()) {
                throw new RuntimeException("Embedding created with empty response");
            }
            return response.data()
                    .getFirst()
                    .embedding()
                    .stream()
                    .mapToDouble(i -> i)
                    .toArray();
        } catch (Exception e) {
            throw new RuntimeException("Something went wrong while try to get the embedding", e);
        }
    }

}
