package librarymanagementsystem.mapper;

import librarymanagementsystem.pojo.Borrow;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface BorrowMapper {

    @Insert("INSERT INTO TB_Borrow (rdID, bkID, ldContinueTimes, ldDateOut, ldDateRetPlan, isHasReturn, OperatorBorrow, isLost, punishMoney) " +
            "VALUES (#{rdId}, #{bkId}, #{ldContinueTimes}, #{ldDateOut}, #{ldDateRetPlan}, #{isHasReturn}, #{operatorBorrow}, 0, 0)")
    int insert(Borrow borrow);

    // ★★★ 修改：查询借阅列表时，排除 'RESERVE' 类型的记录 ★★★
    @Select("<script>" +
            "SELECT b.*, k.bkName, k.bkCode, k.bkPrice, r.rdName " +
            "FROM TB_Borrow b " +
            "LEFT JOIN TB_Book k ON b.bkID = k.bkID " +
            "LEFT JOIN TB_Reader r ON b.rdID = r.rdID " +
            "<where>" +
            "  AND b.OperatorBorrow != 'RESERVE' " +  // 排除预约记录
            "  <if test='name != null and name != \"\"'>" +
            "    AND (r.rdName LIKE CONCAT('%', #{name}, '%') OR k.bkName LIKE CONCAT('%', #{name}, '%') OR k.bkCode LIKE CONCAT('%', #{name}, '%'))" +
            "  </if>" +
            "</where>" +
            "ORDER BY b.isHasReturn ASC, b.ldDateOut DESC" +
            "</script>")
    List<Borrow> findAll(@Param("name") String name);

    // ★★★ 修改：查询个人借阅时，排除预约记录 ★★★
    @Select("SELECT b.*, k.bkName, k.bkCode, k.bkPrice, r.rdName " +
            "FROM TB_Borrow b " +
            "LEFT JOIN TB_Book k ON b.bkID = k.bkID " +
            "LEFT JOIN TB_Reader r ON b.rdID = r.rdID " +
            "WHERE b.rdID = #{rdId} AND b.OperatorBorrow != 'RESERVE' " + // 排除预约记录
            "ORDER BY b.isHasReturn ASC, b.ldDateOut DESC")
    List<Borrow> findByReaderId(Integer rdId);

    // ★★★ 新增：查询个人预约列表 ★★★
    @Select("SELECT b.*, k.bkName, k.bkCode, k.bkPrice, r.rdName " +
            "FROM TB_Borrow b " +
            "LEFT JOIN TB_Book k ON b.bkID = k.bkID " +
            "LEFT JOIN TB_Reader r ON b.rdID = r.rdID " +
            "WHERE b.rdID = #{rdId} AND b.OperatorBorrow = 'RESERVE' " + // 只查预约记录
            "ORDER BY b.isHasReturn ASC, b.ldDateOut DESC")
    List<Borrow> findMyReserves(Integer rdId);

    // ★★★ 新增：查询某本书当前的有效预约 ★★★
    @Select("SELECT * FROM TB_Borrow WHERE bkID = #{bkId} AND isHasReturn = 0 AND OperatorBorrow = 'RESERVE' LIMIT 1")
    Borrow findActiveReserveByBook(Integer bkId);

    // 基础方法
    @Update("UPDATE TB_Borrow SET ldContinueTimes = ldContinueTimes + 1, " +
            "ldDateRetPlan = DATE_ADD(ldDateRetPlan, INTERVAL #{days} DAY) " +
            "WHERE borrowID = #{borrowId}")
    int renew(Integer borrowId, Integer days);

    @Update("UPDATE TB_Borrow SET isHasReturn=1, ldDateRetAct=NOW(), " +
            "ldOverDay=#{ldOverDay}, punishMoney=#{punishMoney}, isLost=#{isLost}, OperatorReturn=#{operatorReturn} " +
            "WHERE borrowID=#{borrowId}")
    int returnBookUpdate(Borrow borrow);

    @Select("SELECT * FROM TB_Borrow WHERE borrowID = #{id}")
    Borrow findById(Integer id);

    @Delete("DELETE FROM TB_Borrow WHERE rdID = #{rdId}")
    int deleteByReaderId(Integer rdId);
}