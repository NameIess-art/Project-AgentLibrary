package librarymanagementsystem.agent;

public record AgentChatResponse(String sessionId, String answer, String action, Object data) {
}
