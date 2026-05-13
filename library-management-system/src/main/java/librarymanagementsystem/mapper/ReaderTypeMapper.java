package librarymanagementsystem.mapper;

import librarymanagementsystem.pojo.ReaderType;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface ReaderTypeMapper {

    // 1. 查询所有读者类型
    @Select("SELECT * FROM TB_ReaderType")
    List<ReaderType> findAll();

    // 2. 根据ID查询单个类型（可选，用于详情或校验）
    @Select("SELECT * FROM TB_ReaderType WHERE rdType = #{id}")
    ReaderType findById(Integer id);

    // 3. 新增读者类型
    // 注意：rdType 不是自增的，需要手动输入或生成
    @Insert("INSERT INTO TB_ReaderType (rdType, rdTypeName, CanLendQty, CanLendDay, CanContinueTimes, PunishRate, DateValid) " +
            "VALUES (#{rdType}, #{rdTypeName}, #{canLendQty}, #{canLendDay}, #{canContinueTimes}, #{punishRate}, #{dateValid})")
    int insert(ReaderType readerType);

    // 4. 修改读者类型信息
    @Update("UPDATE TB_ReaderType SET rdTypeName=#{rdTypeName}, CanLendQty=#{canLendQty}, " +
            "CanLendDay=#{canLendDay}, CanContinueTimes=#{canContinueTimes}, " +
            "PunishRate=#{punishRate}, DateValid=#{dateValid} " +
            "WHERE rdType=#{rdType}")
    int update(ReaderType readerType);

    // 5. 删除读者类型
    // 注意：删除前业务层应检查是否有读者正在使用该类型，防止外键报错
    @Delete("DELETE FROM TB_ReaderType WHERE rdType=#{id}")
    int delete(Integer id);
}