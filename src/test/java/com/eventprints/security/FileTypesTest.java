package com.eventprints.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FileTypesTest {

    @Test
    void allowedAndBlockedExtensions() {
        assertNotNull(FileTypes.forExtension("pdf"));
        assertNotNull(FileTypes.forExtension("jpeg"));
        assertNull(FileTypes.forExtension("svg"));
        assertNull(FileTypes.forExtension("html"));
        assertNull(FileTypes.forExtension("jsp"));
        assertNull(FileTypes.forExtension(null));
    }

    @Test
    void signatureMustMatch() {
        byte[] pdf = {'%', 'P', 'D', 'F', '-', '1', '.', '7'};
        byte[] html = {'<', 'h', 't', 'm', 'l', '>', ' ', ' '};
        assertTrue(FileTypes.matchesSignature(FileTypes.forExtension("pdf"), pdf, 8));
        assertFalse(FileTypes.matchesSignature(FileTypes.forExtension("pdf"), html, 8));
        assertFalse(FileTypes.matchesSignature(FileTypes.forExtension("png"), pdf, 8));
        assertTrue(FileTypes.matchesSignature(FileTypes.forExtension("ai"), pdf, 8));
        assertFalse(FileTypes.matchesSignature(FileTypes.forExtension("pdf"), pdf, 2));
    }

    @Test
    void namesAreCleaned() {
        assertEquals("poster.pdf", FileTypes.cleanName("C:\\Users\\x\\poster.pdf"));
        assertEquals("poster.pdf", FileTypes.cleanName("../../etc/poster.pdf"));
        assertEquals("a_b_.png", FileTypes.cleanName("a<b>.png"));
        assertEquals("pdf", FileTypes.extension("Final.PDF"));
        assertEquals("file", FileTypes.cleanName("  "));
    }
}
