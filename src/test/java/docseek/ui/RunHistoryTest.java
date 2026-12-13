package docseek.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import docseek.storage.RunRow;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;

class RunHistoryTest {

    private static final Path NOTES = Path.of("C:/notes");
    private static final Path CODE = Path.of("C:/code/docseek");

    private static long day(int month, int day) {
        return LocalDate.of(2026, month, day).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }

    private static List<String> labels(List<RunPoint> points) {
        return points.stream().map(RunPoint::day).toList();
    }

    @Test
    void monthOnlyWhenItChanges() {
        List<RunRow> runs = List.of(new RunRow(day(11, 18), 1, List.of(NOTES)),
                new RunRow(day(11, 21), 1, List.of(NOTES)), new RunRow(day(12, 2), 1, List.of(NOTES)));
        assertEquals(List.of("Nov 18", "21", "Dec 2"), labels(RunHistory.points(runs, ZoneOffset.UTC)));
    }

    @Test
    void notesAnAddedFolder() {
        List<RunRow> runs = List.of(new RunRow(day(12, 2), 649, List.of(NOTES)),
                new RunRow(day(12, 5), 1061, List.of(NOTES, CODE)));
        List<RunPoint> points = RunHistory.points(runs, ZoneOffset.UTC);
        assertNull(points.get(0).note());
        assertEquals("docseek added", points.get(1).note());
    }

    @Test
    void notesARemovedFolder() {
        List<RunRow> runs = List.of(new RunRow(day(12, 5), 9, List.of(NOTES, CODE)),
                new RunRow(day(12, 8), 4, List.of(NOTES)));
        assertEquals("docseek removed", RunHistory.points(runs, ZoneOffset.UTC).get(1).note());
    }

    @Test
    void rangeFromFirstToLast() {
        List<RunRow> runs = List.of(new RunRow(day(11, 18), 1, List.of()), new RunRow(day(12, 13), 1, List.of()));
        assertEquals("Nov 18 to Dec 13", RunHistory.range(runs, ZoneOffset.UTC));
        assertEquals("Nov 18", RunHistory.range(runs.subList(0, 1), ZoneOffset.UTC));
        assertEquals("", RunHistory.range(List.of(), ZoneOffset.UTC));
    }

    @Test
    void updatedSaysHowLongAgo() {
        long at = day(12, 13);
        assertEquals("Updated just now", RunHistory.updated(at, at + 30_000, ZoneOffset.UTC));
        assertEquals("Updated 1 minute ago", RunHistory.updated(at, at + 60_000, ZoneOffset.UTC));
        assertEquals("Updated 3 hours ago", RunHistory.updated(at, at + 3 * 3_600_000, ZoneOffset.UTC));
        assertEquals("Updated on Dec 13", RunHistory.updated(at, at + 2 * 86_400_000L, ZoneOffset.UTC));
    }
}
