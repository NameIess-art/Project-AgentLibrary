package librarymanagementsystem.service.impl;

import librarymanagementsystem.mapper.ReaderTypeMapper;
import librarymanagementsystem.pojo.ReaderType;
import librarymanagementsystem.service.ReaderTypeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class ReaderTypeServiceImpl implements ReaderTypeService {

    @Autowired
    private ReaderTypeMapper readerTypeMapper;

    @Override
    public List<ReaderType> getAll() {
        return readerTypeMapper.findAll();
    }

    @Override
    public void add(ReaderType readerType) {
        // 这里可以加校验，比如 ID 是否已存在
        readerTypeMapper.insert(readerType);
    }

    @Override
    public void update(ReaderType readerType) {
        readerTypeMapper.update(readerType);
    }

    @Override
    public void delete(Integer id) {
        // 实际业务中应该检查是否有读者属于该类型，如果有则不能删
        readerTypeMapper.delete(id);
    }
}