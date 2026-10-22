package com.sims.dao.impl;

import com.sims.util.CsvUtil;
import com.sims.util.DataDir;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 文件型 DAO 抽象基类：统一封装“读文件 / 写文件”模板逻辑（模板方法模式）。
 * 子类只需实现实体 ↔ 文本行的转换，即可获得完整的持久化能力。
 *
 * @param <T> 实体类型
 */
public abstract class AbstractFileDao<T> {

    protected static final Logger LOG = Logger.getLogger(AbstractFileDao.class.getName());

    /** 数据文件名，如 students.csv */
    protected abstract String fileName();

    /** 表头（第一行），便于人工阅读与核对 */
    protected abstract String header();

    /** 实体 → 文本行 */
    protected abstract String toLine(T item);

    /** 文本行 → 实体；解析失败时返回 null 或抛异常，读取会停止并报告记录位置。 */
    protected abstract T fromLine(List<String> fields);

    /** 加载全部实体 */
    public List<T> loadAll() {
        List<T> result = new ArrayList<>();
        File file = DataDir.file(fileName());
        if (!file.exists()) {
            return result;
        }
        try {
            boolean first = true;
            int recordNumber = 0;
            for (String line:CsvUtil.records(Files.readAllLines(file.toPath(),StandardCharsets.UTF_8))) {
                recordNumber++;
                if (first) {          // 跳过表头
                    first = false;
                    if (!CsvUtil.split(line.replace("\uFEFF","")).equals(CsvUtil.split(header())))
                        throw new IllegalStateException("数据文件表头不匹配："+fileName());
                    continue;
                }
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    List<String> fields=CsvUtil.split(line);
                    if (fields.size()!=CsvUtil.split(header()).size())
                        throw new IllegalArgumentException("字段数应为"+CsvUtil.split(header()).size());
                    T item = fromLine(fields);
                    if (item == null) throw new IllegalArgumentException("记录无法解析");
                    result.add(item);
                } catch (RuntimeException ex) {
                    throw new IllegalStateException("数据格式错误："+fileName()+" 第"+recordNumber+"条CSV记录："+ex.getMessage(),ex);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("读取数据文件失败："+fileName(),e);
        }
        return result;
    }

    /** 覆盖写全部实体 */
    public void saveAll(List<T> items) {
        File file = DataDir.file(fileName());
        java.nio.file.Path temporary=null;
        try {
            temporary=Files.createTempFile(file.toPath().getParent(),"sims-",".tmp");
            try (BufferedWriter writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
            writer.write(header());
            writer.newLine();
            for (T item : items) {
                writer.write(toLine(item));
                writer.newLine();
            }
            }
            try { Files.move(temporary,file.toPath(),java.nio.file.StandardCopyOption.ATOMIC_MOVE,java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
            catch (java.nio.file.AtomicMoveNotSupportedException ex) { Files.move(temporary,file.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "写入数据文件失败: " + fileName(), e);
            throw new IllegalStateException("无法保存数据到 " + fileName(), e);
        } finally {
            if (temporary!=null) try { Files.deleteIfExists(temporary); } catch (IOException ignored) { }
        }
    }

    /** 在列表中查找首个满足条件的元素 */
    protected Optional<T> findFirst(List<T> items, java.util.function.Predicate<T> predicate) {
        return items.stream().filter(predicate).findFirst();
    }
}
