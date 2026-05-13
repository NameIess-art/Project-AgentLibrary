package librarymanagementsystem.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import java.util.List;
import java.util.Map;

@Mapper
public interface StatMapper {

    // 1. 馆藏统计：按图书分类统计数量和总金额
    @Select("SELECT bkCatalog as name, COUNT(*) as count, IFNULL(SUM(bkPrice), 0) as totalAmount " +
            "FROM TB_Book GROUP BY bkCatalog")
    List<Map<String, Object>> getBookStatsByCatalog();

    // 2. 借阅统计：按读者单位（部门）统计借阅次数
    @Select("SELECT r.rdDept as name, COUNT(*) as count " +
            "FROM TB_Borrow b " +
            "LEFT JOIN TB_Reader r ON b.rdID = r.rdID " +
            "GROUP BY r.rdDept")
    List<Map<String, Object>> getBorrowStatsByDept();

    // 3. 借阅时段统计：按借出的具体小时段 (0-23点)
    @Select("SELECT HOUR(ldDateOut) as hour, COUNT(*) as count " +
            "FROM TB_Borrow " +
            "WHERE ldDateOut IS NOT NULL " +
            "GROUP BY HOUR(ldDateOut) " +
            "ORDER BY hour")
    List<Map<String, Object>> getBorrowStatsByHour();

    // 4. 借阅总览：总借阅次数、当前在借、超期未还
    @Select("SELECT " +
            "(SELECT COUNT(*) FROM TB_Borrow) as totalBorrow, " +
            "(SELECT COUNT(*) FROM TB_Borrow WHERE isHasReturn = 0) as currentBorrow, " +
            "(SELECT COUNT(*) FROM TB_Borrow WHERE isHasReturn = 0 AND NOW() > ldDateRetPlan) as overdueBorrow")
    Map<String, Object> getOverallStats();
}