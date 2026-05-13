package librarymanagementsystem.service.impl;

import librarymanagementsystem.mapper.*;
import librarymanagementsystem.pojo.*;
import librarymanagementsystem.service.BorrowService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class BorrowServiceImpl implements BorrowService {

    @Autowired private BorrowMapper borrowMapper;
    @Autowired private BookMapper bookMapper;
    @Autowired private ReaderMapper readerMapper;
    @Autowired private ReaderTypeMapper readerTypeMapper;

    @Override
    public List<Borrow> getAll(String name) {
        return borrowMapper.findAll(name);
    }

    @Override
    public List<Borrow> getMyBorrows(Integer rdId) {
        return borrowMapper.findByReaderId(rdId);
    }

    // ★★★ 新增：获取我的预约 ★★★
    @Override
    public List<Borrow> getMyReserves(Integer rdId) {
        return borrowMapper.findMyReserves(rdId);
    }

    // ★★★ 新增：预约图书 ★★★
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reserveBook(Integer rdId, String bkCode) {
        // 1. 校验读者
        Reader reader = readerMapper.findById(rdId);
        if (reader == null || !"有效".equals(reader.getRdStatus())) {
            throw new RuntimeException("读者状态异常，无法预约");
        }

        // 2. 校验图书
        List<Book> books = bookMapper.findAll();
        Book targetBook = books.stream().filter(b -> b.getBkCode().equals(bkCode)).findFirst().orElse(null);
        if (targetBook == null) throw new RuntimeException("图书不存在");

        if (!"在馆".equals(targetBook.getBkStatus())) {
            throw new RuntimeException("该书当前不可预约（可能已被借出或已预约）");
        }

        // 3. 创建“预约”记录 (利用 TB_Borrow 表)
        Borrow reserve = new Borrow();
        reserve.setRdId(rdId);
        reserve.setBkId(targetBook.getBkId());
        reserve.setLdContinueTimes(0);
        reserve.setLdDateOut(LocalDateTime.now()); // 预约时间
        reserve.setLdDateRetPlan(LocalDateTime.now().plusDays(3)); // 预约保留3天
        reserve.setIsHasReturn(false); // 0 表示生效中
        reserve.setOperatorBorrow("RESERVE"); // ★关键标识★：标记为预约
        reserve.setIsLost(0);
        reserve.setPunishMoney(BigDecimal.ZERO);

        borrowMapper.insert(reserve);

        // 4. 更新图书状态
        bookMapper.updateStatus(targetBook.getBkId(), "已预约");
    }

    // ★★★ 新增：取消预约 ★★★
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelReserve(Integer borrowId) {
        Borrow reserve = borrowMapper.findById(borrowId);
        if (reserve == null || reserve.getIsHasReturn() || !"RESERVE".equals(reserve.getOperatorBorrow())) {
            throw new RuntimeException("无效的预约记录");
        }

        // 标记为“已归还”（即取消/结束）
        reserve.setIsHasReturn(true);
        reserve.setLdDateRetAct(LocalDateTime.now());
        reserve.setOperatorReturn("CANCEL"); // 标记为取消操作
        borrowMapper.returnBookUpdate(reserve);

        // 恢复图书状态
        bookMapper.updateStatus(reserve.getBkId(), "在馆");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void borrowBook(Integer rdId, String bkCode) {
        borrowBook(rdId, bkCode, "admin");
    }

    // ★★★ 修改：借书逻辑（处理预约转借阅） ★★★
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void borrowBook(Integer rdId, String bkCode, String operator) {
        // ... (读者校验逻辑保持不变) ...
        Reader reader = readerMapper.findById(rdId);
        if (reader == null) throw new RuntimeException("读者ID不存在");
        if (!"有效".equals(reader.getRdStatus())) throw new RuntimeException("该读者状态异常，禁止借书");

        ReaderType type = readerTypeMapper.findAll().stream()
                .filter(t -> t.getRdType().equals(reader.getRdType())).findFirst().orElse(null);
        if (type == null) throw new RuntimeException("借阅规则缺失");
        if (reader.getRdBorrowQty() >= type.getCanLendQty()) throw new RuntimeException("已达借阅上限");

        List<Borrow> currentBorrows = borrowMapper.findByReaderId(rdId);
        for (Borrow b : currentBorrows) {
            if (!b.getIsHasReturn() && LocalDateTime.now().isAfter(b.getLdDateRetPlan())) {
                throw new RuntimeException("有超期图书未还，禁止借阅");
            }
        }

        // ... (图书查找) ...
        List<Book> books = bookMapper.findAll();
        Book targetBook = books.stream().filter(b -> b.getBkCode().equals(bkCode)).findFirst().orElse(null);
        if (targetBook == null) throw new RuntimeException("该图书不存在");

        String status = targetBook.getBkStatus();
        Borrow reserveRecord = null;

        // ★★★ 处理预约逻辑 ★★★
        if ("已预约".equals(status)) {
            // 查找该书的有效预约记录
            reserveRecord = borrowMapper.findActiveReserveByBook(targetBook.getBkId());
            if (reserveRecord == null) {
                // 数据不一致，视为无预约，允许借出
                status = "在馆";
            } else {
                // 检查是否是本人
                if (!reserveRecord.getRdId().equals(rdId)) {
                    throw new RuntimeException("该书已被其他读者预约！");
                }
                // 是本人，允许借阅（后续会关闭这条预约记录）
            }
        } else if (!"在馆".equals(status)) {
            throw new RuntimeException("该图书当前状态(" + status + ")不可借阅");
        }

        // 执行借阅（插入新记录）
        Borrow borrow = new Borrow();
        borrow.setRdId(rdId);
        borrow.setBkId(targetBook.getBkId());
        borrow.setLdContinueTimes(0);
        borrow.setLdDateOut(LocalDateTime.now());
        borrow.setLdDateRetPlan(LocalDateTime.now().plusDays(type.getCanLendDay()));
        borrow.setIsHasReturn(false);
        borrow.setOperatorBorrow(operator);
        borrow.setIsLost(0);
        borrow.setPunishMoney(BigDecimal.ZERO);

        borrowMapper.insert(borrow);
        bookMapper.updateStatus(targetBook.getBkId(), "借出");
        readerMapper.updateBorrowQty(rdId, 1);

        // ★★★ 如果是预约转借阅，关闭原来的预约记录 ★★★
        if (reserveRecord != null) {
            reserveRecord.setIsHasReturn(true);
            reserveRecord.setLdDateRetAct(LocalDateTime.now());
            reserveRecord.setOperatorReturn("DONE"); // 标记为预约完成（转借阅）
            borrowMapper.returnBookUpdate(reserveRecord);
        }
    }

    // ... (续借和还书保持不变) ...
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void renewBook(Integer borrowId) {
        Borrow borrow = borrowMapper.findById(borrowId);
        if (borrow == null) throw new RuntimeException("记录不存在");
        if (borrow.getIsHasReturn()) throw new RuntimeException("已还图书不能续借");

        Reader reader = readerMapper.findById(borrow.getRdId());
        ReaderType type = readerTypeMapper.findAll().stream()
                .filter(t -> t.getRdType().equals(reader.getRdType())).findFirst().orElse(null);

        if (borrow.getLdContinueTimes() >= type.getCanContinueTimes()) throw new RuntimeException("已达续借上限");
        if (LocalDateTime.now().isAfter(borrow.getLdDateRetPlan())) throw new RuntimeException("已超期，不能续借");

        borrowMapper.renew(borrowId, type.getCanLendDay());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void returnBook(Integer borrowId, Boolean isLost, BigDecimal realFine, String operator) {
        Borrow borrow = borrowMapper.findById(borrowId);
        if (borrow == null) throw new RuntimeException("记录不存在");
        if (borrow.getIsHasReturn()) throw new RuntimeException("已归还");

        long overDays = 0;
        if (LocalDateTime.now().isAfter(borrow.getLdDateRetPlan())) {
            overDays = ChronoUnit.DAYS.between(borrow.getLdDateRetPlan(), LocalDateTime.now());
        }

        borrow.setLdDateRetAct(LocalDateTime.now());
        borrow.setIsHasReturn(true);
        borrow.setLdOverDay((int) overDays);
        borrow.setPunishMoney(realFine);
        borrow.setIsLost(isLost ? 1 : 0);
        borrow.setOperatorReturn(operator);

        borrowMapper.returnBookUpdate(borrow);
        String bookStatus = isLost ? "遗失" : "在馆";
        bookMapper.updateStatus(borrow.getBkId(), bookStatus);
        readerMapper.updateBorrowQty(borrow.getRdId(), -1);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void returnBook(Integer borrowId, Boolean isLost, BigDecimal fine) {
        returnBook(borrowId, isLost, fine, "admin");
    }
}