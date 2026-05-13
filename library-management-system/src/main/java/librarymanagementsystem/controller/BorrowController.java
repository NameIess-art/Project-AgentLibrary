package librarymanagementsystem.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import librarymanagementsystem.pojo.Borrow;
import librarymanagementsystem.pojo.Result;
import librarymanagementsystem.service.BorrowService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/borrow")
public class BorrowController {

    @Autowired
    private BorrowService borrowService;

    // 1. 获取借阅记录列表
    @GetMapping("/list")
    public Result<PageInfo<Borrow>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(defaultValue = "") String name) {

        PageHelper.startPage(pageNum, pageSize);
        List<Borrow> list = borrowService.getAll(name);
        return Result.success(new PageInfo<>(list));
    }

    // 2. 获取个人借阅记录
    @GetMapping("/myList")
    public Result<PageInfo<Borrow>> myList(
            @RequestParam Integer rdId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {

        PageHelper.startPage(pageNum, pageSize);
        List<Borrow> list = borrowService.getMyBorrows(rdId);
        return Result.success(new PageInfo<>(list));
    }

    // 3. ★★★ 新增：获取个人预约记录 ★★★
    @GetMapping("/myReserveList")
    public Result<PageInfo<Borrow>> myReserveList(
            @RequestParam Integer rdId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {

        PageHelper.startPage(pageNum, pageSize);
        List<Borrow> list = borrowService.getMyReserves(rdId);
        return Result.success(new PageInfo<>(list));
    }

    // 4. ★★★ 新增：预约图书 ★★★
    @PostMapping("/reserve")
    public Result<?> reserve(@RequestBody Map<String, Object> params) {
        try {
            Integer rdId = Integer.parseInt(params.get("rdId").toString());
            String bkCode = params.get("bkCode").toString();
            borrowService.reserveBook(rdId, bkCode);
            return Result.success("预约成功！请在3天内到馆办理借阅。");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    // 5. ★★★ 新增：取消预约 ★★★
    @PostMapping("/cancelReserve")
    public Result<?> cancelReserve(@RequestBody Map<String, Integer> params) {
        try {
            borrowService.cancelReserve(params.get("borrowId")); // 这里传的是 TB_Borrow 的 ID
            return Result.success("预约已取消");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @PostMapping("/borrow")
    public Result<?> borrow(@RequestBody Map<String, Object> params) {
        try {
            if (params.get("rdId") == null || params.get("bkCode") == null) return Result.error("参数缺失");
            borrowService.borrowBook(Integer.parseInt(params.get("rdId").toString()), params.get("bkCode").toString(), "admin");
            return Result.success("借阅成功");
        } catch (Exception e) { return Result.error(e.getMessage()); }
    }

    @PostMapping("/renew")
    public Result<?> renew(@RequestBody Map<String, Object> params) {
        try {
            borrowService.renewBook(Integer.parseInt(params.get("borrowId").toString()));
            return Result.success("续借成功");
        } catch (Exception e) { return Result.error(e.getMessage()); }
    }

    @PostMapping("/return")
    public Result<?> returnBook(@RequestBody Map<String, Object> params) {
        try {
            borrowService.returnBook(
                    Integer.parseInt(params.get("borrowId").toString()),
                    (Boolean) params.get("isLost"),
                    new BigDecimal(params.get("fine").toString()),
                    "admin"
            );
            return Result.success("归还成功");
        } catch (Exception e) { return Result.error(e.getMessage()); }
    }
}