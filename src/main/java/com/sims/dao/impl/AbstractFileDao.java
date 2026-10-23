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


public abstract class AbstractFileDao<T> {

    protected static final Logger LOG = Logger.getLogger(AbstractFileDao.class.getName());


    protected abstract String fileName();


    protected abstract String header();


    protected abstract String toLine(T item);


    protected abstract T fromLine(List<String> fields);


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
                if (first) {
                    first = false;
                    if (!CsvUtil.split(line.replace("\uFEFF","")).equals(CsvUtil.split(header())))
                        throw new IllegalStateException("Data file header mismatch: "+fileName());
                    continue;
                }
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    List<String> fields=CsvUtil.split(line);
                    if (fields.size()!=CsvUtil.split(header()).size())
                        throw new IllegalArgumentException("Expected field count: "+CsvUtil.split(header()).size());
                    T item = fromLine(fields);
                    if (item == null) throw new IllegalArgumentException("Record could not be parsed");
                    result.add(item);
                } catch (RuntimeException ex) {
                    throw new IllegalStateException("Invalid data format: "+fileName()+" row "+recordNumber+" CSV record: "+ex.getMessage(),ex);
                }
            }
        } catch (IOException e) {
            throw new IllegalStateException("Could not read data file: "+fileName(),e);
        }
        return result;
    }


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
            LOG.log(Level.SEVERE, "Failed to write data file: " + fileName(), e);
            throw new IllegalStateException("Could not save data to " + fileName(), e);
        } finally {
            if (temporary!=null) try { Files.deleteIfExists(temporary); } catch (IOException ignored) { }
        }
    }


    protected Optional<T> findFirst(List<T> items, java.util.function.Predicate<T> predicate) {
        return items.stream().filter(predicate).findFirst();
    }
}
