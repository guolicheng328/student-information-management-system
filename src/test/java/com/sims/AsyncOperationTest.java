package com.sims;

import com.sims.ui.gui.UiKit;
import org.junit.Test;
import javax.swing.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;

public class AsyncOperationTest {
    @Test public void slowOperationLeavesEdtResponsiveAndRejectsDuplicateDispatch() throws Exception {
        JPanel panel=new JPanel();JButton button=new JButton("删除");panel.add(button);
        CountDownLatch started=new CountDownLatch(1),release=new CountDownLatch(1),finished=new CountDownLatch(1);
        AtomicInteger writes=new AtomicInteger();AtomicBoolean duplicate=new AtomicBoolean(true);
        SwingUtilities.invokeAndWait(()->{
            UiKit.run(panel,button,"正在删除…",()->{ assertFalse(SwingUtilities.isEventDispatchThread());started.countDown();assertTrue(release.await(5,TimeUnit.SECONDS));return writes.incrementAndGet();},value->{assertTrue(SwingUtilities.isEventDispatchThread());finished.countDown();},ex->{throw new AssertionError(ex);});
            duplicate.set(UiKit.run(panel,button,"重复",()->writes.incrementAndGet(),value->{},ex->{throw new AssertionError(ex);}));
        });
        assertTrue(started.await(5,TimeUnit.SECONDS));assertFalse(duplicate.get());
        AtomicBoolean heartbeat=new AtomicBoolean();SwingUtilities.invokeAndWait(()->{heartbeat.set(true);assertFalse(button.isEnabled());assertEquals("正在删除…",button.getText());});
        assertTrue(heartbeat.get());release.countDown();assertTrue(finished.await(5,TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(()->{assertTrue(button.isEnabled());assertEquals("删除",button.getText());assertFalse(Boolean.TRUE.equals(panel.getClientProperty("sims.busy")));});assertEquals(1,writes.get());
    }
    @Test public void failedOperationRestoresControlsAndExposesFailureWithoutSuccess() throws Exception {
        JPanel panel=new JPanel();JButton button=new JButton("导出");JTextField input=new JTextField("保留输入");panel.add(button);panel.add(input);
        CountDownLatch finished=new CountDownLatch(1);AtomicBoolean success=new AtomicBoolean();
        SwingUtilities.invokeAndWait(()->UiKit.run(panel,button,"正在导出…",()->{throw new java.io.IOException("目标不可写");},value->success.set(true),ex->{assertEquals("目标不可写",ex.getMessage());finished.countDown();}));
        assertTrue(finished.await(5,TimeUnit.SECONDS));assertFalse(success.get());
        SwingUtilities.invokeAndWait(()->{assertTrue(button.isEnabled());assertTrue(input.isEnabled());assertEquals("保留输入",input.getText());assertEquals("目标不可写",panel.getClientProperty("sims.lastError"));});
    }
    @Test public void controlsOriginallyDisabledStayDisabledAfterCompletion() throws Exception {
        JPanel panel=new JPanel();JButton action=new JButton("操作"),edit=new JButton("编辑");edit.setEnabled(false);panel.add(action);panel.add(edit);
        CountDownLatch finished=new CountDownLatch(1);
        SwingUtilities.invokeAndWait(()->UiKit.run(panel,action,"处理中…",()->1,value->finished.countDown(),ex->{throw new AssertionError(ex);}));
        assertTrue(finished.await(5,TimeUnit.SECONDS));SwingUtilities.invokeAndWait(()->{assertTrue(action.isEnabled());assertFalse(edit.isEnabled());});
    }
}
