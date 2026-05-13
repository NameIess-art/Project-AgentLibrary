package librarymanagementsystem.agent;

import librarymanagementsystem.pojo.Book;
import librarymanagementsystem.service.BookService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class LibraryAgentService {
    private static final Pattern ID_PATTERN = Pattern.compile("(?:bkId|图书ID|书籍ID|ID|id)\\s*[:：#=]?\\s*(\\d+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern CODE_PATTERN = Pattern.compile("(?:bkCode|图书条码|条码|书码|code)\\s*[:：=]?\\s*([A-Za-z0-9_-]+)", Pattern.CASE_INSENSITIVE);
    private static final String LABEL_PATTERN = "(?:bkCode|图书条码|条码|书码|code|bkName|书名|名称|bkAuthor|作者|bkPress|出版社|ISBN|isbn|分类号|分类|bkCatalog|简介|内容简介|bkBrief|价格|价钱|bkPrice|页数|bkPages|语言|bkLanguage|出版日期|出版时间|bkDatePress|数量|入库数量|quantity)";
    private static final int QUERY_LIMIT = 10;

    private final BookService bookService;
    private final Map<String, AgentSessionContext> sessions = new ConcurrentHashMap<>();

    public LibraryAgentService(BookService bookService) {
        this.bookService = bookService;
    }

    public AgentChatResponse chat(AgentChatRequest request) {
        String sessionId = StringUtils.hasText(request.sessionId()) ? request.sessionId() : UUID.randomUUID().toString();
        AgentSessionContext session = sessions.computeIfAbsent(sessionId, ignored -> new AgentSessionContext());
        String message = request.message() == null ? "" : request.message().trim();

        if (!StringUtils.hasText(message)) {
            return response(sessionId, "ASK_MORE", "请输入要处理的图书管理需求，例如：查询 Java、添加书名: Java 入门 条码: BK001，或删除 bkId: 12。", null);
        }

        if (session.getPendingDeleteBookId() != null) {
            return handlePendingDelete(sessionId, session, message);
        }

        if (isDeleteIntent(message)) {
            return handleDelete(sessionId, session, message);
        }
        if (isUpdateIntent(message)) {
            return handleUpdate(sessionId, message);
        }
        if (isAddIntent(message)) {
            return handleAdd(sessionId, message);
        }
        return handleQuery(sessionId, message);
    }

    private AgentChatResponse handleQuery(String sessionId, String message) {
        Book located = locateBook(message);
        if (located != null) {
            Map<String, Object> summary = toSummary(located);
            String answer = "找到 1 本图书：\n- ID " + summary.get("bkId")
                    + " | " + summary.get("bkCode")
                    + " | " + summary.get("bkName")
                    + " | " + summary.get("bkAuthor")
                    + " | 状态: " + summary.get("bkStatus");
            return response(sessionId, "QUERY", answer, List.of(summary));
        }

        String keyword = extractQueryKeyword(message);
        List<Book> books = StringUtils.hasText(keyword) ? bookService.searchByName(keyword) : bookService.getList();
        List<Map<String, Object>> summaries = books.stream().limit(QUERY_LIMIT).map(this::toSummary).toList();

        if (summaries.isEmpty()) {
            String target = StringUtils.hasText(keyword) ? "“" + keyword + "”" : "当前条件";
            return response(sessionId, "QUERY", "没有找到" + target + "相关的图书。", summaries);
        }

        StringBuilder answer = new StringBuilder("找到 ").append(books.size()).append(" 本相关图书");
        if (books.size() > QUERY_LIMIT) {
            answer.append("，先显示前 ").append(QUERY_LIMIT).append(" 本");
        }
        answer.append("：\n");
        for (Map<String, Object> summary : summaries) {
            answer.append("- ID ").append(summary.get("bkId"))
                    .append(" | ").append(summary.get("bkCode"))
                    .append(" | ").append(summary.get("bkName"))
                    .append(" | ").append(summary.get("bkAuthor"))
                    .append(" | 状态: ").append(summary.get("bkStatus"))
                    .append("\n");
        }
        return response(sessionId, "QUERY", answer.toString().trim(), summaries);
    }

    private AgentChatResponse handleAdd(String sessionId, String message) {
        ParsedBook parsedBook = parseBookFields(message);
        List<String> missing = new ArrayList<>();
        if (!StringUtils.hasText(parsedBook.book.getBkName())) {
            missing.add("书名");
        }
        if (!StringUtils.hasText(parsedBook.book.getBkCode())) {
            missing.add("条码");
        }
        if (!missing.isEmpty()) {
            return response(sessionId, "ASK_MORE", "新增图书还缺少：" + String.join("、", missing) + "。请补充后再发送。", null);
        }

        try {
            int quantity = parsedBook.quantity == null ? 1 : parsedBook.quantity;
            bookService.addBatch(parsedBook.book, quantity);
            return response(sessionId, "ADD", "已完成入库：" + parsedBook.book.getBkName() + "，条码 " + parsedBook.book.getBkCode() + "，数量 " + quantity + "。可到图书管理页查看结果。", toSummary(parsedBook.book));
        } catch (Exception exception) {
            return response(sessionId, "ERROR", "入库失败：" + exception.getMessage(), null);
        }
    }

    private AgentChatResponse handleUpdate(String sessionId, String message) {
        Book existing = locateBook(message);
        if (existing == null) {
            return response(sessionId, "ASK_MORE", "请提供要修改图书的 bkId 或条码，例如：修改 bkId: 12 价格: 59.9。", null);
        }

        ParsedBook parsedBook = parseBookFields(message);
        if (!parsedBook.hasUpdatableFields()) {
            return response(sessionId, "ASK_MORE", "请说明要修改的字段，例如：作者、出版社、价格、页数、分类号或简介。", toSummary(existing));
        }

        try {
            Book merged = mergeBook(existing, parsedBook.book);
            bookService.update(merged);
            return response(sessionId, "UPDATE", "已更新图书：" + merged.getBkName() + "。可到图书管理页查看结果。", toSummary(merged));
        } catch (Exception exception) {
            return response(sessionId, "ERROR", "更新失败：" + exception.getMessage(), null);
        }
    }

    private AgentChatResponse handleDelete(String sessionId, AgentSessionContext session, String message) {
        Book book = locateBook(message);
        if (book == null) {
            return response(sessionId, "ASK_MORE", "请提供要删除图书的 bkId 或条码，例如：删除 bkId: 12。", null);
        }

        session.setPendingDelete(book.getBkId(), book.getBkName());
        return response(sessionId, "CONFIRM_DELETE", "将删除图书：ID " + book.getBkId() + " | " + book.getBkCode() + " | " + book.getBkName() + "。如确认，请回复“确认删除”；如放弃，请回复“取消”。", toSummary(book));
    }

    private AgentChatResponse handlePendingDelete(String sessionId, AgentSessionContext session, String message) {
        if (message.contains("取消") || message.contains("不删")) {
            String bookName = session.getPendingDeleteBookName();
            session.clearPendingDelete();
            return response(sessionId, "CANCEL_DELETE", "已取消删除：" + bookName + "。", null);
        }
        if (message.contains("确认删除") || "确认".equals(message) || "是".equals(message)) {
            Integer bookId = session.getPendingDeleteBookId();
            String bookName = session.getPendingDeleteBookName();
            try {
                bookService.delete(bookId);
            } catch (Exception exception) {
                session.clearPendingDelete();
                return response(sessionId, "ERROR", "删除失败：" + exception.getMessage(), Map.of("bkId", bookId));
            }
            session.clearPendingDelete();
            return response(sessionId, "DELETE", "已删除图书：" + bookName + "。可到图书管理页查看结果。", Map.of("bkId", bookId));
        }
        return response(sessionId, "CONFIRM_DELETE", "当前有待确认的删除操作。回复“确认删除”执行，或回复“取消”放弃。", Map.of("bkId", session.getPendingDeleteBookId(), "bkName", session.getPendingDeleteBookName()));
    }

    private Book locateBook(String message) {
        Integer id = extractId(message);
        if (id != null) {
            return bookService.findById(id);
        }
        String code = extractCode(message);
        if (StringUtils.hasText(code)) {
            return bookService.findByCode(code);
        }
        return null;
    }

    private Book mergeBook(Book existing, Book patch) {
        Book merged = new Book();
        merged.setBkId(existing.getBkId());
        merged.setBkCode(StringUtils.hasText(patch.getBkCode()) ? patch.getBkCode() : existing.getBkCode());
        merged.setBkName(StringUtils.hasText(patch.getBkName()) ? patch.getBkName() : existing.getBkName());
        merged.setBkAuthor(StringUtils.hasText(patch.getBkAuthor()) ? patch.getBkAuthor() : existing.getBkAuthor());
        merged.setBkPress(StringUtils.hasText(patch.getBkPress()) ? patch.getBkPress() : existing.getBkPress());
        merged.setBkIsbn(StringUtils.hasText(patch.getBkIsbn()) ? patch.getBkIsbn() : existing.getBkIsbn());
        merged.setBkCatalog(StringUtils.hasText(patch.getBkCatalog()) ? patch.getBkCatalog() : existing.getBkCatalog());
        merged.setBkBrief(StringUtils.hasText(patch.getBkBrief()) ? patch.getBkBrief() : existing.getBkBrief());
        merged.setBkDatePress(patch.getBkDatePress() != null ? patch.getBkDatePress() : existing.getBkDatePress());
        merged.setBkLanguage(patch.getBkLanguage() != null ? patch.getBkLanguage() : existing.getBkLanguage());
        merged.setBkPages(patch.getBkPages() != null ? patch.getBkPages() : existing.getBkPages());
        merged.setBkPrice(patch.getBkPrice() != null ? patch.getBkPrice() : existing.getBkPrice());
        merged.setBkDateIn(existing.getBkDateIn());
        merged.setBkCover(existing.getBkCover());
        merged.setBkStatus(existing.getBkStatus());
        return merged;
    }

    private ParsedBook parseBookFields(String message) {
        Book book = new Book();
        book.setBkCode(extractValue(message, "bkCode", "图书条码", "条码", "书码", "code"));
        book.setBkName(extractValue(message, "bkName", "书名", "名称"));
        book.setBkAuthor(extractValue(message, "bkAuthor", "作者"));
        book.setBkPress(extractValue(message, "bkPress", "出版社"));
        book.setBkIsbn(extractValue(message, "ISBN", "isbn"));
        book.setBkCatalog(extractValue(message, "分类号", "分类", "bkCatalog"));
        book.setBkBrief(extractValue(message, "简介", "内容简介", "bkBrief"));
        book.setBkPrice(parseDecimal(extractValue(message, "价格", "价钱", "bkPrice")));
        book.setBkPages(parseInteger(extractValue(message, "页数", "bkPages")));
        book.setBkLanguage(parseLanguage(extractValue(message, "语言", "bkLanguage")));
        LocalDate date = parseDate(extractValue(message, "出版日期", "出版时间", "bkDatePress"));
        if (date != null) {
            book.setBkDatePress(date.atStartOfDay());
        }
        Integer quantity = parseInteger(extractValue(message, "数量", "入库数量", "quantity"));
        return new ParsedBook(book, quantity);
    }

    private String extractValue(String message, String... labels) {
        for (String label : labels) {
            Pattern pattern = Pattern.compile(
                    Pattern.quote(label) + "\\s*[:：=]\\s*(.*?)(?=\\s+" + LABEL_PATTERN + "\\s*[:：=]|[,，;；\\n]|$)",
                    Pattern.CASE_INSENSITIVE
            );
            Matcher matcher = pattern.matcher(message);
            if (matcher.find()) {
                return matcher.group(1).trim();
            }
        }
        return null;
    }

    private Integer extractId(String message) {
        Matcher matcher = ID_PATTERN.matcher(message);
        if (matcher.find()) {
            return parseInteger(matcher.group(1));
        }
        return null;
    }

    private String extractCode(String message) {
        Matcher matcher = CODE_PATTERN.matcher(message);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return null;
    }

    private String extractQueryKeyword(String message) {
        String keyword = message
                .replaceFirst("^(查询|查找|搜索|找一下|找|有没有|帮我查|帮我找)\\s*", "")
                .replace("图书", "")
                .replace("书籍", "")
                .trim();
        return keyword.isBlank() ? "" : keyword;
    }

    private boolean isAddIntent(String message) {
        return message.contains("新增") || message.contains("添加") || message.contains("入库") || message.contains("增加") || message.toLowerCase().contains("add");
    }

    private boolean isUpdateIntent(String message) {
        return message.contains("修改") || message.contains("更新") || message.contains("改成") || message.contains("改为") || message.toLowerCase().contains("update");
    }

    private boolean isDeleteIntent(String message) {
        return message.contains("删除") || message.contains("删掉") || message.contains("移除") || message.toLowerCase().contains("delete");
    }

    private Integer parseInteger(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        Matcher matcher = Pattern.compile("\\d+").matcher(value);
        return matcher.find() ? Integer.parseInt(matcher.group()) : null;
    }

    private BigDecimal parseDecimal(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        Matcher matcher = Pattern.compile("\\d+(?:\\.\\d+)?").matcher(value);
        return matcher.find() ? new BigDecimal(matcher.group()) : null;
    }

    private Integer parseLanguage(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        if (value.contains("英")) {
            return 1;
        }
        if (value.contains("其他")) {
            return 2;
        }
        if (value.contains("中")) {
            return 0;
        }
        return parseInteger(value);
    }

    private LocalDate parseDate(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        Matcher matcher = Pattern.compile("\\d{4}-\\d{1,2}-\\d{1,2}").matcher(value);
        if (!matcher.find()) {
            return null;
        }
        String[] parts = matcher.group().split("-");
        return LocalDate.of(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]), Integer.parseInt(parts[2]));
    }

    private Map<String, Object> toSummary(Book book) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("bkId", book.getBkId());
        summary.put("bkCode", book.getBkCode());
        summary.put("bkName", book.getBkName());
        summary.put("bkAuthor", book.getBkAuthor());
        summary.put("bkPress", book.getBkPress());
        summary.put("bkPrice", book.getBkPrice());
        summary.put("bkStatus", book.getBkStatus());
        return summary;
    }

    private AgentChatResponse response(String sessionId, String action, String answer, Object data) {
        return new AgentChatResponse(sessionId, answer, action, data);
    }

    private static class ParsedBook {
        private final Book book;
        private final Integer quantity;

        private ParsedBook(Book book, Integer quantity) {
            this.book = book;
            this.quantity = quantity;
        }

        private boolean hasUpdatableFields() {
            return StringUtils.hasText(book.getBkCode())
                    || StringUtils.hasText(book.getBkName())
                    || StringUtils.hasText(book.getBkAuthor())
                    || StringUtils.hasText(book.getBkPress())
                    || StringUtils.hasText(book.getBkIsbn())
                    || StringUtils.hasText(book.getBkCatalog())
                    || StringUtils.hasText(book.getBkBrief())
                    || book.getBkPrice() != null
                    || book.getBkPages() != null
                    || book.getBkLanguage() != null
                    || book.getBkDatePress() != null;
        }
    }
}
