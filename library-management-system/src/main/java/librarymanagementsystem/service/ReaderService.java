package librarymanagementsystem.service;

import librarymanagementsystem.pojo.Reader;
import java.util.List;

public interface ReaderService {

    /**
     * 读者登录
     * @param rdId 借书证号
     * @param password 密码
     * @return 登录成功的读者信息，失败则返回null
     */
    Reader login(Integer rdId, String password);

    /**
     * 修改密码
     * @param rdId 读者ID
     * @param oldPwd 旧密码
     * @param newPwd 新密码
     */
    void changePassword(Integer rdId, String oldPwd, String newPwd);

    /**
     * 获取所有用户（用于用户管理页面）
     * @return 用户列表
     */
    List<Reader> getAdmins();

    /**
     * 设置用户权限（由系统管理员操作）
     * @param operatorId 操作员ID
     * @param targetId 目标用户ID
     * @param roles 权限值
     */
    void setRoles(Integer operatorId, Integer targetId, Integer roles);

    /**
     * 获取所有用户（用于权限分配）
     */
    List<Reader> getAllUsers();

    /**
     * 补办借书证
     * @param oldRdId 旧读者ID
     * @return 新读者对象
     */
    Reader reissueCard(Integer oldRdId);
}