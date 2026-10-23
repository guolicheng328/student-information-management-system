package com.sims.ui.gui.panel;

import com.sims.dao.DaoFactory;
import com.sims.model.Student;
import com.sims.service.Services;
import com.sims.ui.gui.UiTheme;

import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Window;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

/** Exercises report-page student loading against delayed, stale and failed reads. */
public final class ReportStudentComboUiRegression {
    private static final Student S1 = student("S1", "Initial student");
    private static final Student S2 = student("S2", "Current selection");
    private static final Student STALE = student("S2", "Stale result");
    private static final Student LATEST = student("S2", "Latest result");
    private static final Student S3 = student("S3", "New student");

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws Exception {
        UiTheme.install();
        Path work = Files.createTempDirectory(Path.of("target"), "report-student-loader-");
        CountDownLatch staleStarted = new CountDownLatch(1);
        CountDownLatch releaseStale = new CountDownLatch(1);
        CountDownLatch staleReturned = new CountDownLatch(1);
        AtomicInteger calls = new AtomicInteger();
        AtomicBoolean failNext = new AtomicBoolean();
        var reader = (java.util.function.Supplier<List<Student>>) () -> {
            int call = calls.incrementAndGet();
            if (call == 2) {
                staleStarted.countDown();
                await(releaseStale);
                staleReturned.countDown();
                return List.of(S1, STALE);
            }
            if (call == 3) return List.of(LATEST, S3);
            if (failNext.compareAndSet(true, false)) throw new IllegalStateException("Simulated student list failure");
            return List.of(S1, S2);
        };

        try (Services services = new Services(DaoFactory.derby(work.resolve("db")))) {
            ReportPanel[] panelRef = new ReportPanel[1];
            edt(() -> panelRef[0] = new ReportPanel(services, reader));
            ReportPanel panel = panelRef[0];
            JComboBox<?> combo = combo(panel);
            waitFor(() -> !loading(combo) && combo.getItemCount() == 2, "initial load did not finish");
            edt(() -> combo.setSelectedIndex(1));
            check(selected(combo).startsWith("S2 "), "could not select fixture student");
            System.out.println("PASS initial student list loads asynchronously");

            FutureTask<Void> refresh = new FutureTask<>(() -> { panel.reloadStudentCombo(); return null; });
            long startedAt = System.nanoTime();
            SwingUtilities.invokeLater(refresh);
            refresh.get(500, TimeUnit.MILLISECONDS);
            long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
            check(elapsedMs < 500, "refresh blocked the EDT for " + elapsedMs + "ms");
            check(staleStarted.await(3, TimeUnit.SECONDS), "delayed read did not start");
            panelOnEdt(panel);
            waitFor(() -> combo.getItemCount() == 2 && selected(combo).contains("Latest result"), "newest read did not apply");
            check(selected(combo).startsWith("S2 "), "refresh did not preserve the selected student id");
            releaseStale.countDown();
            check(staleReturned.await(3, TimeUnit.SECONDS), "stale read did not return");
            Thread.sleep(250);
            check(selected(combo).contains("Latest result"), "stale result overwrote the newest list");
            check(selected(combo).startsWith("S2 "), "newest selection was not preserved");
            System.out.println("PASS EDT remains responsive; current selection survives refresh; stale completion is ignored");

            List<String> beforeFailure = items(combo);
            String selectedBeforeFailure = selected(combo);
            failNext.set(true);
            Timer dismiss = new Timer(75, event -> {
                for (Window window : Window.getWindows()) {
                    if (window instanceof JDialog dialog && dialog.isVisible() && "Loading failed".equals(dialog.getTitle())) dialog.dispose();
                }
            });
            dismiss.start();
            edt(panel::reloadStudentCombo);
            waitFor(() -> !loading(combo) && combo.getCursor().getType() == Cursor.DEFAULT_CURSOR,
                    "failed read did not restore loading state");
            dismiss.stop();
            check(items(combo).equals(beforeFailure), "failed read replaced the existing student list");
            check(selected(combo).equals(selectedBeforeFailure), "failed read changed the selected student");
            System.out.println("PASS read failure preserves the existing list and selection, then restores controls");

            edt(panel::reloadStudentCombo);
            waitFor(() -> !loading(combo) && combo.getItemCount() == 2 && selected(combo).startsWith("S2 "),
                    "reload did not recover after a failed read");
            System.out.println("PASS a subsequent reload succeeds after failure");
            edt(() -> { for (Window window : Window.getWindows()) window.dispose(); });
        } finally {
            releaseStale.countDown();
        }
        System.out.println("REPORT_STUDENT_COMBO_UI_SUCCESS: 4 checks");
        System.exit(0);
    }

    private static Student student(String id, String name) {
        return new Student(id, name, "Female", "Software Engineering", "Test class", "Test college", "", "2024");
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("timed out waiting for test gate");
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
    }

    private static void panelOnEdt(ReportPanel panel) throws Exception { edt(panel::reloadStudentCombo); }

    private static JComboBox<?> combo(ReportPanel panel) throws Exception {
        var field = ReportPanel.class.getDeclaredField("studentCombo");
        field.setAccessible(true);
        return (JComboBox<?>) field.get(panel);
    }

    private static boolean loading(JComboBox<?> combo) {
        return Boolean.TRUE.equals(combo.getClientProperty("sims.loading"));
    }

    private static String selected(JComboBox<?> combo) {
        final String[] value = new String[1];
        runEdt(() -> value[0] = String.valueOf(combo.getSelectedItem()));
        return value[0];
    }

    private static List<String> items(JComboBox<?> combo) {
        final java.util.ArrayList<String> value = new java.util.ArrayList<>();
        runEdt(() -> { for (int i = 0; i < combo.getItemCount(); i++) value.add(String.valueOf(combo.getItemAt(i))); });
        return List.copyOf(value);
    }

    private static void waitFor(BooleanSupplier condition, String message) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < deadline) {
            final boolean[] result = new boolean[1];
            runEdt(() -> result[0] = condition.getAsBoolean());
            if (result[0]) return;
            Thread.sleep(15);
        }
        throw new AssertionError(message);
    }

    private static void edt(Runnable action) throws Exception { SwingUtilities.invokeAndWait(action); }

    private static void runEdt(Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) action.run();
        else {
            try { SwingUtilities.invokeAndWait(action); }
            catch (Exception ex) { throw new RuntimeException(ex); }
        }
    }
}
