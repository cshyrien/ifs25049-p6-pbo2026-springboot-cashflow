package org.delcom.ifs25049springbootcashflow.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25049springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25049springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25049springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25049springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OpenAiFinanceServiceTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private HttpServer server;
    private String serverUrl;
    private String mockResponseBody;
    private int mockResponseCode;
    private String lastAuthorization;
    private String lastRequestBody;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/chat/completions", exchange -> {
            lastAuthorization = exchange.getRequestHeaders().getFirst("Authorization");
            lastRequestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] bytes = mockResponseBody != null ? mockResponseBody.getBytes(StandardCharsets.UTF_8) : new byte[0];
            exchange.sendResponseHeaders(mockResponseCode, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        serverUrl = "http://localhost:" + server.getAddress().getPort();
        mockResponseCode = 200;
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    /** Membungkus konten model ke format respons chat completions; tanda petik tunggal menjadi ganda. */
    private static String chat(String content) {
        String json = content.replace('\'', '"');
        return MAPPER.writeValueAsString(
                Map.of("choices", List.of(Map.of("message", Map.of("content", json)))));
    }

    @Test
    void generatesTransactionsSuccessfully() throws Exception {
        mockResponseBody = chat("[{'description':'Gaji bulanan','amount':5000000,'type':'INCOME'},"
                + "{'description':'Makan siang','amount':25000,'type':'EXPENSE'}]");

        OpenAiFinanceService service = new OpenAiFinanceService(serverUrl, "valid-key", "test-model");
        List<AiGeneratedTransaction> result = service.generateTransactions("Gajian lalu makan");

        assertEquals(2, result.size());
        assertEquals("Gaji bulanan", result.get(0).description());
        assertEquals(5000000L, result.get(0).amount());
        assertEquals(TransactionType.INCOME, result.get(0).type());
        assertEquals("Makan siang", result.get(1).description());
        assertEquals(TransactionType.EXPENSE, result.get(1).type());

        assertEquals("Bearer valid-key", lastAuthorization);
        assertTrue(lastRequestBody.contains("test-model"));
        assertTrue(lastRequestBody.contains("Gajian lalu makan"));
    }

    @Test
    void parsesLenientlyAndSkipsInvalidItems() throws Exception {
        mockResponseBody = chat("```json\n["
                + "{'description':'A','amount':'15000','type':'pemasukan'},"
                + "{'description':'B','amount':20000,'type':'Pengeluaran'},"
                + "{'amount':1,'type':'INCOME'},"
                + "{'description':'  ','amount':1,'type':'INCOME'},"
                + "{'description':'C','amount':1,'type':'LAINNYA'},"
                + "{'description':'D','amount':1},"
                + "{'description':'E','type':'INCOME'},"
                + "{'description':'F','amount':'abc','type':'INCOME'},"
                + "{'description':'G','amount':0,'type':'INCOME'},"
                + "{'description':'H','amount':-5,'type':'EXPENSE'},"
                + "{'description':'I','amount':1000,'type':'EXPENSE'}"
                + "]\n```");

        OpenAiFinanceService service = new OpenAiFinanceService(serverUrl + "/", "valid-key", "   ");
        List<AiGeneratedTransaction> result = service.generateTransactions("Catatan");

        assertEquals(3, result.size());
        assertEquals("A", result.get(0).description());
        assertEquals(15000L, result.get(0).amount());
        assertEquals(TransactionType.INCOME, result.get(0).type());
        assertEquals("B", result.get(1).description());
        assertEquals(TransactionType.EXPENSE, result.get(1).type());
        assertEquals("I", result.get(2).description());
        assertTrue(lastRequestBody.contains("gpt-4o-mini"));
    }

    @Test
    void handlesCodeFenceWithoutNewlineAndWithoutClosingFence() throws Exception {
        mockResponseBody = chat("```[{'description':'Inline','amount':100,'type':'INCOME'}]");

        OpenAiFinanceService service = new OpenAiFinanceService(serverUrl, "valid-key", "model");
        List<AiGeneratedTransaction> result = service.generateTransactions("Catatan");
        assertEquals(1, result.size());
        assertEquals("Inline", result.get(0).description());
    }

    @Test
    void handlesCodeFenceWithoutNewlineWithClosingFence() throws Exception {
        mockResponseBody = chat("```[{'description':'Inline 2','amount':100,'type':'EXPENSE'}]```");

        OpenAiFinanceService service = new OpenAiFinanceService(serverUrl, "valid-key", "model");
        List<AiGeneratedTransaction> result = service.generateTransactions("Catatan");
        assertEquals(1, result.size());
        assertEquals("Inline 2", result.get(0).description());
    }

    @Test
    void handlesEndpointAlreadyEndingWithChatCompletionsAndNullModel() throws Exception {
        mockResponseBody = chat("[{'description':'Todo','amount':50,'type':'INCOME'}]");

        OpenAiFinanceService service = new OpenAiFinanceService(serverUrl + "/chat/completions", "valid-key", null);
        assertEquals(1, service.generateTransactions("Catatan").size());
    }

    @Test
    void rejectsInvalidInputs() {
        OpenAiFinanceService service = new OpenAiFinanceService("http://localhost", "valid-key", "model");
        assertThrows(ValidationException.class, () -> service.generateTransactions(null));
        assertThrows(ValidationException.class, () -> service.generateTransactions("   "));

        OpenAiFinanceService nullEndpoint = new OpenAiFinanceService(null, "valid-key", "model");
        assertThrows(ValidationException.class, () -> nullEndpoint.generateTransactions("Prompt"));

        OpenAiFinanceService blankEndpoint = new OpenAiFinanceService("   ", "valid-key", "model");
        assertThrows(ValidationException.class, () -> blankEndpoint.generateTransactions("Prompt"));

        OpenAiFinanceService nullKey = new OpenAiFinanceService("http://localhost", null, "model");
        assertThrows(ValidationException.class, () -> nullKey.generateTransactions("Prompt"));

        OpenAiFinanceService blankKey = new OpenAiFinanceService("http://localhost", "   ", "model");
        assertThrows(ValidationException.class, () -> blankKey.generateTransactions("Prompt"));
    }

    @Test
    void throwsOnHttpError() {
        mockResponseCode = 500;
        mockResponseBody = "Internal Server Error";

        OpenAiFinanceService service = new OpenAiFinanceService(serverUrl, "valid-key", "test-model");
        DomainException ex = assertThrows(DomainException.class, () -> service.generateTransactions("Catatan"));
        assertNotNull(ex.getMessage());
        assertTrue(ex.getMessage().contains("500"));
    }

    @Test
    void throwsOnMissingChoicesOrEmptyContent() {
        OpenAiFinanceService service = new OpenAiFinanceService(serverUrl, "valid-key", "test-model");

        mockResponseBody = "{}";
        assertThrows(DomainException.class, () -> service.generateTransactions("Catatan"));

        mockResponseBody = "{\"choices\": []}";
        assertThrows(DomainException.class, () -> service.generateTransactions("Catatan"));

        mockResponseBody = "{\"choices\": [{}]}";
        assertThrows(DomainException.class, () -> service.generateTransactions("Catatan"));

        mockResponseBody = "{\"choices\": [{\"message\": {}}]}";
        assertThrows(DomainException.class, () -> service.generateTransactions("Catatan"));
    }

    @Test
    void throwsWhenContentIsNotJsonArrayOrHasNoValidItems() {
        OpenAiFinanceService service = new OpenAiFinanceService(serverUrl, "valid-key", "test-model");

        mockResponseBody = chat("{'single':1}");
        assertThrows(DomainException.class, () -> service.generateTransactions("Catatan"));

        mockResponseBody = chat("[{'description':'','amount':10,'type':'INCOME'}]");
        assertThrows(DomainException.class, () -> service.generateTransactions("Catatan"));

        mockResponseBody = chat("bukan json sama sekali");
        assertThrows(DomainException.class, () -> service.generateTransactions("Catatan"));

        mockResponseBody = "respon bukan json";
        assertThrows(DomainException.class, () -> service.generateTransactions("Catatan"));
    }

    @Test
    void handlesHttpClientExceptions() throws Exception {
        HttpClient mockClient = mock(HttpClient.class);
        when(mockClient.send(any(HttpRequest.class), any()))
                .thenThrow(new IOException("Connection refused"));

        OpenAiFinanceService service =
                new OpenAiFinanceService("http://localhost:1234", "key", "model", mockClient, new ObjectMapper());
        assertThrows(DomainException.class, () -> service.generateTransactions("Prompt"));

        when(mockClient.send(any(HttpRequest.class), any()))
                .thenThrow(new InterruptedException("Interrupted"));
        assertThrows(DomainException.class, () -> service.generateTransactions("Prompt"));
        // Bersihkan flag interrupt yang diset ulang oleh service agar tidak bocor ke tes lain.
        assertTrue(Thread.interrupted());
    }

    @Test
    void handlesSerializationError() {
        ObjectMapper mockMapper = mock(ObjectMapper.class);
        when(mockMapper.writeValueAsString(any())).thenThrow(new RuntimeException("Serialization failure"));

        OpenAiFinanceService service =
                new OpenAiFinanceService("http://localhost:1234", "key", "model", HttpClient.newHttpClient(), mockMapper);
        assertThrows(DomainException.class, () -> service.generateTransactions("Prompt"));
    }
}
