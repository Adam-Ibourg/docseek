package docseek.ui;

import docseek.storage.RunRow;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// turns saved runs into what the stats chart and the rail footer show, no JavaFX so it can be tested
final class RunHistory {

    private static final DateTimeFormatter MONTH_DAY = DateTimeFormatter.ofPattern("MMM d", Locale.US);

    private RunHistory() {
    }

    // "Nov 18", "21", "25", "Dec 2": the month only when it changes; a note when folders were added or removed
    static List<RunPoint> points(List<RunRow> runs, ZoneId zone) {
        List<RunPoint> points = new ArrayList<>();
        LocalDate before = null;
        List<Path> foldersBefore = null;
        for (RunRow run : runs) {
            LocalDate day = date(run.at(), zone);
            String label = before == null || day.getMonth() != before.getMonth() || day.getYear() != before.getYear()
                    ? MONTH_DAY.format(day) : String.valueOf(day.getDayOfMonth());
            points.add(new RunPoint(label, run.documents(), foldersBefore == null ? null : note(foldersBefore, run.folders())));
            before = day;
            foldersBefore = run.folders();
        }
        return points;
    }

    // "docseek added", "M111 removed", or null when the folders stayed the same
    private static String note(List<Path> before, List<Path> now) {
        List<String> parts = new ArrayList<>();
        for (Path folder : now) {
            if (!before.contains(folder)) {
                parts.add(StatsController.name(folder) + " added");
            }
        }
        for (Path folder : before) {
            if (!now.contains(folder)) {
                parts.add(StatsController.name(folder) + " removed");
            }
        }
        return parts.isEmpty() ? null : String.join(", ", parts);
    }

    // "Nov 18 to Dec 13", one day alone, or nothing before the first run
    static String range(List<RunRow> runs, ZoneId zone) {
        if (runs.isEmpty()) {
            return "";
        }
        String first = MONTH_DAY.format(date(runs.get(0).at(), zone));
        String last = MONTH_DAY.format(date(runs.get(runs.size() - 1).at(), zone));
        return first.equals(last) ? first : first + " to " + last;
    }

    // second line of the rail footer
    static String updated(long at, long now, ZoneId zone) {
        long minutes = Math.max(0, (now - at) / 60_000);
        if (minutes < 1) {
            return "Updated just now";
        } else if (minutes < 60) {
            return "Updated " + minutes + (minutes == 1 ? " minute ago" : " minutes ago");
        } else if (minutes < 24 * 60) {
            long hours = minutes / 60;
            return "Updated " + hours + (hours == 1 ? " hour ago" : " hours ago");
        }
        return "Updated on " + MONTH_DAY.format(date(at, zone));
    }

    private static LocalDate date(long millis, ZoneId zone) {
        return Instant.ofEpochMilli(millis).atZone(zone).toLocalDate();
    }
}
