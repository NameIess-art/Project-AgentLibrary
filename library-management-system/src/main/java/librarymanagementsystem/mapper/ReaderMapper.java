package librarymanagementsystem.mapper;

import librarymanagementsystem.pojo.Reader;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface ReaderMapper {

    @Select("SELECT * FROM TB_Reader WHERE rdID = #{rdId}")
    Reader findById(Integer rdId);

    @Select("SELECT * FROM TB_Reader ORDER BY rdID DESC")
    List<Reader> findAll();

    // 搜索功能
    @Select("SELECT * FROM TB_Reader WHERE rdName LIKE CONCAT('%', #{keyword}, '%') OR rdDept LIKE CONCAT('%', #{keyword}, '%') OR rdID LIKE CONCAT('%', #{keyword}, '%') ORDER BY rdID DESC")
    List<Reader> search(String keyword);

    // 插入完整信息
    @Insert("INSERT INTO TB_Reader (rdName, rdSex, rdType, rdDept, rdPhone, rdEmail, rdDateReg, rdPhoto, rdStatus, rdBorrowQty, rdPwd, rdAdminRoles) " +
            "VALUES (#{rdName}, #{rdSex}, #{rdType}, #{rdDept}, #{rdPhone}, #{rdEmail}, NOW(), #{rdPhoto}, '有效', 0, '123', #{rdAdminRoles})")
    @Options(useGeneratedKeys = true, keyProperty = "rdId", keyColumn = "rdID")
    int insert(Reader reader);

    // ★★★ 修改：将固定 SQL 改为动态 SQL，支持条件更新密码 ★★★
    // 只有当 rdPwd 不为 null 且不为空字符串时，才更新该字段
    @Update("<script>" +
            "UPDATE TB_Reader SET " +
            "rdName=#{rdName}, rdSex=#{rdSex}, rdType=#{rdType}, " +
            "rdDept=#{rdDept}, rdPhone=#{rdPhone}, rdEmail=#{rdEmail}, " +
            "rdPhoto=#{rdPhoto}, rdAdminRoles=#{rdAdminRoles}, rdStatus=#{rdStatus} " +
            "<if test='rdPwd != null and rdPwd != \"\"'>, rdPwd=#{rdPwd}</if> " +
            "WHERE rdID=#{rdId}" +
            "</script>")
    int update(Reader reader);

    @Update("UPDATE TB_Reader SET rdPwd=#{newPwd} WHERE rdID=#{rdId}")
    int updatePwd(Integer rdId, String newPwd);

    @Update("UPDATE TB_Reader SET rdAdminRoles=#{roles} WHERE rdID=#{rdId}")
    int updateRoles(Integer rdId, Integer roles);

    @Update("UPDATE TB_Reader SET rdStatus=#{status} WHERE rdID=#{rdId}")
    int updateStatus(Integer rdId, String status);

    @Update("UPDATE TB_Reader SET rdBorrowQty = rdBorrowQty + #{num} WHERE rdID = #{rdId}")
    int updateBorrowQty(Integer rdId, Integer num);

    @Update("UPDATE TB_Reader SET rdBorrowQty = 0 WHERE rdID = #{rdId}")
    int resetBorrowQty(Integer rdId);

    @Update("UPDATE TB_Borrow SET rdID = #{newRdId} WHERE rdID = #{oldRdId}")
    int transferBorrowRecords(Integer oldRdId, Integer newRdId);

    @Select("SELECT * FROM TB_Reader WHERE rdAdminRoles > 0 ORDER BY rdID DESC")
    List<Reader> findAdmins();

    @Delete("DELETE FROM TB_Reader WHERE rdID = #{rdId}")
    int delete(Integer rdId);
}