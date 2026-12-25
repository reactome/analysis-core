package org.reactome.server.analysis.core.methods;

import org.junit.BeforeClass;
import org.junit.Test;
import org.reactome.server.analysis.core.fixture.AnalysisFixture;
import org.reactome.server.analysis.core.model.AnalysisIdentifier;
import org.reactome.server.analysis.core.model.HierarchiesData;
import org.reactome.server.analysis.core.model.PathwayNode;
import org.reactome.server.analysis.core.model.PathwayNodeData;
import org.reactome.server.analysis.core.model.resource.MainResource;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.reactome.server.analysis.core.fixture.AnalysisFixture.A;
import static org.reactome.server.analysis.core.fixture.AnalysisFixture.A1;
import static org.reactome.server.analysis.core.fixture.AnalysisFixture.A2;
import static org.reactome.server.analysis.core.fixture.AnalysisFixture.A3;
import static org.reactome.server.analysis.core.fixture.AnalysisFixture.NOT_FOUND;

/** What an analysis over the fixture finds and counts, before any statistic. */
public class EnrichmentAnalysisTest {

    private static HierarchiesData result;

    @BeforeClass
    public static void analyse() {
        AnalysisFixture fixture = AnalysisFixture.build();
        result = fixture.overRepresentation(
                AnalysisFixture.identifiers("PA0001", "PA0002", "PA0005", "PA0011", "900001", NOT_FOUND), false);
    }

    private static Map<Long, PathwayNodeData> hits() {
        Map<Long, PathwayNodeData> rtn = new HashMap<>();
        for (PathwayNode node : result.getUniqueHitPathways(null)) {
            rtn.put(node.getPathwayId(), node.getPathwayNodeData());
        }
        return rtn;
    }

    @Test
    public void hitsEveryPathwayAboveAFoundIdentifierAndNoOther() {
        assertEquals(new TreeSet<>(Set.of(A, A1, A2, A3)), new TreeSet<>(hits().keySet()));
    }

    @Test
    public void countsWhatIsFoundOfWhatEachPathwayHolds() {
        Map<Long, PathwayNodeData> hits = hits();
        // pathway -> found / total entities, then found / total reactions
        assertCounts(hits.get(A1), 2, 4, 1, 2);
        assertCounts(hits.get(A2), 1, 6, 1, 3);
        assertCounts(hits.get(A3), 2, 5, 1, 2);
        assertCounts(hits.get(A), 5, 15, 3, 7);
    }

    @Test
    public void countsEachResourceApart() {
        PathwayNodeData a3 = hits().get(A3);
        Map<String, String> byResource = new HashMap<>();
        for (MainResource resource : a3.getResources()) {
            byResource.put(resource.getName(), a3.getEntitiesFound(resource) + "/" + a3.getEntitiesCount(resource));
        }
        assertEquals(Map.of("UNIPROT", "1/3", "CHEBI", "1/2"), byResource);
    }

    @Test
    public void takesTheRatioOverTheSpeciesEntities() {
        // 23 UniProt and 3 ChEBI entities in the species
        assertEquals(4 / 26d, hits().get(A1).getEntitiesRatio(), 0d);
    }

    /**
     * Each p-value is the binomial upper tail P(X >= k), X ~ Binomial(n, ratio): k the entities found, ratio the
     * pathway's entities over the species', n the identifiers mapped in the list's resources plus those not found
     * (6 for all resources, 5 for UniProt, 2 for ChEBI). The expected values were computed apart from this code, in
     * exact rational arithmetic (Python's fractions: 1 - sum over i < k of C(n, i) ratio^i (1 - ratio)^(n - i)),
     * then rounded to a double.
     */
    @Test
    public void pinsEachPValue() {
        Map<Long, PathwayNodeData> hits = hits();
        MainResource uniprot = resource(hits.get(A), "UNIPROT");
        MainResource chebi = resource(hits.get(A), "CHEBI");

        // all resources: n = 6, of 26 entities
        assertPValue(hits.get(A1), null, 2, 4 / 26d, 0.23258347284924677);
        assertPValue(hits.get(A2), null, 1, 6 / 26d, 0.7928237889669966);
        assertPValue(hits.get(A3), null, 2, 5 / 26d, 0.3257412952584202);
        assertPValue(hits.get(A), null, 5, 15 / 26d, 0.19911373836731472);
        // UniProt: n = 5, of 23 entities
        assertPValue(hits.get(A1), uniprot, 2, 4 / 23d, 0.21034056140264742);
        assertPValue(hits.get(A2), uniprot, 1, 6 / 23d, 0.7794000412967426);
        assertPValue(hits.get(A3), uniprot, 1, 3 / 23d, 0.5028232647017102);
        assertPValue(hits.get(A), uniprot, 4, 13 / 23d, 0.279559837006822);
        // ChEBI: n = 2, of 3 entities
        assertPValue(hits.get(A3), chebi, 1, 2 / 3d, 0.8888888888888888);
        assertPValue(hits.get(A), chebi, 1, 2 / 3d, 0.8888888888888888);
    }

    static MainResource resource(PathwayNodeData data, String name) {
        return data.getResources().stream().filter(r -> r.getName().equals(name)).findFirst().orElseThrow();
    }

    private static void assertPValue(PathwayNodeData data, MainResource resource, int k, double ratio, double p) {
        String where = resource == null ? "all" : resource.getName();
        assertEquals(where + " k", k, (resource == null ? data.getEntitiesFound() : data.getEntitiesFound(resource)).intValue());
        assertEquals(where + " ratio", ratio, resource == null ? data.getEntitiesRatio() : data.getEntitiesRatio(resource), 0d);
        double actual = resource == null ? data.getEntitiesPValue() : data.getEntitiesPValue(resource);
        assertEquals(where + " p", p, actual, p * 1e-12);
    }

    @Test
    public void reportsTheIdentifiersNotFound() {
        Set<String> notFound = result.getNotFound().stream().map(AnalysisIdentifier::getId).collect(Collectors.toSet());
        assertEquals(Set.of(NOT_FOUND), notFound);
    }

    private static void assertCounts(PathwayNodeData data, int found, int total, int reactionsFound, int reactions) {
        assertEquals("entities found", found, data.getEntitiesFound().intValue());
        assertEquals("entities", total, data.getEntitiesCount().intValue());
        assertEquals("reactions found", reactionsFound, data.getReactionsFound().intValue());
        assertEquals("reactions", reactions, data.getReactionsCount().intValue());
    }
}
