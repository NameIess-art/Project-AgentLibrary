package librarymanagementsystem.service;

import librarymanagementsystem.pojo.Borrow;
import java.util.List;
import java.math.BigDecimal;

public interface BorrowService {

    List<Borrow> getAll(String name);

    void borrowBook(Integer rdId, String bkCode);
    void borrowBook(Integer rdId, String bkCode, String operator);

    void renewBook(Integer borrowId);

    List<Borrow> getMyBorrows(Integer rdId);

    void returnBook(Integer borrowId, Boolean isLost, BigDecimal fine);
    void returnBook(Integer borrowId, Boolean isLost, BigDecimal fine, String operator);

    // ★★★ 新增：预约相关接口 ★★★
    void reserveBook(Integer rdId, String bkCode);
    void cancelReserve(Integer borrowId);
    List<Borrow> getMyReserves(Integer rdId);
}