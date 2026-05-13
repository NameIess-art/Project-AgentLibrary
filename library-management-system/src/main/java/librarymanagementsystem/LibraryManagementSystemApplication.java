package librarymanagementsystem;

import org.mybatis.spring.annotation.MapperScan; // 1. 引入这个包
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("librarymanagementsystem.mapper") // 2. 加上这一行，强制扫描 mapper 包
public class LibraryManagementSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibraryManagementSystemApplication.class, args);
    }

}