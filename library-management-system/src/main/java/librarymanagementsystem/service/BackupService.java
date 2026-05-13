package librarymanagementsystem.service;

import java.util.List;
import java.util.Map;

public interface BackupService {
    // 执行备份
    String createBackup();

    // 获取备份文件列表
    List<Map<String, Object>> getBackupList();

    // ★★★ 新增：恢复数据 ★★★
    void restoreBackup(String fileName);
}