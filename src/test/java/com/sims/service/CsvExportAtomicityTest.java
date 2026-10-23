package com.sims.service;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

public class CsvExportAtomicityTest {
    @Rule public TemporaryFolder temp=new TemporaryFolder();

    @Before public void configure() {
        System.setProperty("sims.data.dir",temp.getRoot().toPath().resolve("data").toString());
    }

    @After public void restore() { System.clearProperty("sims.data.dir"); }

    @Test public void interruptedSingleExportPreservesExistingFileAndRemovesTemporaryFile() throws Exception {
        Path directory=temp.newFolder("single").toPath();
        Path target=directory.resolve("students.csv");
        Files.writeString(target,"old complete file");
        FileTime oldTime=FileTime.fromMillis(1_700_000_000_000L);
        Files.setLastModifiedTime(target,oldTime);
        List<List<String>> interrupted=new AbstractList<>() {
            public int size() { return 2; }
            public List<String> get(int index) {
                if (index==1) throw new IllegalStateException("simulated row failure after writing header");
                return List.of("header");
            }
        };

        assertThrows(IllegalStateException.class,() -> CsvExportService.write(target,interrupted));
        assertEquals("old complete file",Files.readString(target));
        assertEquals(oldTime,Files.getLastModifiedTime(target));
        try (var files=Files.list(directory)) { assertEquals(List.of(target),files.toList()); }
    }

    @Test public void successfulSingleExportReplacesTheTargetWithoutLeavingTemporaryFiles() throws Exception {
        Path directory=temp.newFolder("successful").toPath();
        Path target=directory.resolve("students.csv");
        Files.writeString(target,"old");
        CsvExportService.write(target,List.of(List.of("Name"),List.of("Zhang San")));
        assertTrue(Files.readString(target).contains("\"Zhang San\""));
        try (var files=Files.list(directory)) { assertEquals(List.of(target),files.toList()); }
    }

    @Test public void failureDuringBatchPublicationRestoresOldFilesAndRemovesNewOnes() throws Exception {
        Path directory=temp.newFolder("batch").toPath();
        Path staging=Files.createDirectory(directory.resolve("staging"));
        List<Path> sources=new ArrayList<>(),targets=new ArrayList<>();
        for (int i=0;i<6;i++) {
            sources.add(staging.resolve("table"+i+".csv"));
            targets.add(directory.resolve("table"+i+".csv"));
            Files.writeString(sources.get(i),"new "+i);
            if (i%2==0) Files.writeString(targets.get(i),"old "+i);
        }
        FileTime oldTime=FileTime.fromMillis(1_700_000_000_000L);
        Files.setLastModifiedTime(targets.get(0),oldTime);
        int[] moves={0};

        assertThrows(java.io.IOException.class,() -> CsvExportService.publishBatch(sources,targets,(source,target) -> {
            if (++moves[0]==3) throw new java.io.IOException("simulated third-file failure");
            CsvExportService.replace(source,target);
        }));

        assertEquals(3,moves[0]);
        for (int i=0;i<6;i++) {
            if (i%2==0) assertEquals("old "+i,Files.readString(targets.get(i)));
            else assertFalse(Files.exists(targets.get(i)));
        }
        assertEquals(oldTime,Files.getLastModifiedTime(targets.get(0)));
    }
}
