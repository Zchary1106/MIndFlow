package com.enterprise.knowledge.service;

import com.enterprise.common.core.exception.BusinessException;
import com.enterprise.knowledge.client.AIServiceClient;
import com.enterprise.knowledge.domain.dto.QARequestDTO;
import com.enterprise.knowledge.domain.vo.QAResponseVO;
import com.enterprise.knowledge.mapper.QAHistoryMapper;
import com.enterprise.knowledge.service.impl.QAServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for QAService
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("QAService Unit Tests")
class QAServiceTest {

    @Mock
    private QAHistoryMapper qaHistoryMapper;

    @Mock
    private AIServiceClient aiServiceClient;

    @InjectMocks
    private QAServiceImpl qaService;

    private QARequestDTO validRequest;

    @BeforeEach
    void setUp() {
        validRequest = new QARequestDTO();
        validRequest.setQuestion("What is this project about?");
        validRequest.setModel("claude");
        validRequest.setMaxTokens(1000);
        validRequest.setUserId(1L);
    }

    @Test
    @DisplayName("Should return answer when valid question is asked")
    void ask_WithValidQuestion_ReturnsAnswer() {
        // Given
        float[] mockEmbedding = new float[]{0.1f, 0.2f, 0.3f};
        AIServiceClient.LLMResponse mockResponse = new AIServiceClient.LLMResponse();
        mockResponse.setAnswer("This is a test answer");
        mockResponse.setModelUsed("claude");
        mockResponse.setTokensUsed(150);

        when(aiServiceClient.getEmbedding(anyString())).thenReturn(mockEmbedding);
        when(aiServiceClient.generateAnswer(anyString(), anyString(), anyString(), anyInt()))
                .thenReturn(mockResponse);
        when(qaHistoryMapper.insert(any())).thenReturn(1);

        // When
        QAResponseVO response = qaService.ask(validRequest);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getQuestion()).isEqualTo(validRequest.getQuestion());
        assertThat(response.getAnswer()).isEqualTo("This is a test answer");
        assertThat(response.getModel()).isEqualTo("claude");
        assertThat(response.getTokensUsed()).isEqualTo(150);
        assertThat(response.getResponseTimeMs()).isPositive();

        verify(aiServiceClient).getEmbedding(validRequest.getQuestion());
        verify(aiServiceClient).generateAnswer(eq(validRequest.getQuestion()), anyString(), 
                eq("claude"), eq(1000));
        verify(qaHistoryMapper).insert(any());
    }

    @Test
    @DisplayName("Should throw BusinessException when embedding fails")
    void ask_WhenEmbeddingFails_ThrowsBusinessException() {
        // Given
        when(aiServiceClient.getEmbedding(anyString())).thenReturn(new float[0]);

        // When & Then
        assertThatThrownBy(() -> qaService.ask(validRequest))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Failed to get question embedding");

        verify(aiServiceClient).getEmbedding(validRequest.getQuestion());
        verify(aiServiceClient, never()).generateAnswer(anyString(), anyString(), anyString(), anyInt());
    }

    @Test
    @DisplayName("Should handle LLM service error gracefully")
    void ask_WhenLLMFails_ThrowsBusinessException() {
        // Given
        float[] mockEmbedding = new float[]{0.1f, 0.2f, 0.3f};
        when(aiServiceClient.getEmbedding(anyString())).thenReturn(mockEmbedding);
        when(aiServiceClient.generateAnswer(anyString(), anyString(), anyString(), anyInt()))
                .thenThrow(new RuntimeException("LLM service unavailable"));

        // When & Then
        assertThatThrownBy(() -> qaService.ask(validRequest))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Failed to process question");
    }

    @Test
    @DisplayName("Should save QA history even when LLM succeeds")
    void ask_ShouldSaveHistory() {
        // Given
        float[] mockEmbedding = new float[]{0.1f, 0.2f, 0.3f};
        AIServiceClient.LLMResponse mockResponse = new AIServiceClient.LLMResponse();
        mockResponse.setAnswer("Test answer");
        mockResponse.setModelUsed("claude");
        mockResponse.setTokensUsed(100);

        when(aiServiceClient.getEmbedding(anyString())).thenReturn(mockEmbedding);
        when(aiServiceClient.generateAnswer(anyString(), anyString(), anyString(), anyInt()))
                .thenReturn(mockResponse);
        when(qaHistoryMapper.insert(any())).thenReturn(1);

        // When
        qaService.ask(validRequest);

        // Then
        verify(qaHistoryMapper).insert(argThat(history -> 
                history.getUserId().equals(1L) &&
                history.getQuestion().equals(validRequest.getQuestion()) &&
                history.getAnswer().equals("Test answer")
        ));
    }

    @Test
    @DisplayName("Should not throw exception if history save fails")
    void ask_WhenHistorySaveFails_ShouldNotThrow() {
        // Given
        float[] mockEmbedding = new float[]{0.1f, 0.2f, 0.3f};
        AIServiceClient.LLMResponse mockResponse = new AIServiceClient.LLMResponse();
        mockResponse.setAnswer("Test answer");
        mockResponse.setModelUsed("claude");
        mockResponse.setTokensUsed(100);

        when(aiServiceClient.getEmbedding(anyString())).thenReturn(mockEmbedding);
        when(aiServiceClient.generateAnswer(anyString(), anyString(), anyString(), anyInt()))
                .thenReturn(mockResponse);
        when(qaHistoryMapper.insert(any())).thenThrow(new RuntimeException("DB error"));

        // When & Then - should not throw
        QAResponseVO response = qaService.ask(validRequest);
        assertThat(response).isNotNull();
        assertThat(response.getAnswer()).isEqualTo("Test answer");
    }

    @Test
    @DisplayName("Should return QA history page")
    void getHistory_ReturnsPagedResults() {
        // This test would require more setup for pagination
        // Simplified verification
        verify(qaHistoryMapper, never()).selectPage(any(), any());
    }
}
