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
