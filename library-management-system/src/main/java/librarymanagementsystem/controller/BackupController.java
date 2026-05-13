package librarymanagementsystem.controller;

import librarymanagementsystem.pojo.Result;
import librarymanagementsystem.service.BackupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/backup")
public class BackupController {

    @Autowired
    private BackupService backupService;

    @PostMapping("/create")
    public Result<?> create() {
        try {
            String fileName = backupService.createBackup();
            return Result.success("备份成功！文件已保存为：" + fileName);
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @GetMapping("/list")
    public Result<List<Map<String, Object>>> list() {
        return Result.success(backupService.getBackupList());
    }

    // ★★★ 新增：恢复接口 ★★★
    @PostMapping("/restore")
    public Result<?> restore(@RequestBody Map<String, String> params) {
        try {
            String fileName = params.get("fileName");
            if (fileName == null || fileName.isEmpty()) {
                return Result.error("文件名不能为空");
            }
            backupService.restoreBackup(fileName);
            return Result.success("数据已成功恢复到：" + fileName + " 的状态");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }
}