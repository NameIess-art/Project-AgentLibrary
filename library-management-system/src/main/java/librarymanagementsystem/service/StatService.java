package librarymanagementsystem.service;

import java.util.List;
import java.util.Map;

public interface StatService {
    // 获取馆藏分类统计
    List<Map<String, Object>> getBookStats();

    // 获取借阅部门统计
    List<Map<String, Object>> getBorrowStatsByDept();

    // 获取借阅时段统计
    List<Map<String, Object>> getBorrowStatsByHour();

    // 获取总览数据
    Map<String, Object> getOverallStats();
}