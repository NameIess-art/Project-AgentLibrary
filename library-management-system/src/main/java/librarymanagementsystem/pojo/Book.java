package librarymanagementsystem.pojo;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Book {
    private Integer bkId;
    private String bkCode;
    private String bkName;
    private String bkAuthor;
    private String bkPress;
    private LocalDateTime bkDatePress; // 出版日期
    private String bkIsbn;
    private String bkCatalog;    // 新增
    private Integer bkLanguage;  // 新增
    private Integer bkPages;     // 新增
    private BigDecimal bkPrice;
    private LocalDateTime bkDateIn;
    private String bkBrief;      // 新增
    private byte[] bkCover;      // 新增: 图片二进制
    private String bkStatus;
}