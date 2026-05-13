package librarymanagementsystem.agent;

import librarymanagementsystem.pojo.Book;
import librarymanagementsystem.service.BookService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LibraryAgentServiceTests {

    @Test
    void shouldQueryBooksByKeyword() {
        FakeBookService bookService = new FakeBookService();
        bookService.books.add(book(1, "BK001", "Java 入门"));

        AgentChatResponse response = new LibraryAgentService(bookService)
                .chat(new AgentChatRequest("s1", "查询 Java"));

        assertEquals("QUERY", response.action());
        assertTrue(response.answer().contains("Java 入门"));
    }

    @Test
    void shouldQueryBookByCode() {
        FakeBookService bookService = new FakeBookService();
        bookService.books.add(book(1, "BK001", "Java 入门"));

        AgentChatResponse response = new LibraryAgentService(bookService)
                .chat(new AgentChatRequest("s1", "查询 条码: BK001"));

        assertEquals("QUERY", response.action());
        assertTrue(response.answer().contains("BK001"));
    }

    @Test
    void shouldAskForMissingFieldsWhenAddingBook() {
        AgentChatResponse response = new LibraryAgentService(new FakeBookService())
                .chat(new AgentChatRequest("s1", "新增图书 书名: Java 入门"));

        assertEquals("ASK_MORE", response.action());
        assertTrue(response.answer().contains("条码"));
    }

    @Test
    void shouldParseSpaceSeparatedAddFields() {
        FakeBookService bookService = new FakeBookService();

        AgentChatResponse response = new LibraryAgentService(bookService)
                .chat(new AgentChatRequest("s1", "新增图书 书名: Java 入门 条码: BK001 作者: 张三 价格: 59.9 数量: 1"));

        assertEquals("ADD", response.action());
        assertEquals("Java 入门", bookService.addedBook.getBkName());
        assertEquals("BK001", bookService.addedBook.getBkCode());
        assertEquals("张三", bookService.addedBook.getBkAuthor());
        assertEquals(new BigDecimal("59.9"), bookService.addedBook.getBkPrice());
    }

    @Test
    void shouldMergeOnlyExplicitFieldsWhenUpdatingBook() {
        FakeBookService bookService = new FakeBookService();
        Book existing = book(7, "BK007", "旧书名");
        existing.setBkAuthor("旧作者");
        existing.setBkPrice(new BigDecimal("20.00"));
        bookService.books.add(existing);

        AgentChatResponse response = new LibraryAgentService(bookService)
                .chat(new AgentChatRequest("s1", "修改 bkId: 7 价格: 39.9"));

        assertEquals("UPDATE", response.action());
        assertEquals("旧书名", bookService.updatedBook.getBkName());
        assertEquals("旧作者", bookService.updatedBook.getBkAuthor());
        assertEquals(new BigDecimal("39.9"), bookService.updatedBook.getBkPrice());
    }

    @Test
    void shouldRequireConfirmationBeforeDeletingBook() {
        FakeBookService bookService = new FakeBookService();
        bookService.books.add(book(3, "BK003", "待删除图书"));
        LibraryAgentService agentService = new LibraryAgentService(bookService);

        AgentChatResponse first = agentService.chat(new AgentChatRequest("s1", "删除 bkId: 3"));
        assertEquals("CONFIRM_DELETE", first.action());
        assertNull(bookService.deletedId);

        AgentChatResponse second = agentService.chat(new AgentChatRequest("s1", "确认删除"));
        assertEquals("DELETE", second.action());
        assertEquals(3, bookService.deletedId);
    }

    private static Book book(Integer id, String code, String name) {
        Book book = new Book();
        book.setBkId(id);
        book.setBkCode(code);
        book.setBkName(name);
        book.setBkAuthor("作者");
        book.setBkPress("出版社");
        book.setBkStatus("在馆");
        return book;
    }

    private static class FakeBookService implements BookService {
        private final List<Book> books = new ArrayList<>();
        private Book updatedBook;
        private Book addedBook;
        private Integer deletedId;

        @Override
        public List<Book> getList() {
            return books;
        }

        @Override
        public List<Book> searchByName(String name) {
            return books.stream()
                    .filter(book -> book.getBkName().contains(name) || book.getBkCode().contains(name))
                    .toList();
        }

        @Override
        public Book findById(Integer id) {
            return books.stream().filter(book -> book.getBkId().equals(id)).findFirst().orElse(null);
        }

        @Override
        public Book findByCode(String code) {
            return books.stream().filter(book -> book.getBkCode().equals(code)).findFirst().orElse(null);
        }

        @Override
        public void add(Book book) {
            books.add(book);
        }

        @Override
        public void update(Book book) {
            updatedBook = book;
        }

        @Override
        public void delete(Integer id) {
            deletedId = id;
        }

        @Override
        public void addBatch(Book book, Integer quantity) {
            addedBook = book;
            books.add(book);
        }

        @Override
        public void disposeBook(Integer bkId, String status) {
        }
    }
}
