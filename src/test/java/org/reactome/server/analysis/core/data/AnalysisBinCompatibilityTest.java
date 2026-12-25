package org.reactome.server.analysis.core.data;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.reactome.server.analysis.core.fixture.CompatibilityFixture;
import org.reactome.server.analysis.core.fixture.FixtureDescription;
import org.reactome.server.analysis.core.model.DataContainer;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

/**
 * The {@code analysis.bin} format is unchanged from analysis-core {@code 74e3ffe}, the commit that wrote release 99's
 * file: these classes read the fixture file it wrote, and write the same bytes for the same fixture. So the file's
 * builder, the service and biomodels-mapper can each move to a later commit on its own.
 *
 * <p>"The same bytes" is for the same data, not for a file read and written back: reading sizes each hash map and
 * set afresh, which can change their order, and loading adds the reverse of each orthology link. A file read and
 * written back by {@code 74e3ffe} itself differs from the file it read.
 *
 * <p>The fixture file and how it was made: {@link CompatibilityFixture}.
 */
public class AnalysisBinCompatibilityTest {

    private static final Path WRITTEN_BY_74E3FFE = Paths.get("src", "test", "fixtures", "analysis-74e3ffe.bin");

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void readsTheFileWrittenBy74e3ffe() throws Exception {
        DataContainer read = AnalysisDataUtils.getDataContainer(WRITTEN_BY_74E3FFE.toString());
        DataContainer built = CompatibilityFixture.build();
        built.initialize(); // as reading does
        assertEquals(FixtureDescription.describe(built), FixtureDescription.describe(read));
    }

    @Test
    public void writesTheBytes74e3ffeWrote() throws Exception {
        File written = folder.newFile("analysis.bin");
        AnalysisDataUtils.kryoSerialisation(CompatibilityFixture.build(), written.getPath());
        assertArrayEquals(Files.readAllBytes(WRITTEN_BY_74E3FFE), Files.readAllBytes(written.toPath()));
    }
}
