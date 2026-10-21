package com.sims;
import com.sims.util.CsvUtil;
import org.junit.Test;
import java.util.List;
import static org.junit.Assert.*;

public class CsvFormatTest {
    @Test public void roundTripsPipesQuotesNewlinesAndTrailingEmptyField() {
        List<String> values=List.of("姓名|专业","他说\"复核\"","第一行\n第二行","");
        assertEquals(values,CsvUtil.split(CsvUtil.join(values.toArray())));
    }
    @Test public void legacyUnquotedRowsRemainCompatible() {
        assertEquals(List.of("S1","张伟",""),CsvUtil.split(" S1 | 张伟 |"));
    }
    @Test public void physicalLinesReassembleQuotedRecordsAndRejectTruncation() {
        String record=CsvUtil.join("S1","第一行\n第二行");
        assertEquals(List.of(record),CsvUtil.records(List.of(record.split("\n",-1))));
        assertThrows(IllegalArgumentException.class,() -> CsvUtil.records(List.of("S1|\"未闭合")));
    }
}
