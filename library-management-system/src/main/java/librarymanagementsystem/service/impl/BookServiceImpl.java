package librarymanagementsystem.service.impl;

import librarymanagementsystem.mapper.BookMapper;
import librarymanagementsystem.pojo.Book;
import librarymanagementsystem.service.BookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BookServiceImpl implements BookService {

    @Autowired
    private BookMapper bookMapper;

    @Override
    public List<Book> getList() {
        return bookMapper.findAll();
    }

    @Override
    public List<Book> searchByName(String name) {
        return bookMapper.findByName(name);
    }

    @Override
    public Book findById(Integer id) {
        return bookMapper.findById(id);
    }

    @Override
    public Book findByCode(String code) {
        return bookMapper.findByCode(code);
    }

    @Override
    public void add(Book book) {
        // 校验编号是否重复
        if (bookMapper.findByCode(book.getBkCode()) != null) {
            throw new RuntimeException("图书编号 " + book.getBkCode() + " 已存在！");
        }
        bookMapper.insert(book);
    }

    @Override
    public void update(Book book) {
        bookMapper.update(book);
    }

    @Override
    public void delete(Integer id) {
        // 实际业务中应检查该书是否有未还记录
        Book b = bookMapper.findById(id);
        if (b != null && "借出".equals(b.getBkStatus())) {
            throw new RuntimeException("该书处于借出状态，无法删除！");
        }
        bookMapper.delete(id);
    }

    @Override
    @Transactional // 开启事务
    public void addBatch(Book book, Integer quantity) {
        String baseCode = book.getBkCode();

        for (int i = 0; i < quantity; i++) {
            Book newBook = new Book();
            newBook.setBkName(book.getBkName());
            newBook.setBkAuthor(book.getBkAuthor());
            newBook.setBkPress(book.getBkPress());
            newBook.setBkDatePress(book.getBkDatePress());
            newBook.setBkIsbn(book.getBkIsbn());
            newBook.setBkCatalog(book.getBkCatalog());
            newBook.setBkLanguage(book.getBkLanguage());
            newBook.setBkPages(book.getBkPages());
            newBook.setBkPrice(book.getBkPrice());
            newBook.setBkBrief(book.getBkBrief());
            newBook.setBkCover(book.getBkCover());
            newBook.setBkStatus("在馆");

            // 编号递增逻辑: BK001, BK001_1, BK001_2
            if (i == 0) {
                newBook.setBkCode(baseCode);
            } else {
                newBook.setBkCode(baseCode + "_" + i);
            }
            // 简单防重
            if (bookMapper.findByCode(newBook.getBkCode()) != null) {
                newBook.setBkCode(newBook.getBkCode() + "_" + System.currentTimeMillis());
            }

            bookMapper.insert(newBook);
        }
    }

    @Override
    public void disposeBook(Integer bkId, String status) {
        Book book = bookMapper.findById(bkId);
        if (book != null && "在馆".equals(book.getBkStatus())) {
            bookMapper.updateStatus(bkId, status);
        } else {
            throw new RuntimeException("只有【在馆】状态的图书才能进行变卖或销毁处理！");
        }
    }
}
