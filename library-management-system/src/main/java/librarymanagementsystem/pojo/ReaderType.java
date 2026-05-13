package librarymanagementsystem.pojo;
import lombok.Data;

@Data
public class ReaderType {
    private Integer rdType;
    private String rdTypeName;
    private Integer canLendQty;
    private Integer canLendDay;
    private Integer canContinueTimes;
    private Double punishRate;
    private Integer dateValid;
}