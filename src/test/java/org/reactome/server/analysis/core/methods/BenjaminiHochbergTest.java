package org.reactome.server.analysis.core.methods;

import org.junit.BeforeClass;
import org.junit.Test;
import org.reactome.server.analysis.core.fixture.AnalysisFixture;
import org.reactome.server.analysis.core.model.PathwayNode;
import org.reactome.server.analysis.core.model.PathwayNodeData;
import org.reactome.server.analysis.core.model.resource.MainResource;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

import static org.junit.Assert.assertEquals;
import static org.reactome.server.analysis.core.fixture.AnalysisFixture.A;
import static org.reactome.server.analysis.core.fixture.AnalysisFixture.A1;
import static org.reactome.server.analysis.core.fixture.AnalysisFixture.A2;
import static org.reactome.server.analysis.core.fixture.AnalysisFixture.A3;
import static org.reactome.server.analysis.core.fixture.AnalysisFixture.NOT_FOUND;

/**
 * Each FDR is the Benjamini-Hochberg adjustment of the p-values in its list (per resource, all resources, importable
 * resources only), in floating point. The expected values agree with R's {@code p.adjust(p, "BH")}
 * ({@code pmin(1, cummin(n / i * p[o]))}) over {@link EnrichmentAnalysisTest#pinsEachPValue}'s p-values, and with
 * the same adjustment in exact rational arithmetic, to within 1e-15 relative.
 *
 * <p>The identifiers hit fixture pathway A's branch alone, where each pathway is on one route, so each list holds
 * each pathway once. No auxiliary resource is hit, so the importable list is the combined one here.
 */
public class BenjaminiHochbergTest {

    private static Map<Long, PathwayNodeData> hits;

    @BeforeClass
    public static void analyse() {
        AnalysisFixture fixture = AnalysisFixture.build();
        hits = new HashMap<>();
        for (PathwayNode node : fixture.overRepresentation(
                AnalysisFixture.identifiers("PA0001", "PA0002", "PA0005", "PA0011", "900001", NOT_FOUND), false)
                .getUniqueHitPathways(null)) {
            hits.put(node.getPathwayId(), node.getPathwayNodeData());
        }
    }

    @Test
    public void adjustsTheCombinedList() {
        assertFdrs(PathwayNodeData::getEntitiesFDR,
                0.43432172701122695, 0.7928237889669967, 0.43432172701122695, 0.43432172701122695);
    }

    @Test
    public void adjustsTheImportableList() {
        assertFdrs(d -> d.getEntitiesFDR(true),
                0.43432172701122695, 0.7928237889669967, 0.43432172701122695, 0.43432172701122695);
    }

    @Test
    public void adjustsTheUniProtList() {
        MainResource uniprot = EnrichmentAnalysisTest.resource(hits.get(A), "UNIPROT");
        assertFdrs(d -> d.getEntitiesFDR(uniprot),
                0.5591196740136439, 0.7794000412967427, 0.6704310196022805, 0.5591196740136439);
    }

    @Test
    public void adjustsTheChEBIList() {
        MainResource chebi = EnrichmentAnalysisTest.resource(hits.get(A), "CHEBI");
        assertEquals(0.8888888888888888, hits.get(A3).getEntitiesFDR(chebi), 1e-12);
        assertEquals(0.8888888888888888, hits.get(A).getEntitiesFDR(chebi), 1e-12);
    }

    /** The FDRs of A.1, A.2, A.3 and A, in that order. */
    private static void assertFdrs(Function<PathwayNodeData, Double> fdr, double a1, double a2, double a3, double a) {
        assertEquals("A.1", a1, fdr.apply(hits.get(A1)), a1 * 1e-12);
        assertEquals("A.2", a2, fdr.apply(hits.get(A2)), a2 * 1e-12);
        assertEquals("A.3", a3, fdr.apply(hits.get(A3)), a3 * 1e-12);
        assertEquals("A", a, fdr.apply(hits.get(A)), a * 1e-12);
    }
}
