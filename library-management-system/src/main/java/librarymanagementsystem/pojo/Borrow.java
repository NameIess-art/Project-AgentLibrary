package librarymanagementsystem.pojo;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Borrow {
    private Integer borrowId;
    private Integer rdId;
    private Integer bkId;
    private Integer ldContinueTimes;
    private LocalDateTime ldDateOut;
    private LocalDateTime ldDateRetPlan;
    private LocalDateTime ldDateRetAct;
    private Integer ldOverDay;
    private BigDecimal ldOverMoney;
    private BigDecimal ldPunishMoney;
    private Boolean isHasReturn;
    private String operatorBorrow;
    private String operatorReturn;

    // 罚款相关
    private BigDecimal punishMoney;
    private Integer isLost;

    // 辅助字段 (用于前端显示)
    private String bkName;
    private String rdName;

    //图书原价
    private BigDecimal bkPrice;

    // 图书编号
    private String bkCode;
}