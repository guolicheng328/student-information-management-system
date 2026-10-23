package com.sims;

import com.sims.model.Student;
import com.sims.ui.gui.ScopeFilterBar;
import org.junit.Test;

import javax.swing.JComboBox;
import javax.swing.SwingUtilities;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ScopeFilterBarAsyncTest {
    @Test public void slowReadDoesNotBlockSelectionAndStaleResultCannotReplaceNewOptions() throws Exception {
        CountDownLatch firstStarted = new CountDownLatch(1);
        CountDownLatch releaseFirst = new CountDownLatch(1);
        CountDownLatch firstFinished = new CountDownLatch(1);
        CountDownLatch newOptionsApplied = new CountDownLatch(1);
        AtomicInteger reads = new AtomicInteger();
        AtomicReference<ScopeFilterBar> reference = new AtomicReference<>();

        SwingUtilities.invokeAndWait(() -> {
            ScopeFilterBar bar = new ScopeFilterBar(() -> {
                if (reads.incrementAndGet() == 1) {
                    firstStarted.countDown();
                    try { assertTrue(releaseFirst.await(5, TimeUnit.SECONDS)); }
                    catch (InterruptedException ex) { throw new RuntimeException(ex); }
                    finally { firstFinished.countDown(); }
                    return List.of(student("Old college", "Old major", "Old class"));
                }
                return List.of(student("New college", "New major", "New class"));
            });
            reference.set(bar);
            bar.setOnChange(() -> {
                if (contains(combo(bar, "scopeCollege"), "New college")) newOptionsApplied.countDown();
            });
        });

        try {
            assertTrue(firstStarted.await(5, TimeUnit.SECONDS));
            CountDownLatch eventHandled = new CountDownLatch(1);
            SwingUtilities.invokeLater(() -> {
                reference.get().reloadAll();
                eventHandled.countDown();
            });
            assertTrue("The UI thread should handle refresh while the first database read is pending", eventHandled.await(1, TimeUnit.SECONDS));
            assertTrue(newOptionsApplied.await(5, TimeUnit.SECONDS));

            SwingUtilities.invokeAndWait(() -> {
                ScopeFilterBar bar = reference.get();
                combo(bar, "scopeCollege").setSelectedItem("New college");
                assertTrue(contains(combo(bar, "scopeMajor"), "New major"));
                combo(bar, "scopeMajor").setSelectedItem("New major");
                assertTrue(contains(combo(bar, "scopeClass"), "New class"));
            });
            assertEquals("Cascading selection should use only loaded data", 2, reads.get());
        } finally {
            releaseFirst.countDown();
        }

        assertTrue(firstFinished.await(5, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(contains(combo(reference.get(), "scopeCollege"), "New college"));
            assertEquals("New college", reference.get().selectedCollege());
        });
    }

    private static Student student(String college, String major, String className) {
        return new Student("S1", "Student", "Female", major, className, college, "", "2025");
    }

    @SuppressWarnings("unchecked")
    private static JComboBox<String> combo(ScopeFilterBar bar, String name) {
        for (java.awt.Component component : bar.getComponents()) {
            if (component instanceof JComboBox<?> candidate && name.equals(candidate.getName()))
                return (JComboBox<String>) candidate;
        }
        throw new AssertionError("Filter not found: " + name);
    }

    private static boolean contains(JComboBox<String> combo, String item) {
        for (int i=0; i<combo.getItemCount(); i++) if (item.equals(combo.getItemAt(i))) return true;
        return false;
    }
}
