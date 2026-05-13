package librarymanagementsystem.controller;

import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import librarymanagementsystem.mapper.BorrowMapper;
import librarymanagementsystem.mapper.ReaderMapper;
import librarymanagementsystem.mapper.ReaderTypeMapper;
import librarymanagementsystem.pojo.Reader;
import librarymanagementsystem.pojo.ReaderType;
import librarymanagementsystem.pojo.Result;
import librarymanagementsystem.service.ReaderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/reader")
public class ReaderController {

    @Autowired
    private ReaderService readerService;
    @Autowired
    private ReaderMapper readerMapper;
    @Autowired
    private ReaderTypeMapper readerTypeMapper;
    @Autowired
    private BorrowMapper borrowMapper;

    @GetMapping("/list")
    public Result<PageInfo<Reader>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(defaultValue = "") String name) {
        PageHelper.startPage(pageNum, pageSize);
        List<Reader> list;
        if (name == null || name.isEmpty()) {
            list = readerMapper.findAll();
        } else {
            list = readerMapper.search(name);
        }
        return Result.success(new PageInfo<>(list));
    }

    @GetMapping("/admins")
    public Result<PageInfo<Reader>> getAdmins(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        PageHelper.startPage(pageNum, pageSize);
        List<Reader> list = readerService.getAdmins();
        return Result.success(new PageInfo<>(list));
    }

    @PostMapping("/login")
    public Result<Reader> login(@RequestBody Reader reader) {
        try {
            return Result.success(readerService.login(reader.getRdId(), reader.getRdPwd()));
        } catch (Exception e) { return Result.error(e.getMessage()); }
    }

    @PostMapping("/add")
    public Result<?> add(@RequestBody Reader reader) {
        try {
            if (reader.getRdAdminRoles() == null) reader.setRdAdminRoles(0);
            if (reader.getRdPwd() == null) reader.setRdPwd("123"); // 默认密码
            readerMapper.insert(reader);
            return Result.success("办理成功，新证号：" + reader.getRdId());
        } catch (Exception e) {
            return Result.error("办理失败：" + e.getMessage());
        }
    }

    @PostMapping("/update")
    public Result<?> update(@RequestBody Reader reader) {
        try {
            readerMapper.update(reader);
            return Result.success("修改成功");
        } catch (Exception e) {
            return Result.error("修改失败：" + e.getMessage());
        }
    }

    @PostMapping("/changeStatus")
    public Result<?> changeStatus(@RequestBody Map<String, Object> params) {
        Integer rdId = (Integer) params.get("rdId");
        String status = (String) params.get("status");
        if ("注销".equals(status)) {
            Reader r = readerMapper.findById(rdId);
            if (r == null) return Result.error("用户不存在");
            if (r.getRdBorrowQty() > 0) return Result.error("该读者有 " + r.getRdBorrowQty() + " 本书未归还，无法注销！");

            // 注销时软删除，或者保留记录但状态为注销。
            // 如果需求是物理删除：
            // try {
            //     borrowMapper.deleteByReaderId(rdId);
            //     readerMapper.delete(rdId);
            //     return Result.success("读者已彻底删除");
            // } catch ...
        }
        readerMapper.updateStatus(rdId, status);
        return Result.success("状态已变更为：" + status);
    }

    @PostMapping("/changePwd")
    public Result<?> changePwd(@RequestBody Map<String, String> params) {
        readerService.changePassword(Integer.parseInt(params.get("rdId")), params.get("oldPwd"), params.get("newPwd"));
        return Result.success("修改成功");
    }

    @PostMapping("/setRoles")
    public Result<?> setRoles(@RequestBody Map<String, Integer> params) {
        try {
            readerService.setRoles(params.get("operatorId"), params.get("rdId"), params.get("roles"));
            return Result.success("权限设置成功");
        } catch (Exception e) { return Result.error(e.getMessage()); }
    }

    @GetMapping("/types")
    public Result<List<ReaderType>> listTypes() { return Result.success(readerTypeMapper.findAll()); }

    @PostMapping("/reissue")
    public Result<?> reissue(@RequestBody Map<String, Integer> params) {
        try {
            Reader newReader = readerService.reissueCard(params.get("oldRdId"));
            return Result.success("补办成功！新号：" + newReader.getRdId());
        } catch (Exception e) { return Result.error(e.getMessage()); }
    }
}