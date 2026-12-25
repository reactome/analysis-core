package org.reactome.server.analysis.core.methods;

import org.junit.BeforeClass;
import org.junit.Test;
import org.reactome.server.analysis.core.fixture.AnalysisFixture;
import org.reactome.server.analysis.core.model.HierarchiesData;
import org.reactome.server.analysis.core.model.PathwayNode;
import org.reactome.server.analysis.core.model.PathwayNodeData;
import org.reactome.server.analysis.core.model.resource.MainResource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.reactome.server.analysis.core.fixture.AnalysisFixture.NOT_FOUND;

/**
 * Each FDR is the Benjamini-Hochberg adjustment of the p-values in its list (per resource, all resources, importable
 * resources only): sorted ascending, the i-th of n is min over j >= i of p(j) * n / j, in floating point.
 *
 * <p>The identifiers hit fixture pathway A's branch alone, where each pathway is on one route, so each list holds
 * each pathway once.
 */
public class BenjaminiHochbergTest {

    private static List<PathwayNodeData> hits;

    @BeforeClass
    public static void analyse() {
        AnalysisFixture fixture = AnalysisFixture.build();
        HierarchiesData result = fixture.overRepresentation(
                AnalysisFixture.identifiers("PA0001", "PA0002", "PA0005", "PA0011", "900001", NOT_FOUND), false);
        hits = new ArrayList<>();
        for (PathwayNode node : result.getUniqueHitPathways(null)) {
            hits.add(node.getPathwayNodeData());
        }
    }

    @Test
    public void adjustsTheCombinedList() {
        assertAdjusted(PathwayNodeData::getEntitiesPValue, PathwayNodeData::getEntitiesFDR);
    }

    @Test
    public void adjustsTheImportableList() {
        assertAdjusted(d -> d.getEntitiesPValue(true), d -> d.getEntitiesFDR(true));
    }

    @Test
    public void adjustsEachResourceList() {
        Map<String, MainResource> resources = new HashMap<>();
        hits.forEach(d -> d.getResources().forEach(r -> resources.put(r.getName(), r)));
        assertEquals(2, resources.size());
        for (MainResource resource : resources.values()) {
            assertAdjusted(d -> d.getEntitiesPValue(resource), d -> d.getEntitiesFDR(resource));
        }
    }

    private static void assertAdjusted(Function<PathwayNodeData, Double> pValue, Function<PathwayNodeData, Double> fdr) {
        List<PathwayNodeData> list = new ArrayList<>();
        for (PathwayNodeData data : hits) {
            if (pValue.apply(data) != null) list.add(data);
        }
        assertTrue("a list of several pathways", list.size() > 1);
        list.sort((x, y) -> Double.compare(pValue.apply(x), pValue.apply(y)));
        int n = list.size();
        double running = Double.POSITIVE_INFINITY;
        for (int i = n - 1; i >= 0; i--) {
            double p = pValue.apply(list.get(i));
            running = Math.min(running, p * n / (i + 1));
            double actual = fdr.apply(list.get(i));
            assertEquals("rank " + (i + 1) + " of " + n + ", p " + p, running, actual, running * 1e-12);
        }
    }
}
