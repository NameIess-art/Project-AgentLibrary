package librarymanagementsystem.service.impl;

import librarymanagementsystem.mapper.StatMapper;
import librarymanagementsystem.service.StatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class StatServiceImpl implements StatService {

    @Autowired
    private StatMapper statMapper;

    @Override
    public List<Map<String, Object>> getBookStats() {
        return statMapper.getBookStatsByCatalog();
    }

    @Override
    public List<Map<String, Object>> getBorrowStatsByDept() {
        return statMapper.getBorrowStatsByDept();
    }

    @Override
    public List<Map<String, Object>> getBorrowStatsByHour() {
        return statMapper.getBorrowStatsByHour();
    }

    @Override
    public Map<String, Object> getOverallStats() {
        return statMapper.getOverallStats();
    }
}