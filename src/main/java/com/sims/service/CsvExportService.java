package com.sims.service;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;

/** Comma-separated display export, distinct from the pipe-separated A1 persistence format. */
public final class CsvExportService {
    public enum Mode { RAW, EXCEL_SAFE }
    private CsvExportService() { }
    public static void write(Path path,List<List<String>> rows) {
        write(path, rows, Mode.RAW);
    }
    public static void write(Path path,List<List<String>> rows,Mode mode) {
        Path target=path.toAbsolutePath().normalize();
        validateTarget(target);
        Path temporary=null;
        try {
            temporary=Files.createTempFile(target.getParent(),".sims-csv-",".tmp");
            try (Writer writer=Files.newBufferedWriter(temporary,StandardCharsets.UTF_8)) {
                writer.write('\uFEFF');
                for (var row:rows) {
                    writer.write(String.join(",",row.stream().map(v -> quote(prepare(v,mode))).toList()));
                    writer.write("\r\n");
                }
            }
            replace(temporary,target);
            temporary=null;
        } catch (IOException ex) {
            throw new IllegalStateException("Could not export file: "+ex.getMessage(),ex);
        } finally {
            if (temporary!=null) try { Files.deleteIfExists(temporary); }
            catch (IOException ignored) { temporary.toFile().deleteOnExit(); }
        }
    }

    private static void validateTarget(Path target) {
        Path data=com.sims.util.DataDir.dataDir().toPath().toAbsolutePath().normalize();
        Path db=Path.of(System.getProperty("sims.db",data.resolve("derby-project2").toString())).toAbsolutePath().normalize();
        if (target.startsWith(data) || target.startsWith(db)) throw new IllegalArgumentException("Choose an export location outside the data directory");
    }

    static void replace(Path source,Path target) throws IOException {
        try { Files.move(source,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING); }
        catch (AtomicMoveNotSupportedException ex) { Files.move(source,target,StandardCopyOption.REPLACE_EXISTING); }
    }

    @FunctionalInterface interface FileMove { void move(Path source,Path target) throws IOException; }

    static final class BatchRollbackException extends IOException {
        BatchRollbackException(Path backups,Throwable cause) {
            super("Batch export rollback was incomplete; check the original files and backup directory: "+backups,cause);
        }
    }

    static void publishBatch(List<Path> staged,List<Path> targets) throws IOException {
        publishBatch(staged,targets,CsvExportService::replace);
    }

    /** All files are staged and backed up before any destination is replaced. */
    static void publishBatch(List<Path> staged,List<Path> targets,FileMove mover) throws IOException {
        if (staged.isEmpty() || staged.size()!=targets.size()) throw new IllegalArgumentException("Batch export file mismatch");
        Path stagingDir=staged.get(0).getParent();
        List<Path> backups=new ArrayList<>();
        List<Boolean> existed=new ArrayList<>();
        int attempted=0;
        try {
            for (int i=0;i<targets.size();i++) {
                Path target=targets.get(i).toAbsolutePath().normalize();
                validateTarget(target);
                if (!Files.isRegularFile(staged.get(i))) throw new IOException("Export source does not exist: "+staged.get(i));
                boolean present=Files.exists(target,LinkOption.NOFOLLOW_LINKS);
                if (present && !Files.isRegularFile(target,LinkOption.NOFOLLOW_LINKS))
                    throw new IOException("Export destination is not a regular file: "+target);
                existed.add(present);
                if (present) {
                    Path backup=Files.createTempFile(stagingDir,".sims-backup-",".tmp");
                    backups.add(backup);
                    Files.copy(target,backup,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.COPY_ATTRIBUTES);
                } else backups.add(null);
            }
            for (int i=0;i<targets.size();i++) {
                attempted=i+1;
                mover.move(staged.get(i),targets.get(i));
            }
        } catch (IOException | RuntimeException failure) {
            IOException rollbackFailure=null;
            for (int i=attempted-1;i>=0;i--) {
                try {
                    if (existed.get(i)) replace(backups.get(i),targets.get(i));
                    else Files.deleteIfExists(targets.get(i));
                } catch (IOException ex) {
                    if (rollbackFailure==null) rollbackFailure=ex;
                    else rollbackFailure.addSuppressed(ex);
                }
            }
            if (rollbackFailure!=null) {
                BatchRollbackException ex=new BatchRollbackException(stagingDir,failure);
                ex.addSuppressed(rollbackFailure);
                throw ex;
            }
            throw failure;
        }
    }

    private static String prepare(String value,Mode mode) {
        String text=java.util.Objects.toString(value, "");
        return mode==Mode.EXCEL_SAFE && isFormulaLike(text) ? "\t"+text : text;
    }

    private static boolean isFormulaLike(String value) {
        int i=0;
        while (i<value.length()) {
            char c=value.charAt(i);
            if (Character.isWhitespace(c) || Character.isSpaceChar(c) || Character.isISOControl(c)) { i++; continue; }
            if ((c=='+' || c=='-') && isNumber(value.substring(i))) return false;
            return switch (c) {
                case '=', '+', '-', '@', '\uFF1D', '\uFF0B', '\uFF0D', '\uFF20' -> true;
                default -> false;
            };
        }
        return false;
    }

    private static boolean isNumber(String value) {
        try { new java.math.BigDecimal(value.trim()); return true; }
        catch (NumberFormatException ex) { return false; }
    }

    private static String quote(String value) { return "\""+value.replace("\"","\"\"")+"\""; }
}
