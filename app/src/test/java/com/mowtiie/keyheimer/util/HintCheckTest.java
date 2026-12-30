package com.mowtiie.keyheimer.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class HintCheckTest {

    private static boolean reveals(String hint, String passphrase) {
        return HintCheck.revealsPassphrase(hint, passphrase.toCharArray());
    }

    @Test
    public void hintContainingThePassphraseIsRejected() {
        assertTrue(reveals("correct horse", "correct horse"));
        assertTrue(reveals("it is CorrectHorse!", "correct horse"));
        assertTrue(reveals("c o r r e c t", "correct"));
    }

    @Test
    public void hintAboutThePassphraseIsAllowed() {
        assertFalse(reveals("four words from the comic", "correct horse"));
        assertFalse(reveals("correct", "correct horse"));
    }

    @Test
    public void emptyValuesRevealNothing() {
        assertFalse(reveals(null, "secret"));
        assertFalse(reveals("", "secret"));
        assertFalse(reveals("hint", ""));
        assertFalse(reveals("hint", "   "));
    }
}
