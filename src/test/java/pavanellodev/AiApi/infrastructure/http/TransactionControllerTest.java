package pavanellodev.AiApi.infrastructure.http;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import pavanellodev.AiApi.application.ListTransactionsByCategoryUseCase;
import pavanellodev.AiApi.application.PersistTransactionUseCase;
import pavanellodev.AiApi.application.input.PersistTransactionInput;
import pavanellodev.AiApi.application.output.TransactionOutput;
import pavanellodev.AiApi.domain.Category;

import java.nio.charset.StandardCharsets;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TransactionControllerTest {
    @Mock
    private PersistTransactionUseCase persistTransactionUseCase;
    @Mock
    private ListTransactionsByCategoryUseCase listTransactionsByCategoryUseCase;
    @Mock
    private TranscriptionModel transcriptionModel;
    @Mock(answer = Answers.RETURNS_SELF)
    private ChatClient.Builder chatClientBuilder;
    @Mock
    private ChatClient chatClient;
    @Mock
    private TextToSpeechModel textToSpeechModel;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() throws Exception {
        when(chatClientBuilder.build()).thenReturn(chatClient);

        var controller = new TransactionController(
                persistTransactionUseCase,
                listTransactionsByCategoryUseCase,
                transcriptionModel,
                new ByteArrayResource("test prompt".getBytes(StandardCharsets.UTF_8)),
                chatClientBuilder,
                textToSpeechModel);

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void shouldRejectTransactionWhenDescriptionIsBlank() throws Exception {
        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"","category":"GROCERIES","amount":100}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Invalid request"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("One or more fields are invalid"))
                .andExpect(jsonPath("$.instance").value("/transactions"))
                .andExpect(jsonPath("$.errors.description").value("must not be blank"));

        verifyNoInteractions(persistTransactionUseCase);
    }

    @Test
    void shouldRejectTransactionWhenCategoryIsNull() throws Exception {
        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"Mercado","category":null,"amount":100}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.category").value("must not be null"));

        verifyNoInteractions(persistTransactionUseCase);
    }

    @Test
    void shouldRejectTransactionWhenAmountIsZero() throws Exception {
        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"Mercado","category":"GROCERIES","amount":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.amount").value("must be greater than zero"));

        verifyNoInteractions(persistTransactionUseCase);
    }

    @Test
    void shouldReturnProblemDetailWhenCategoryPathVariableIsUnknown() throws Exception {
        mockMvc.perform(get("/transactions/UNKNOWN"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Invalid parameter"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Parameter 'category' has an invalid value"))
                .andExpect(jsonPath("$.instance").value("/transactions/UNKNOWN"));

        verifyNoInteractions(listTransactionsByCategoryUseCase);
    }

    @Test
    void shouldCreateTransactionWhenRequestIsValid() throws Exception {
        var input = new PersistTransactionInput("Compra no mercado", 8050, Category.GROCERIES);
        var output = new TransactionOutput(
                "73c348f7-b47d-4e70-b721-56f73a65d83c",
                "Compra no mercado",
                "GROCERIES",
                8050.0);
        when(persistTransactionUseCase.execute(input)).thenReturn(output);

        mockMvc.perform(post("/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description":"Compra no mercado","category":"GROCERIES","amount":8050}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("GROCERIES"))
                .andExpect(jsonPath("$.description").value("Compra no mercado"))
                .andExpect(jsonPath("$.amount").value(8050.0));

        verify(persistTransactionUseCase).execute(input);
    }
}
