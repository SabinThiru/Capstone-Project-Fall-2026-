package com.campuspath.backend.user;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class UserAccountTest {

    private static User newUser() {
        return new User("sub-1", null, "test@my.unt.edu", "Test Student", "ts1234");
    }

    @Test
    void newStudentsStartUnverified() {
        User u = newUser();
        assertThat(u.isEmailVerified()).isFalse();
        assertThat(u.getEmailVerifiedAt()).isNull();
    }

    @Test
    void markingVerifiedKeepsTheFirstTime() throws InterruptedException {
        User u = newUser();
        u.markEmailVerified();
        Instant first = u.getEmailVerifiedAt();
        Thread.sleep(5);
        u.markEmailVerified();

        assertThat(u.isEmailVerified()).isTrue();
        assertThat(u.getEmailVerifiedAt()).isEqualTo(first);
    }

    @Test
    void acceptingTermsRecordsTheVersionAndTime() {
        User u = newUser();
        u.acceptTerms(UserService.TERMS_VERSION);

        assertThat(u.getTermsVersion()).isEqualTo("1.1");
        assertThat(u.getTermsAcceptedAt()).isNotNull();
    }
}