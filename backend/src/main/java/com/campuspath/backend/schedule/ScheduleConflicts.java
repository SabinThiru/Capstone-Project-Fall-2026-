package com.campuspath.backend.schedule;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;


public final class ScheduleConflicts {

    public record EventSlot(Long id, String title, LocalDate date, LocalTime start, LocalTime end) { }

    public record CommitmentSlot(Long id, String title, Integer dayOfWeek, LocalDate startDate,
                                 LocalDate endDate, LocalTime start, LocalTime end) { }

    public record Conflict(String title, LocalTime start, LocalTime end) {
        private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.US);

        public String message() {
            return "Time conflict: “" + title + "” already uses " + TIME.format(start) + " – "
                    + TIME.format(end) + ". Please schedule this at a different time.";
        }
    }

    private ScheduleConflicts() { }

    public static Optional<Conflict> forEvent(EventSlot candidate, List<EventSlot> events,
                                              List<CommitmentSlot> commitments) {
        for (EventSlot e : events) {
            if (!sameId(e.id(), candidate.id())
                    && e.date().equals(candidate.date())
                    && overlaps(candidate.start(), candidate.end(), e.start(), e.end())) {
                return Optional.of(new Conflict(e.title(), e.start(), e.end()));
            }
        }
        for (CommitmentSlot c : commitments) {
            if (occursOn(c, candidate.date())
                    && overlaps(candidate.start(), candidate.end(), c.start(), c.end())) {
                return Optional.of(new Conflict(c.title(), c.start(), c.end()));
            }
        }
        return Optional.empty();
    }

    public static Optional<Conflict> forCommitment(CommitmentSlot candidate, List<CommitmentSlot> commitments,
                                                   List<EventSlot> events) {
        if (candidate.dayOfWeek() == null) return Optional.empty();

        for (CommitmentSlot c : commitments) {
            if (!sameId(c.id(), candidate.id())
                    && Objects.equals(c.dayOfWeek(), candidate.dayOfWeek())
                    && datesOverlap(candidate.startDate(), candidate.endDate(), c.startDate(), c.endDate())
                    && overlaps(candidate.start(), candidate.end(), c.start(), c.end())) {
                return Optional.of(new Conflict(c.title(), c.start(), c.end()));
            }
        }
        for (EventSlot e : events) {
            if (occursOn(candidate, e.date())
                    && overlaps(candidate.start(), candidate.end(), e.start(), e.end())) {
                return Optional.of(new Conflict(e.title(), e.start(), e.end()));
            }
        }
        return Optional.empty();
    }

    static boolean overlaps(LocalTime aStart, LocalTime aEnd, LocalTime bStart, LocalTime bEnd) {
        return aStart.isBefore(bEnd) && bStart.isBefore(aEnd);
    }

    static boolean occursOn(CommitmentSlot c, LocalDate date) {
        return c.dayOfWeek() != null
                && date.getDayOfWeek().getValue() == c.dayOfWeek()
                && !date.isBefore(c.startDate())
                && (c.endDate() == null || !date.isAfter(c.endDate()));
    }

    static boolean datesOverlap(LocalDate aStart, LocalDate aEnd, LocalDate bStart, LocalDate bEnd) {
        boolean aStartsBeforeBEnds = bEnd == null || !aStart.isAfter(bEnd);
        boolean bStartsBeforeAEnds = aEnd == null || !bStart.isAfter(aEnd);
        return aStartsBeforeBEnds && bStartsBeforeAEnds;
    }

    private static boolean sameId(Long a, Long b) {
        return a != null && a.equals(b);
    }
}