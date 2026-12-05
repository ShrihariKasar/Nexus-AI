package com.nexus.chat.controller;

import com.nexus.chat.dto.ChatDto;
import com.nexus.chat.entity.ChatMessageRole;
import com.nexus.chat.service.ChatService;
import com.nexus.common.exception.GlobalExceptionHandler;
import com.nexus.security.CorsProperties;
import com.nexus.security.JwtAuthenticationFilter;
import com.nexus.security.JwtProperties;
import com.nexus.security.JwtService;
import com.nexus.security.NexusUserPrincipal;
import com.nexus.security.RestAccessDeniedHandler;
import com.nexus.security.RestAuthenticationEntryPoint;
import com.nexus.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ChatController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        GlobalExceptionHandler.class,
        ChatControllerTest.TestPropsConfig.class
})
@ImportAutoConfiguration(SecurityAutoConfiguration.class)
@TestPropertySource(properties = {
        "nexus.security.jwt.secret=nexus-test-secret-key-at-least-32-bytes-long-12345",
        "nexus.security.jwt.issuer=nexus-api",
        "nexus.security.jwt.access-token-expiration=PT15M",
        "nexus.security.jwt.refresh-token-expiration=P7D",
        "nexus.security.cors.allowed-origins=http://localhost:5173",
        "nexus.security.cors.allowed-methods=GET,POST,PUT,DELETE",
        "nexus.security.cors.allowed-headers=Authorization,Content-Type",
        "nexus.security.cors.exposed-headers=X-Correlation-ID",
        "nexus.security.cors.allow-credentials=true",
        "nexus.security.cors.max-age=3600",
        "springdoc.api-docs.enabled=false"
})
class ChatControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private ChatService chatService;

    private String token() {
        return jwtService.generateAccessToken(
                new NexusUserPrincipal(UUID.randomUUID(), "alex@nexus.ai", "", null, true)
        );
    }

    @Test
    void shouldListConversationsWhenAuthenticated() throws Exception {
        UUID convId = UUID.randomUUID();
        when(chatService.listConversations()).thenReturn(List.of(
                new ChatDto.ConversationResponse(convId, "New Conversation", null, Instant.now(), Instant.now())
        ));

        mockMvc.perform(get("/api/v1/chat/conversations")
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(convId.toString()));
    }

    @Test
    void shouldCreateConversationAndReturn201() throws Exception {
        UUID convId = UUID.randomUUID();
        when(chatService.createConversation(any())).thenReturn(
                new ChatDto.ConversationResponse(convId, "New Conversation", null, Instant.now(), Instant.now())
        );

        mockMvc.perform(post("/api/v1/chat/conversations")
                        .header("Authorization", "Bearer " + token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.title").value("New Conversation"));
    }

    @Test
    void shouldSendMessageAndReturnAssistantReply() throws Exception {
        UUID convId = UUID.randomUUID();
        UUID msgId = UUID.randomUUID();
        when(chatService.sendMessage(eq(convId), any())).thenReturn(
                new ChatDto.ChatMessageResponse(
                        msgId, convId, ChatMessageRole.ASSISTANT, "Your message has been recorded.", List.of(), Instant.now()
                )
        );

        mockMvc.perform(post("/api/v1/chat/conversations/" + convId + "/messages")
                        .header("Authorization", "Bearer " + token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"hello\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.role").value("ASSISTANT"))
                .andExpect(jsonPath("$.data.content").value("Your message has been recorded."));
    }

    @Test
    void shouldRenameConversationOnBothRoutes() throws Exception {
        UUID convId = UUID.randomUUID();
        when(chatService.renameConversation(eq(convId), any())).thenReturn(
                new ChatDto.ConversationResponse(convId, "Renamed Chat", null, Instant.now(), Instant.now())
        );

        mockMvc.perform(patch("/api/v1/chat/conversations/" + convId)
                        .header("Authorization", "Bearer " + token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Renamed Chat\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Renamed Chat"));

        mockMvc.perform(patch("/api/v1/conversations/" + convId)
                        .header("Authorization", "Bearer " + token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Renamed Chat\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Renamed Chat"));
    }

    @Test
    void shouldDeleteIndividualConversationOnBothRoutes() throws Exception {
        UUID convId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/chat/conversations/" + convId)
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/v1/conversations/" + convId)
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isNoContent());

        verify(chatService, org.mockito.Mockito.times(2)).deleteConversation(convId);
    }

    @Test
    void shouldDeleteAllConversationsOnBothRoutes() throws Exception {
        when(chatService.deleteAllConversations()).thenReturn(3);

        mockMvc.perform(delete("/api/v1/chat/conversations")
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.deletedCount").value(3));

        mockMvc.perform(delete("/api/v1/conversations")
                        .header("Authorization", "Bearer " + token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deletedCount").value(3));
    }

    @Test
    void shouldRejectUnauthenticatedStreamRequest() throws Exception {
        UUID convId = UUID.randomUUID();
        mockMvc.perform(post("/api/v1/chat/conversations/" + convId + "/messages/stream")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"hello\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAcceptAuthenticatedStreamRequest() throws Exception {
        UUID convId = UUID.randomUUID();
        SseEmitter emitter = new SseEmitter();
        emitter.complete();
        when(chatService.streamMessage(eq(convId), any())).thenReturn(emitter);

        mockMvc.perform(post("/api/v1/chat/conversations/" + convId + "/messages/stream")
                        .header("Authorization", "Bearer " + token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"hello\"}"))
                .andExpect(status().isOk());
    }

    @TestConfiguration
    @EnableConfigurationProperties({JwtProperties.class, CorsProperties.class})
    static class TestPropsConfig {
    }
}
