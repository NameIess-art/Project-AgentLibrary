package librarymanagementsystem.agent;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LibraryAgentControllerTests {
    private MockMvc mockMvc;
    private LibraryAgentService libraryAgentService;

    @BeforeEach
    void setUp() {
        libraryAgentService = mock(LibraryAgentService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new LibraryAgentController(libraryAgentService)).build();
    }

    @Test
    void shouldReturnAgentChatResponse() throws Exception {
        when(libraryAgentService.chat(any())).thenReturn(new AgentChatResponse("s1", "ok", "QUERY", null));

        mockMvc.perform(post("/agent/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId": "s1",
                                  "message": "查询 Java"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value("s1"))
                .andExpect(jsonPath("$.answer").value("ok"))
                .andExpect(jsonPath("$.action").value("QUERY"));
    }
}
