package com.campuspath.backend.schedule;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.campuspath.backend.schedule.ScheduleConflicts.CommitmentSlot;
import com.campuspath.backend.schedule.ScheduleConflicts.Conflict;
import com.campuspath.backend.schedule.ScheduleConflicts.EventSlot;

// Plain unit test: no database, no Spring.
class ScheduleConflictsTest {

    private static LocalTime t(int h, int m) { return LocalTime.of(h, m); }
    private static LocalDate dec(int day) { return LocalDate.of(2026, 12, day); }   // Dec 7, 2026 is a Monday

    private static final EventSlot BIO_EXAM = new EventSlot(1L, "Bio exam", dec(8), t(10, 0), t(11, 0));
    private static final CommitmentSlot MONDAY_CLASS =
            new CommitmentSlot(5L, "CSCE 3444", 1, dec(1), dec(18), t(9, 30), t(10, 50));
    private static final CommitmentSlot WEDNESDAY_SHIFT =
            new CommitmentSlot(6L, "Library shift", 3, dec(1), null, t(13, 0), t(17, 0));

    private static final List<EventSlot> EVENTS = List.of(BIO_EXAM);
    private static final List<CommitmentSlot> COMMITMENTS = List.of(MONDAY_CLASS, WEDNESDAY_SHIFT);

    private static String eventConflict(EventSlot e) {
        return ScheduleConflicts.forEvent(e, EVENTS, COMMITMENTS).map(Conflict::title).orElse("none");
    }

    private static String commitmentConflict(CommitmentSlot c) {
        return ScheduleConflicts.forCommitment(c, COMMITMENTS, EVENTS).map(Conflict::title).orElse("none");
    }

    @Test
    void eventsOverlappingOnTheSameDayConflict() {
        assertThat(eventConflict(new EventSlot(null, "Study", dec(8), t(10, 30), t(11, 30)))).isEqualTo("Bio exam");
    }

    @Test
    void backToBackAndOtherDaysAreFine() {
        assertThat(eventConflict(new EventSlot(null, "Study", dec(8), t(11, 0), t(12, 0)))).isEqualTo("none");
        assertThat(eventConflict(new EventSlot(null, "Study", dec(9), t(10, 30), t(11, 30)))).isEqualTo("none");
    }

    @Test
    void editingAnItemDoesNotConflictWithItself() {
        assertThat(eventConflict(new EventSlot(1L, "Bio exam", dec(8), t(10, 15), t(11, 15)))).isEqualTo("none");
        assertThat(commitmentConflict(new CommitmentSlot(5L, "CSCE 3444", 1, dec(1), dec(18), t(9, 0), t(10, 0))))
                .isEqualTo("none");
    }

    @Test
    void eventsConflictWithWeeklyCommitmentsOnlyInsideTheirDates() {
        assertThat(eventConflict(new EventSlot(null, "Dentist", dec(14), t(10, 0), t(10, 30)))).isEqualTo("CSCE 3444");
        assertThat(eventConflict(new EventSlot(null, "Dentist", dec(21), t(10, 0), t(10, 30)))).isEqualTo("none");
        // No end date keeps going
        assertThat(eventConflict(new EventSlot(null, "Meeting", LocalDate.of(2027, 5, 5), t(14, 0), t(15, 0))))
                .isEqualTo("Library shift");
    }

    @Test
    void commitmentsConflictOnTheSameWeekdayWithOverlappingDates() {
        assertThat(commitmentConflict(new CommitmentSlot(null, "Gym", 1, dec(10), dec(31), t(10, 0), t(11, 0))))
                .isEqualTo("CSCE 3444");
        assertThat(commitmentConflict(new CommitmentSlot(null, "Gym", 1, dec(19), dec(31), t(10, 0), t(11, 0))))
                .isEqualTo("none");
    }

    @Test
    void commitmentsConflictWithEventsOnTheirWeekday() {
        // Bio exam is Tuesday Dec 8
        assertThat(commitmentConflict(new CommitmentSlot(null, "Gym", 2, dec(1), dec(31), t(10, 30), t(11, 30))))
                .isEqualTo("Bio exam");
    }

    @Test
    void messageMatchesTheSchedulePage() {
        assertThat(new Conflict("CSCE 3444", t(10, 0), t(11, 20)).message()).isEqualTo(
                "Time conflict: “CSCE 3444” already uses 10:00 AM – 11:20 AM. "
                        + "Please schedule this at a different time.");
    }
}