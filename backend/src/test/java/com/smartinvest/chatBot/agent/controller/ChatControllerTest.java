
package com.smartinvest.chatBot.agent.controller;
import java.util.UUID;

import com.smartinvest.chatBot.common.exception.ConversationNotFoundException;
import com.smartinvest.chatBot.agent.dto.ChatResponse;
import com.smartinvest.chatBot.agent.dto.ChatResponse.Status;
import com.smartinvest.chatBot.agent.service.ChatService;
import com.smartinvest.chatBot.common.exception.GlobalExceptionHandler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;

import static org.springframework.test.web.servlet
        .request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet
        .result.MockMvcResultMatchers.*;

class ChatControllerTest {

    private ChatService chatService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {

        chatService = mock(ChatService.class);

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new ChatController(chatService))
                .setControllerAdvice(
                        new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturnSuccessfulResponse() throws Exception {

        when(chatService.chat(null,"Tell me about OPP-101"))
                .thenReturn(new ChatResponse(
                        "Investment details",
                        Status.OK));

        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {"message":"Tell me about OPP-101"}
                    """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OK"))
                .andExpect(jsonPath("$.message")
                        .value("Investment details"));
    }

    @Test
    void shouldReturnBadRequestForBlockedInput()
            throws Exception {

        when(chatService.chat(null," "))
                .thenReturn(new ChatResponse(
                        "Please enter a question.",
                        Status.BLOCKED));

        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {"message":" "}
                    """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status")
                        .value("BLOCKED"));
    }

    @Test
    void shouldReturn503WhenAiIsUnavailable()
            throws Exception {

        when(chatService.chat(null,"Hello"))
                .thenReturn(new ChatResponse(
                        "Temporarily unavailable",
                        Status.UNAVAILABLE));

        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {"message":"Hello"}
                    """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status")
                        .value("UNAVAILABLE"));
    }

    @Test
    void shouldRejectMalformedJson() throws Exception {

        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(chatService);
    }
    @Test
    void shouldAcceptExistingConversationId() throws Exception {

        UUID id = UUID.randomUUID();

        when(chatService.chat(id, "Follow-up question"))
                .thenReturn(new ChatResponse(
                        "Follow-up answer",
                        Status.OK,
                        id));

        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                  "conversationId": "%s",
                  "message": "Follow-up question"
                }
                """.formatted(id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OK"))
                .andExpect(jsonPath("$.conversationId")
                        .value(id.toString()));

        verify(chatService).chat(id, "Follow-up question");
    }

    @Test
    void shouldReturn404ForUnknownConversation() throws Exception {

        UUID id = UUID.randomUUID();

        when(chatService.chat(id, "Hello"))
                .thenThrow(new ConversationNotFoundException(id));

        mockMvc.perform(post("/api/v1/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                {
                  "conversationId": "%s",
                  "message": "Hello"
                }
                """.formatted(id)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("CONVERSATION_NOT_FOUND"));
    }
}
