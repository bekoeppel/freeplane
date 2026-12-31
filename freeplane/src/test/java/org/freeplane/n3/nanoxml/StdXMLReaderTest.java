package org.freeplane.n3.nanoxml;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import java.io.File;
import java.io.Reader;
import java.io.StringReader;
import java.nio.file.Files;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class StdXMLReaderTest {
    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void reusesTheResolvedSystemIdBetweenReads() throws Exception {
        IXMLReader reader = StdXMLReader.stringReader("x");
        assertEquals("file:.", reader.getSystemID());

        reader.setSystemID("file:/maps/main.mm");
        String id = reader.getSystemID();
        reader.read();
        assertSame(id, reader.getSystemID());
    }

    @Test
    public void resolvesRelativeIdsInNestedStreamsAndRestoresTheParent() throws Exception {
        IXMLReader reader = StdXMLReader.stringReader("a");
        reader.setSystemID("file:/maps/main.mm");
        reader.startNewStream(new StringReader("b"), true);
        reader.setSystemID("parts/child.xml");
        assertEquals("file:/maps/parts/child.xml", reader.getSystemID());

        reader.startNewStream(new StringReader("c"));
        reader.setSystemID("../other.xml");
        assertEquals("file:/maps/other.xml", reader.getSystemID());
        assertEquals('c', reader.read());
        assertEquals('b', reader.read());
        assertEquals("file:/maps/parts/child.xml", reader.getSystemID());
        assertEquals('a', reader.read());
        assertEquals("file:/maps/main.mm", reader.getSystemID());
    }

    @Test
    public void opensRelativeFilesAndUpdatesTheSystemId() throws Exception {
        File child = folder.newFile("child.xml");
        Files.write(child.toPath(), new byte[] { 'x' });
        IXMLReader reader = StdXMLReader.stringReader("");
        reader.setSystemID(new File(folder.getRoot(), "main.mm").toURI().toString());

        try (Reader stream = reader.openStream(null, "child.xml")) {
            assertEquals('x', stream.read());
            assertEquals(child.toURI().toString(), reader.getSystemID());
        }
    }
}
