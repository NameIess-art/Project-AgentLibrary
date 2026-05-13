package librarymanagementsystem.pojo;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Reader {
    private Integer rdId;
    private String rdName;
    private String rdSex;
    private Integer rdType;
    private String rdDept;
    private String rdPhone;
    private String rdEmail;      // 新增
    private LocalDateTime rdDateReg;
    private byte[] rdPhoto;      // 新增: 图片二进制
    private String rdStatus;
    private Integer rdBorrowQty;
    private String rdPwd;
    private Integer rdAdminRoles;
}