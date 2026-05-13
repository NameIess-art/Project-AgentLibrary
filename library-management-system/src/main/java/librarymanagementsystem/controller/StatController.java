package librarymanagementsystem.controller;

import librarymanagementsystem.pojo.Result;
import librarymanagementsystem.service.StatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/stat")
public class StatController {

    @Autowired
    private StatService statService;

    @GetMapping("/book")
    public Result<List<Map<String, Object>>> getBookStats() {
        return Result.success(statService.getBookStats());
    }

    @GetMapping("/dept")
    public Result<List<Map<String, Object>>> getBorrowStatsByDept() {
        return Result.success(statService.getBorrowStatsByDept());
    }

    @GetMapping("/hour")
    public Result<List<Map<String, Object>>> getBorrowStatsByHour() {
        return Result.success(statService.getBorrowStatsByHour());
    }

    @GetMapping("/overall")
    public Result<Map<String, Object>> getOverallStats() {
        return Result.success(statService.getOverallStats());
    }
}