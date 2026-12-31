package org.freeplane.n3.nanoxml;

import static org.junit.Assert.assertEquals;

import java.io.IOException;

import org.junit.Test;

public class XMLUtilTest {
    private final XMLEntityResolver resolver = new XMLEntityResolver();

    @Test
    public void readsQuotedTextAndStopsAtTheClosingQuote() throws Exception {
        IXMLReader reader = StdXMLReader.stringReader("'Grüße\t世界\n\"&amp;&#x41;&#66;&#10;'!");

        assertEquals("Grüße 世界 \"&AB\n", XMLUtil.scanString(reader, '&', resolver));
        assertEquals('!', reader.read());
    }

    @Test
    public void keepsQuotesAndWhitespaceFromNestedEntities() throws Exception {
        resolver.addInternalEntity("inner", "\"\t");
        resolver.addInternalEntity("outer", "a&inner;b");

        assertEquals("a\"\tbc", XMLUtil.scanString(StdXMLReader.stringReader("\"&outer;c\""), '&', resolver));
    }

    @Test
    public void preservesNamedAmpersandReferencesWhenScanningParameterEntities() throws Exception {
        resolver.addInternalEntity("word", "text");

        assertEquals("text&amp;!", XMLUtil.scanString(StdXMLReader.stringReader("'%word;&amp;&#33;'"), '%', resolver));
    }

    @Test(expected = XMLParseException.class)
    public void rejectsUnknownEntities() throws Exception {
        XMLUtil.scanString(StdXMLReader.stringReader("'&unknown;'"), '&', resolver);
    }

    @Test(expected = IOException.class)
    public void rejectsUnterminatedReferences() throws Exception {
        XMLUtil.scanString(StdXMLReader.stringReader("'&amp"), '&', resolver);
    }
}
