package ru.spb.itmo.pirsbd.asashina.api;

import com.openai.client.OpenAIClient;
import com.openai.models.embeddings.CreateEmbeddingResponse;
import com.openai.models.embeddings.Embedding;
import com.openai.models.embeddings.EmbeddingCreateParams;
import com.openai.models.embeddings.EmbeddingModel;
import com.openai.services.blocking.EmbeddingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;
import static ru.spb.itmo.pirsbd.asashina.api.OpenAIApi.MODEL_NAME;

@ExtendWith(MockitoExtension.class)
class OpenAIApiTest {

    @Mock
    private OpenAIClient openAIClient;

    @Mock
    private EmbeddingService embeddings;

    @Captor
    private ArgumentCaptor<EmbeddingCreateParams> paramsCaptor;

    @InjectMocks
    private OpenAIApi openAIApi;

    @Test
    void getEmbeddingHappyPathTest() {
        var imageBytes = "test image".getBytes();
        var expectedEmbedding = List.of(0.1f, 0.2f, 0.3f);
        var response = CreateEmbeddingResponse.builder()
                .data(
                        List.of(
                                Embedding.builder()
                                        .embedding(expectedEmbedding)
                                        .index(0)
                                        .build()))
                .model(MODEL_NAME)
                .usage(CreateEmbeddingResponse.Usage.builder()
                        .promptTokens(3l)
                        .totalTokens(3l)
                        .build())
                .build();
        when(openAIClient.embeddings()).thenReturn(embeddings);
        when(embeddings.create(paramsCaptor.capture())).thenReturn(response);

        var result = openAIApi.getEmbedding(imageBytes);

        assertThat(result)
                .isNotEmpty()
                .isEqualTo(new double[]{0.1f, 0.2f, 0.3f});

        var params = paramsCaptor.getValue();
        assertThat(params.encodingFormat()).isEqualTo(Optional.of(EmbeddingCreateParams.EncodingFormat.FLOAT));
        assertThat(params.input()).isEqualTo(EmbeddingCreateParams.Input.ofString(new String(imageBytes)));
        assertThat(params.model()).isEqualTo(EmbeddingModel.of(MODEL_NAME));
    }

    @Test
    void getEmbeddingFailsWithEmptyResponseTest() {
        var imageBytes = "test image".getBytes();
        var response = CreateEmbeddingResponse.builder()
                .data(List.of())
                .model(MODEL_NAME)
                .usage(CreateEmbeddingResponse.Usage.builder()
                        .promptTokens(3l)
                        .totalTokens(3l)
                        .build())
                .build();
        when(openAIClient.embeddings()).thenReturn(embeddings);
        when(embeddings.create(paramsCaptor.capture())).thenReturn(response);

        var exception = assertThrows(RuntimeException.class, () -> openAIApi.getEmbedding(imageBytes));
        assertThat(exception.getMessage()).isEqualTo("Something went wrong while try to get the embedding");
    }

    @Test
    void getEmbeddingFailsWhenApiFailsTest() {
        var imageBytes = "test image".getBytes();
        when(openAIClient.embeddings()).thenReturn(embeddings);
        when(embeddings.create(paramsCaptor.capture())).thenThrow(new RuntimeException());

        var exception = assertThrows(RuntimeException.class, () -> openAIApi.getEmbedding(imageBytes));
        assertThat(exception.getMessage()).isEqualTo("Something went wrong while try to get the embedding");
    }
}