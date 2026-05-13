package librarymanagementsystem.agent;

public class AgentSessionContext {
    private Integer pendingDeleteBookId;
    private String pendingDeleteBookName;

    public Integer getPendingDeleteBookId() {
        return pendingDeleteBookId;
    }

    public String getPendingDeleteBookName() {
        return pendingDeleteBookName;
    }

    public void setPendingDelete(Integer pendingDeleteBookId, String pendingDeleteBookName) {
        this.pendingDeleteBookId = pendingDeleteBookId;
        this.pendingDeleteBookName = pendingDeleteBookName;
    }

    public void clearPendingDelete() {
        this.pendingDeleteBookId = null;
        this.pendingDeleteBookName = null;
    }
}
