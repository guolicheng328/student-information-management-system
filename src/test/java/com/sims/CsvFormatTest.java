package com.sims;
import com.sims.util.CsvUtil;
import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class CsvFormatTest {
    @Test public void roundTripsPipesQuotesNewlinesAndTrailingEmptyField() {
        List<String> values=List.of("Name|Major","He said\"Review\"","First line\nSecond line","");
        assertEquals(values,CsvUtil.split(CsvUtil.join(values.toArray())));
    }
    @Test public void legacyUnquotedRowsRemainCompatible() {
        assertEquals(List.of("S1","Zhang Wei",""),CsvUtil.split(" S1 | Zhang Wei |"));
    }
    @Test public void physicalLinesReassembleQuotedRecordsAndRejectTruncation() {
        String record=CsvUtil.join("S1","First line\nSecond line");
        assertEquals(List.of(record),CsvUtil.records(List.of(record.split("\n",-1))));
        assertThrows(IllegalArgumentException.class,() -> CsvUtil.records(List.of("S1|\"Unclosed")));
    }
}
