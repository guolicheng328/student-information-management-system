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
                    return List.of(student("旧学院", "旧专业", "旧班级"));
                }
                return List.of(student("新学院", "新专业", "新班级"));
            });
            reference.set(bar);
            bar.setOnChange(() -> {
                if (contains(combo(bar, "scopeCollege"), "新学院")) newOptionsApplied.countDown();
            });
        });

        try {
            assertTrue(firstStarted.await(5, TimeUnit.SECONDS));
            CountDownLatch eventHandled = new CountDownLatch(1);
            SwingUtilities.invokeLater(() -> {
                reference.get().reloadAll();
                eventHandled.countDown();
            });
            assertTrue("界面线程应能在第一次数据库读取等待期间响应刷新", eventHandled.await(1, TimeUnit.SECONDS));
            assertTrue(newOptionsApplied.await(5, TimeUnit.SECONDS));

            SwingUtilities.invokeAndWait(() -> {
                ScopeFilterBar bar = reference.get();
                combo(bar, "scopeCollege").setSelectedItem("新学院");
                assertTrue(contains(combo(bar, "scopeMajor"), "新专业"));
                combo(bar, "scopeMajor").setSelectedItem("新专业");
                assertTrue(contains(combo(bar, "scopeClass"), "新班级"));
            });
            assertEquals("级联选择应只使用已加载的数据", 2, reads.get());
        } finally {
            releaseFirst.countDown();
        }

        assertTrue(firstFinished.await(5, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(() -> {
            assertTrue(contains(combo(reference.get(), "scopeCollege"), "新学院"));
            assertEquals("新学院", reference.get().selectedCollege());
        });
    }

    private static Student student(String college, String major, String className) {
        return new Student("S1", "学生", "女", major, className, college, "", "2025");
    }

    @SuppressWarnings("unchecked")
    private static JComboBox<String> combo(ScopeFilterBar bar, String name) {
        for (java.awt.Component component : bar.getComponents()) {
            if (component instanceof JComboBox<?> candidate && name.equals(candidate.getName()))
                return (JComboBox<String>) candidate;
        }
        throw new AssertionError("找不到筛选框：" + name);
    }

    private static boolean contains(JComboBox<String> combo, String item) {
        for (int i=0; i<combo.getItemCount(); i++) if (item.equals(combo.getItemAt(i))) return true;
        return false;
    }
}
