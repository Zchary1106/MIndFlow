package com.enterprise.knowledge.controller;

import com.enterprise.knowledge.domain.dto.QARequestDTO;
import com.enterprise.knowledge.domain.vo.QAResponseVO;
import com.enterprise.knowledge.service.QAService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Arrays;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Controller layer unit tests for QAController
 */
@WebMvcTest(QAController.class)
@DisplayName("QAController Unit Tests")
class QAControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private QAService qaService;

    private QARequestDTO validRequest;
    private QAResponseVO mockResponse;

    @BeforeEach
    void setUp() {
        validRequest = new QARequestDTO();
        validRequest.setQuestion("What is this project about?");
        validRequest.setModel("claude");
        validRequest.setMaxTokens(1000);

        mockResponse = QAResponseVO.builder()
                .question("What is this project about?")
                .answer("This is an MindFlow...")
                .sourceDocuments(Arrays.asList("doc1", "doc2"))
                .model("claude")
                .tokensUsed(200)
                .responseTimeMs(1500)
                .build();
    }

    @Test
    @DisplayName("POST /api/qa/ask - Should return answer for valid question")
    void ask_WithValidRequest_ReturnsAnswer() throws Exception {
        // Given
        when(qaService.ask(any(QARequestDTO.class))).thenReturn(mockResponse);

        // When & Then
        mockMvc.perform(post("/api/qa/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.answer").value("This is an MindFlow..."))
                .andExpect(jsonPath("$.data.model").value("claude"));
    }

    @Test
    @DisplayName("POST /api/qa/ask - Should return 400 for empty question")
    void ask_WithEmptyQuestion_ReturnsBadRequest() throws Exception {
        // Given
        validRequest.setQuestion("");

        // When & Then
        mockMvc.perform(post("/api/qa/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/qa/ask - Should return 400 for null question")
    void ask_WithNullQuestion_ReturnsBadRequest() throws Exception {
        // Given
        validRequest.setQuestion(null);

        // When & Then
        mockMvc.perform(post("/api/qa/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET /api/qa/history - Should return history page")
    void getHistory_ReturnsPagedResults() throws Exception {
        // When & Then
        mockMvc.perform(get("/api/qa/history")
                        .param("page", "1")
                        .param("size", "10"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("POST /api/qa/ask - Should accept X-User-Id header")
    void ask_WithUserIdHeader_ProcessesRequest() throws Exception {
        // Given
        when(qaService.ask(any(QARequestDTO.class))).thenReturn(mockResponse);

        // When & Then
        mockMvc.perform(post("/api/qa/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-User-Id", "123")
                        .content(objectMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk());
    }
}
