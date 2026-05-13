package librarymanagementsystem.service.impl;

import librarymanagementsystem.mapper.ReaderMapper;
import librarymanagementsystem.pojo.Reader;
import librarymanagementsystem.service.ReaderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReaderServiceImpl implements ReaderService {

    @Autowired
    private ReaderMapper readerMapper;

    @Override
    public Reader login(Integer rdId, String password) {
        Reader reader = readerMapper.findById(rdId);
        if (reader == null) throw new RuntimeException("无此用户");
        if (!reader.getRdPwd().equals(password)) throw new RuntimeException("密码错误");
        if ("挂失".equals(reader.getRdStatus())) throw new RuntimeException("借书证已挂失，禁止登录");
        if ("注销".equals(reader.getRdStatus())) throw new RuntimeException("借书证已注销，禁止登录");
        return reader;
    }

    @Override
    public void changePassword(Integer rdId, String oldPwd, String newPwd) {
        Reader reader = readerMapper.findById(rdId);
        if (reader == null) throw new RuntimeException("用户不存在");
        if (!reader.getRdPwd().equals(oldPwd)) throw new RuntimeException("旧密码错误");
        readerMapper.updatePwd(rdId, newPwd);
    }

    @Override
    public List<Reader> getAllUsers() {
        return readerMapper.findAll();
    }

    @Override
    public List<Reader> getAdmins() {
        return readerMapper.findAdmins();
    }

    @Override
    public void setRoles(Integer operatorId, Integer targetId, Integer roles) {
        Reader operator = readerMapper.findById(operatorId);
        if (operator == null || (operator.getRdAdminRoles() & 8) == 0) {
            throw new RuntimeException("操作失败：您没有【系统管理】权限！");
        }
        readerMapper.updateRoles(targetId, roles);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Reader reissueCard(Integer oldRdId) {
        Reader oldReader = readerMapper.findById(oldRdId);
        if (oldReader == null) throw new RuntimeException("原证号不存在");
        if ("注销".equals(oldReader.getRdStatus())) throw new RuntimeException("原证已注销");

        Reader newReader = new Reader();
        // 复制信息
        newReader.setRdName(oldReader.getRdName());
        newReader.setRdSex(oldReader.getRdSex());
        newReader.setRdType(oldReader.getRdType());
        newReader.setRdDept(oldReader.getRdDept());
        newReader.setRdPhone(oldReader.getRdPhone());
        newReader.setRdEmail(oldReader.getRdEmail());
        newReader.setRdPhoto(oldReader.getRdPhoto()); // 复制照片
        newReader.setRdBorrowQty(oldReader.getRdBorrowQty());
        newReader.setRdAdminRoles(0); // 补办证默认无管理权限

        readerMapper.insert(newReader);

        // 转移借阅记录
        readerMapper.transferBorrowRecords(oldRdId, newReader.getRdId());

        // 原证注销
        readerMapper.updateStatus(oldRdId, "注销");
        readerMapper.resetBorrowQty(oldRdId);

        return newReader;
    }
}