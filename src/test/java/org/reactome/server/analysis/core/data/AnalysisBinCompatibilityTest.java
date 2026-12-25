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
 * <p>A file read and written back differs from the file read, even under {@code 74e3ffe}: reading sizes each hash
 * map and set afresh, which can change their order, and loading adds the reverse of each orthology link. So a file
 * read and written back is held to what {@code 74e3ffe} writes for the same file, which is the same bytes when read
 * and written back again.
 *
 * <p>The fixture files and how they were made: {@link CompatibilityFixture}, {@link CompatibilityRoundTrip}.
 */
public class AnalysisBinCompatibilityTest {

    private static final Path WRITTEN_BY_74E3FFE = Paths.get("src", "test", "fixtures", "analysis-74e3ffe.bin");
    private static final Path ROUND_TRIP_BY_74E3FFE =
            Paths.get("src", "test", "fixtures", "analysis-74e3ffe-round-trip.bin");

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

    @Test
    public void writesBackWhat74e3ffeWritesBack() throws Exception {
        File written = folder.newFile("analysis.bin");
        DataContainer read = AnalysisDataUtils.getDataContainer(WRITTEN_BY_74E3FFE.toString());
        AnalysisDataUtils.kryoSerialisation(read, written.getPath());
        assertArrayEquals(Files.readAllBytes(ROUND_TRIP_BY_74E3FFE), Files.readAllBytes(written.toPath()));
    }
}
