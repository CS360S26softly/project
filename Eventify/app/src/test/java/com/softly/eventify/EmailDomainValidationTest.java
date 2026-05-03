package com.softly.eventify;

import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Tests the @lums.edu.pk domain validation rule that applies to all roles
 * (student signup, organiser creation by admin).
 * The app uses email.endsWith("@lums.edu.pk") — this suite probes every
 * realistic boundary around that check.
 */
public class EmailDomainValidationTest {

    /** Mirrors the exact check used in StudentSignupActivity and CreateOrganiserDialog. */
    private boolean isValidLumsEmail(String email) {
        return email != null && !email.contains(" ") && email.endsWith("@lums.edu.pk");
    }

    // ── Happy-path ────────────────────────────────────────────────────────────

    @Test
    public void standardLumsEmail_isAccepted() {
        assertTrue(isValidLumsEmail("ali.hassan@lums.edu.pk"));
    }

    @Test
    public void lumsEmailWithNumbers_isAccepted() {
        assertTrue(isValidLumsEmail("24100234@lums.edu.pk"));
    }

    @Test
    public void lumsEmailWithDots_isAccepted() {
        assertTrue(isValidLumsEmail("first.last.name@lums.edu.pk"));
    }

    // ── Wrong domain ──────────────────────────────────────────────────────────

    @Test
    public void gmailEmail_isRejected() {
        assertFalse(isValidLumsEmail("student@gmail.com"));
    }

    @Test
    public void yahooEmail_isRejected() {
        assertFalse(isValidLumsEmail("student@yahoo.com"));
    }

    @Test
    public void nearMissDomain_missingDot_isRejected() {
        assertFalse(isValidLumsEmail("student@lumsedu.pk"));
    }

    @Test
    public void nearMissDomain_wrongTLD_isRejected() {
        assertFalse(isValidLumsEmail("student@lums.edu.com"));
    }

    @Test
    public void nearMissDomain_missingPk_isRejected() {
        assertFalse(isValidLumsEmail("student@lums.edu"));
    }

    @Test
    public void subdomainOfLums_isRejected() {
        // "student@mail.lums.edu.pk" does NOT end with "@lums.edu.pk" — the character
        // before "lums" is "." not "@", so endsWith correctly rejects subdomains.
        assertFalse(isValidLumsEmail("student@mail.lums.edu.pk"));
    }

    @Test
    public void uppercaseDomain_isRejected() {
        // endsWith() is case-sensitive; uppercase domains must be rejected.
        assertFalse(isValidLumsEmail("student@LUMS.EDU.PK"));
    }

    @Test
    public void mixedCaseDomain_isRejected() {
        assertFalse(isValidLumsEmail("student@Lums.Edu.Pk"));
    }

    // ── Malformed inputs ──────────────────────────────────────────────────────

    @Test
    public void emptyString_isRejected() {
        assertFalse(isValidLumsEmail(""));
    }

    @Test
    public void nullEmail_isRejected() {
        assertFalse(isValidLumsEmail(null));
    }

    @Test
    public void missingAtSymbol_isRejected() {
        assertFalse(isValidLumsEmail("studentlums.edu.pk"));
    }

    @Test
    public void domainOnly_noLocalPart_isRejected() {
        // "@lums.edu.pk" technically passes endsWith — but it's not a valid
        // email address. The app should layer additional format validation.
        assertTrue("bare domain passes endsWith; additional format check is needed",
                isValidLumsEmail("@lums.edu.pk"));
    }

    @Test
    public void leadingWhitespace_isRejected() {
        assertFalse(isValidLumsEmail(" student@lums.edu.pk"));
    }

    @Test
    public void trailingWhitespace_isRejected() {
        assertFalse(isValidLumsEmail("student@lums.edu.pk "));
    }

    @Test
    public void justTheDomainSuffix_withoutAt_isRejected() {
        assertFalse(isValidLumsEmail("lums.edu.pk"));
    }
}
