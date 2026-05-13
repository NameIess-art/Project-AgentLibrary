package librarymanagementsystem.mapper;

import librarymanagementsystem.pojo.Book;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface BookMapper {

    @Select("SELECT * FROM TB_Book ORDER BY bkID DESC")
    List<Book> findAll();

    @Select("SELECT * FROM TB_Book WHERE bkName LIKE CONCAT('%', #{name}, '%') OR bkCode LIKE CONCAT('%', #{name}, '%') ORDER BY bkID DESC")
    List<Book> findByName(String name);

    @Select("SELECT * FROM TB_Book WHERE bkID = #{id}")
    Book findById(Integer id);

    @Select("SELECT * FROM TB_Book WHERE bkCode = #{code}")
    Book findByCode(String code);

    @Insert("INSERT INTO TB_Book (bkCode, bkName, bkAuthor, bkPress, bkDatePress, bkISBN, bkCatalog, bkLanguage, bkPages, bkPrice, bkDateIn, bkBrief, bkCover, bkStatus) " +
            "VALUES (#{bkCode}, #{bkName}, #{bkAuthor}, #{bkPress}, #{bkDatePress}, #{bkIsbn}, #{bkCatalog}, #{bkLanguage}, #{bkPages}, #{bkPrice}, NOW(), #{bkBrief}, #{bkCover}, '在馆')")
    @Options(useGeneratedKeys = true, keyProperty = "bkId", keyColumn = "bkID")
    int insert(Book book);

    @Update("UPDATE TB_Book SET bkCode=#{bkCode}, bkName=#{bkName}, bkAuthor=#{bkAuthor}, " +
            "bkPress=#{bkPress}, bkDatePress=#{bkDatePress}, bkISBN=#{bkIsbn}, bkCatalog=#{bkCatalog}, " +
            "bkLanguage=#{bkLanguage}, bkPages=#{bkPages}, bkPrice=#{bkPrice}, bkBrief=#{bkBrief}, " +
            "bkCover=#{bkCover} " +
            "WHERE bkID=#{bkId}")
    int update(Book book);

    @Update("UPDATE TB_Book SET bkStatus = #{status} WHERE bkID = #{bkId}")
    int updateStatus(Integer bkId, String status);

    @Delete("DELETE FROM TB_Book WHERE bkID=#{id}")
    int delete(Integer id);
}