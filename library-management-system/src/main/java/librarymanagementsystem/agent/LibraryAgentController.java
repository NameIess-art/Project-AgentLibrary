package librarymanagementsystem.agent;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/agent")
public class LibraryAgentController {
    private final LibraryAgentService libraryAgentService;

    public LibraryAgentController(LibraryAgentService libraryAgentService) {
        this.libraryAgentService = libraryAgentService;
    }

    @PostMapping("/chat")
    public AgentChatResponse chat(@RequestBody AgentChatRequest request) {
        return libraryAgentService.chat(request);
    }
}
