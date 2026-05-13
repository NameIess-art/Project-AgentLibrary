package librarymanagementsystem.service;

import librarymanagementsystem.pojo.Book;
import java.util.List;

public interface BookService {
    List<Book> getList();
    List<Book> searchByName(String name);
    Book findById(Integer id);
    Book findByCode(String code);
    void add(Book book);
    void update(Book book);
    void delete(Integer id);
    // 批量新增 (参数：图书信息，入库数量)
    void addBatch(Book book, Integer quantity);
    // 变卖或销毁 (参数：图书ID，目标状态)
    void disposeBook(Integer bkId, String status);
}
