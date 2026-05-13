package librarymanagementsystem.service.impl;

import librarymanagementsystem.service.BackupService;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.*;

@Service
public class BackupServiceImpl implements BackupService {

    // ★★★ 请根据您的数据库实际配置修改此处 ★★★
    private static final String DB_USER = "root";
    // ↓↓↓↓↓↓ 请将 "123456" 修改为您本地数据库的真实密码 ↓↓↓↓↓↓
    private static final String DB_PASS = "2759573797.LJC";
    private static final String DB_NAME = "Library";

    // 备份文件存放路径
    private static final String BACKUP_DIR = "backup";

    @Override
    public String createBackup() {
        File dir = new File(BACKUP_DIR);
        if (!dir.exists()) dir.mkdirs();

        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String fileName = "library_backup_" + timeStamp + ".sql";
        String filePath = dir.getAbsolutePath() + File.separator + fileName;

        try {
            List<String> commands = new ArrayList<>();
            String os = System.getProperty("os.name").toLowerCase();

            // 构建 mysqldump 命令
            String cmdStr;
            if (os.contains("win")) {
                commands.add("cmd");
                commands.add("/c");
                cmdStr = String.format("mysqldump -u%s --databases %s --result-file=\"%s\"",
                        DB_USER, DB_NAME, filePath);
                commands.add(cmdStr);
            } else {
                commands.add("/bin/sh");
                commands.add("-c");
                cmdStr = String.format("mysqldump -u%s %s > %s",
                        DB_USER, DB_NAME, filePath);
                commands.add(cmdStr);
            }

            ProcessBuilder pb = new ProcessBuilder(commands);
            Map<String, String> env = pb.environment();
            env.put("MYSQL_PWD", DB_PASS); // 环境变量传递密码

            pb.redirectErrorStream(true);
            Process process = pb.start();

            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            StringBuilder output = new StringBuilder();
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }

            int exitCode = process.waitFor();
            File backupFile = new File(filePath);
            if (backupFile.exists() && backupFile.length() > 0) {
                return fileName;
            } else {
                throw new RuntimeException("备份失败 (ExitCode: " + exitCode + ")。输出信息: " + output.toString());
            }

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("备份失败：" + e.getMessage());
        }
    }

    @Override
    public List<Map<String, Object>> getBackupList() {
        List<Map<String, Object>> list = new ArrayList<>();
        File dir = new File(BACKUP_DIR);
        if (dir.exists() && dir.isDirectory()) {
            File[] files = dir.listFiles((d, name) -> name.endsWith(".sql"));
            if (files != null) {
                for (File f : files) {
                    Map<String, Object> map = new HashMap<>();
                    map.put("name", f.getName());
                    map.put("size", String.format("%.2f KB", f.length() / 1024.0));
                    map.put("date", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date(f.lastModified())));
                    map.put("path", f.getAbsolutePath());
                    list.add(map);
                }
            }
        }
        list.sort((a, b) -> ((String) b.get("date")).compareTo((String) a.get("date")));
        return list;
    }

    // ★★★ 新增：恢复逻辑 ★★★
    @Override
    public void restoreBackup(String fileName) {
        File dir = new File(BACKUP_DIR);
        String filePath = dir.getAbsolutePath() + File.separator + fileName;
        File backupFile = new File(filePath);

        if (!backupFile.exists()) {
            throw new RuntimeException("备份文件不存在：" + fileName);
        }

        try {
            List<String> commands = new ArrayList<>();
            // 使用 mysql 命令进行恢复
            // 格式: mysql -u[user] [database] < [file]
            // 注意：这里我们使用 ProcessBuilder 的 redirectInput 功能，而不是命令行的 < 重定向，这样更稳定

            // 1. 构建命令（不包含 < 重定向符号）
            // Windows 和 Linux 下直接调用 mysql 可执行文件通常是可以的，
            // 但为了保险，还是通过 cmd /c 或 /bin/sh 调用
            String os = System.getProperty("os.name").toLowerCase();
            if (os.contains("win")) {
                // Windows: 直接调用 mysql，通过 Java 流输入文件
                commands.add("mysql");
                commands.add("-u" + DB_USER);
                // 注意：mysql 命令通常不需要显式指定 --databases，因为 sql 文件里包含了 USE db; 语句
                // 但如果备份时没有 --databases 选项，这里可能需要指定库名
            } else {
                commands.add("mysql");
                commands.add("-u" + DB_USER);
            }

            ProcessBuilder pb = new ProcessBuilder(commands);

            // 2. 传递密码
            Map<String, String> env = pb.environment();
            env.put("MYSQL_PWD", DB_PASS);

            // 3. ★关键★：将备份文件作为标准输入流传递给 mysql 进程
            pb.redirectInput(backupFile);
            pb.redirectErrorStream(true);

            Process process = pb.start();

            // 读取输出（用于调试错误）
            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;
            StringBuilder output = new StringBuilder();
            while ((line = reader.readLine()) != null) {
                output.append(line).append("\n");
            }

            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new RuntimeException("数据恢复失败 (ExitCode: " + exitCode + ")。错误信息: " + output.toString());
            }

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("恢复过程发生错误：" + e.getMessage());
        }
    }
}