package librarymanagementsystem.service;

import librarymanagementsystem.pojo.ReaderType;
import java.util.List;

public interface ReaderTypeService {
    List<ReaderType> getAll();
    void add(ReaderType readerType);
    void update(ReaderType readerType);
    void delete(Integer id);
}