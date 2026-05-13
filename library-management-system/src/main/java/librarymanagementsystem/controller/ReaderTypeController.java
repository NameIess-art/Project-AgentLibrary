package librarymanagementsystem.controller;

import librarymanagementsystem.pojo.ReaderType;
import librarymanagementsystem.pojo.Result;
import librarymanagementsystem.service.ReaderTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/readertype")
public class ReaderTypeController {

    @Autowired
    private ReaderTypeService readerTypeService;

    @GetMapping("/list")
    public Result<List<ReaderType>> list() {
        return Result.success(readerTypeService.getAll());
    }

    @PostMapping("/add")
    public Result<?> add(@RequestBody ReaderType readerType) {
        try {
            readerTypeService.add(readerType);
            return Result.success("添加成功");
        } catch (Exception e) {
            return Result.error("添加失败：" + e.getMessage());
        }
    }

    @PostMapping("/update")
    public Result<?> update(@RequestBody ReaderType readerType) {
        try {
            readerTypeService.update(readerType);
            return Result.success("修改成功");
        } catch (Exception e) {
            return Result.error("修改失败：" + e.getMessage());
        }
    }

    @PostMapping("/delete")
    public Result<?> delete(@RequestBody Map<String, Integer> params) {
        try {
            readerTypeService.delete(params.get("id"));
            return Result.success("删除成功");
        } catch (Exception e) {
            return Result.error("删除失败（该类型可能已被使用）");
        }
    }
}