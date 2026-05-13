package librarymanagementsystem.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import librarymanagementsystem.pojo.Book;
import librarymanagementsystem.pojo.Result;
import librarymanagementsystem.service.BookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/book")
public class BookController {

    @Autowired
    private BookService bookService;

    @GetMapping("/list")
    public Result<PageInfo<Book>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(defaultValue = "") String name) {
        PageHelper.startPage(pageNum, pageSize);
        List<Book> books = name.isEmpty() ? bookService.getList() : bookService.searchByName(name);
        return Result.success(new PageInfo<>(books));
    }

    @PostMapping("/add")
    public Result<?> add(@RequestBody Map<String, Object> params) {
        try {
            Book book = mapToBook(params);
            Integer quantity = params.get("quantity") != null ? Integer.parseInt(params.get("quantity").toString()) : 1;
            bookService.addBatch(book, quantity);
            return Result.success("入库成功，共新增 " + quantity + " 本");
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("入库失败：" + e.getMessage());
        }
    }

    @PostMapping("/update")
    public Result<?> update(@RequestBody Map<String, Object> params) {
        try {
            Book book = mapToBook(params);
            // update时需要ID
            if(params.get("bkId") != null) book.setBkId(Integer.parseInt(params.get("bkId").toString()));

            bookService.update(book);
            return Result.success("修改成功");
        } catch (Exception e) {
            return Result.error("修改失败：" + e.getMessage());
        }
    }

    // 辅助方法：将 Map 转换为 Book 对象 (处理日期和Base64图片)
    private Book mapToBook(Map<String, Object> params) {
        Book book = new Book();
        book.setBkCode((String) params.get("bkCode"));
        book.setBkName((String) params.get("bkName"));
        book.setBkAuthor((String) params.get("bkAuthor"));
        book.setBkPress((String) params.get("bkPress"));
        book.setBkIsbn((String) params.get("bkIsbn"));
        book.setBkBrief((String) params.get("bkBrief"));
        book.setBkCatalog((String) params.get("bkCatalog"));

        if (params.get("bkPrice") != null) book.setBkPrice(new java.math.BigDecimal(params.get("bkPrice").toString()));
        if (params.get("bkPages") != null) book.setBkPages(Integer.parseInt(params.get("bkPages").toString()));
        if (params.get("bkLanguage") != null) book.setBkLanguage(Integer.parseInt(params.get("bkLanguage").toString()));

        // 处理日期
        if (params.get("bkDatePress") != null) {
            String dateStr = (String) params.get("bkDatePress");
            // 简单处理 yyyy-MM-dd
            if(dateStr.length() > 10) dateStr = dateStr.substring(0, 10);
            book.setBkDatePress(java.time.LocalDate.parse(dateStr).atStartOfDay());
        }

        // 处理图片 (假设前端传Base64字符串，这里简单转byte，实际建议单独上传接口)
        // String coverBase64 = (String) params.get("bkCover");
        // if (coverBase64 != null) book.setBkCover(java.util.Base64.getDecoder().decode(coverBase64));

        return book;
    }

    @PostMapping("/delete")
    public Result<?> delete(@RequestBody Map<String, Integer> params) {
        try {
            bookService.delete(params.get("id"));
            return Result.success("删除成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/dispose")
    public Result<?> dispose(@RequestBody Map<String, Object> params) {
        try {
            bookService.disposeBook((Integer) params.get("bkId"), (String) params.get("status"));
            return Result.success("已处理为：" + params.get("status"));
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}