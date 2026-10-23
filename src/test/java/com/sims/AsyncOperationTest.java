package com.sims;

import com.sims.ui.gui.UiKit;
import org.junit.Test;
import javax.swing.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import static org.junit.Assert.*;

public class AsyncOperationTest {
    @Test public void slowOperationLeavesEdtResponsiveAndRejectsDuplicateDispatch() throws Exception {
        JPanel panel=new JPanel();JButton button=new JButton("Delete");panel.add(button);
        CountDownLatch started=new CountDownLatch(1),release=new CountDownLatch(1),finished=new CountDownLatch(1);
        AtomicInteger writes=new AtomicInteger();AtomicBoolean duplicate=new AtomicBoolean(true);
        SwingUtilities.invokeAndWait(()->{
            UiKit.run(panel,button,"Deleting...",()->{ assertFalse(SwingUtilities.isEventDispatchThread());started.countDown();assertTrue(release.await(5,TimeUnit.SECONDS));return writes.incrementAndGet();},value->{assertTrue(SwingUtilities.isEventDispatchThread());finished.countDown();},ex->{throw new AssertionError(ex);});
            duplicate.set(UiKit.run(panel,button,"Duplicate",()->writes.incrementAndGet(),value->{},ex->{throw new AssertionError(ex);}));
        });
        assertTrue(started.await(5,TimeUnit.SECONDS));assertFalse(duplicate.get());
        AtomicBoolean heartbeat=new AtomicBoolean();SwingUtilities.invokeAndWait(()->{heartbeat.set(true);assertFalse(button.isEnabled());assertEquals("Deleting...",button.getText());});
        assertTrue(heartbeat.get());release.countDown();assertTrue(finished.await(5,TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(()->{assertTrue(button.isEnabled());assertEquals("Delete",button.getText());assertFalse(Boolean.TRUE.equals(panel.getClientProperty("sims.busy")));});assertEquals(1,writes.get());
    }
    @Test public void failedOperationRestoresControlsAndExposesFailureWithoutSuccess() throws Exception {
        JPanel panel=new JPanel();JButton button=new JButton("Export");JTextField input=new JTextField("keep input");panel.add(button);panel.add(input);
        CountDownLatch finished=new CountDownLatch(1);AtomicBoolean success=new AtomicBoolean();
        SwingUtilities.invokeAndWait(()->UiKit.run(panel,button,"Exporting...",()->{throw new java.io.IOException("Destination is not writable");},value->success.set(true),ex->{assertEquals("Destination is not writable",ex.getMessage());finished.countDown();}));
        assertTrue(finished.await(5,TimeUnit.SECONDS));assertFalse(success.get());
        SwingUtilities.invokeAndWait(()->{assertTrue(button.isEnabled());assertTrue(input.isEnabled());assertEquals("keep input",input.getText());assertEquals("Destination is not writable",panel.getClientProperty("sims.lastError"));});
    }
    @Test public void controlsOriginallyDisabledStayDisabledAfterCompletion() throws Exception {
        JPanel panel=new JPanel();JButton action=new JButton("Action"),edit=new JButton("Edit");edit.setEnabled(false);panel.add(action);panel.add(edit);
        CountDownLatch finished=new CountDownLatch(1);
        SwingUtilities.invokeAndWait(()->UiKit.run(panel,action,"Processing…",()->1,value->finished.countDown(),ex->{throw new AssertionError(ex);}));
        assertTrue(finished.await(5,TimeUnit.SECONDS));SwingUtilities.invokeAndWait(()->{assertTrue(action.isEnabled());assertFalse(edit.isEnabled());});
    }
}
