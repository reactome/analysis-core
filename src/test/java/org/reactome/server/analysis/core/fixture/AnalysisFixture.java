package org.reactome.server.analysis.core.fixture;

import org.reactome.server.analysis.core.data.AnalysisData;
import org.reactome.server.analysis.core.data.HierarchiesDataContainer;
import org.reactome.server.analysis.core.methods.EnrichmentAnalysis;
import org.reactome.server.analysis.core.model.AnalysisIdentifier;
import org.reactome.server.analysis.core.model.AnalysisReaction;
import org.reactome.server.analysis.core.model.DataContainer;
import org.reactome.server.analysis.core.model.DatabaseInfo;
import org.reactome.server.analysis.core.model.EntityNode;
import org.reactome.server.analysis.core.model.HierarchiesData;
import org.reactome.server.analysis.core.model.IdentifiersMap;
import org.reactome.server.analysis.core.model.InteractorNode;
import org.reactome.server.analysis.core.model.PathwayNode;
import org.reactome.server.analysis.core.model.SpeciesNode;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.Set;

import static org.reactome.server.analysis.core.fixture.FixtureBuilder.reaction;

/**
 * A small human hierarchy for analyses. Placeholder pathways, reactions and identifiers only.
 *
 * <pre>
 * A   R-FIX-1000  (top level)
 *   A.1 R-FIX-1100  llp  UniProt PA0001-PA0004; interactor PX0001 binds PA0001 here
 *   A.2 R-FIX-1200  llp  UniProt PA0005-PA0010
 *   A.3 R-FIX-1300  llp  UniProt PA0011-PA0013, ChEBI 900001-900002
 * B   R-FIX-2000  (top level)
 *   B.1 R-FIX-2100  llp  UniProt PB0001-PB0005
 *     B.3 R-FIX-2300  llp (inherited from B.1)  UniProt PB0009-PB0010, ChEBI 900003
 *   B.2 R-FIX-2200       UniProt PB0006-PB0008
 *     B.3 R-FIX-2300  (the same pathway on a second route; not llp here)
 * </pre>
 *
 * A's pathways are each on one route; B.3 is on two, with routes that disagree on llp.
 */
public final class AnalysisFixture {

    public static final long A = 1000L;
    public static final long A1 = 1100L;
    public static final long A2 = 1200L;
    public static final long A3 = 1300L;
    public static final long B = 2000L;
    public static final long B1 = 2100L;
    public static final long B2 = 2200L;
    public static final long B3 = 2300L;

    public static final String UNIPROT = "UniProt";
    public static final String CHEBI = "ChEBI";

    /** An identifier the fixture does not hold. */
    public static final String NOT_FOUND = "FIXNOTFOUND";

    private final SpeciesNode human;
    private final DataContainer container;

    private AnalysisFixture() {
        FixtureBuilder b = new FixtureBuilder();
        human = b.species(48887L, "9606", "Homo sapiens");

        PathwayNode a = b.topLevel(human, "R-FIX-1000", A, "Fixture pathway A", false);
        b.child(a, "R-FIX-1100", A1, "Fixture pathway A.1", true, 0);
        b.child(a, "R-FIX-1200", A2, "Fixture pathway A.2", true, 1);
        b.child(a, "R-FIX-1300", A3, "Fixture pathway A.3", true, 2);

        PathwayNode bTop = b.topLevel(human, "R-FIX-2000", B, "Fixture pathway B", false);
        PathwayNode b1 = b.child(bTop, "R-FIX-2100", B1, "Fixture pathway B.1", true, 0);
        PathwayNode b2 = b.child(bTop, "R-FIX-2200", B2, "Fixture pathway B.2", false, 1);
        b.child(b1, "R-FIX-2300", B3, "Fixture pathway B.3", true, 0);
        b.child(b2, "R-FIX-2300", B3, "Fixture pathway B.3", false, 0);

        AnalysisReaction a11 = reaction(5110L, "R-FIX-5110");
        AnalysisReaction a12 = reaction(5120L, "R-FIX-5120");
        EntityNode pa0001 = b.entity(human, UNIPROT, "PA0001", A1, a11);
        b.entity(human, UNIPROT, "PA0002", A1, a11);
        b.entity(human, UNIPROT, "PA0003", A1, a12);
        b.entity(human, UNIPROT, "PA0004", A1, a11, a12);

        AnalysisReaction a21 = reaction(5210L, "R-FIX-5210");
        AnalysisReaction a22 = reaction(5220L, "R-FIX-5220");
        AnalysisReaction a23 = reaction(5230L, "R-FIX-5230");
        b.entity(human, UNIPROT, "PA0005", A2, a21);
        b.entity(human, UNIPROT, "PA0006", A2, a21);
        b.entity(human, UNIPROT, "PA0007", A2, a22);
        b.entity(human, UNIPROT, "PA0008", A2, a22);
        b.entity(human, UNIPROT, "PA0009", A2, a23);
        b.entity(human, UNIPROT, "PA0010", A2, a23);

        AnalysisReaction a31 = reaction(5310L, "R-FIX-5310");
        AnalysisReaction a32 = reaction(5320L, "R-FIX-5320");
        b.entity(human, UNIPROT, "PA0011", A3, a31);
        b.entity(human, UNIPROT, "PA0012", A3, a31);
        b.entity(human, UNIPROT, "PA0013", A3, a32);
        b.entity(null, CHEBI, "900001", A3, a31);
        b.entity(null, CHEBI, "900002", A3, a32);

        AnalysisReaction b11 = reaction(6110L, "R-FIX-6110");
        AnalysisReaction b12 = reaction(6120L, "R-FIX-6120");
        b.entity(human, UNIPROT, "PB0001", B1, b11);
        b.entity(human, UNIPROT, "PB0002", B1, b11);
        b.entity(human, UNIPROT, "PB0003", B1, b12);
        b.entity(human, UNIPROT, "PB0004", B1, b12);
        b.entity(human, UNIPROT, "PB0005", B1, b12);

        AnalysisReaction b21 = reaction(6210L, "R-FIX-6210");
        b.entity(human, UNIPROT, "PB0006", B2, b21);
        b.entity(human, UNIPROT, "PB0007", B2, b21);
        b.entity(human, UNIPROT, "PB0008", B2, b21);

        AnalysisReaction b31 = reaction(6310L, "R-FIX-6310");
        b.entity(human, UNIPROT, "PB0009", B3, b31);
        b.entity(human, UNIPROT, "PB0010", B3, b31);
        b.entity(null, CHEBI, "900003", B3, b31);

        b.interactor(UNIPROT, "PX0001", pa0001.getIdentifier(), A1, a11);

        container = b.build(new DatabaseInfo("fixture", 0, 0L));
        container.initialize(); // as AnalysisDataUtils does when it loads the file
    }

    public static AnalysisFixture build() {
        return new AnalysisFixture();
    }

    public SpeciesNode human() {
        return human;
    }

    public DataContainer container() {
        return container;
    }

    public static Set<AnalysisIdentifier> identifiers(String... ids) {
        Set<AnalysisIdentifier> rtn = new LinkedHashSet<>();
        Arrays.stream(ids).map(AnalysisIdentifier::new).forEach(rtn::add);
        return rtn;
    }

    /**
     * An over-representation analysis of {@code identifiers}, as the service runs one: the analysis takes a copy of
     * the hierarchies from the pool ({@code HierarchiesDataContainer}), which this fills with one copy first.
     */
    public HierarchiesData overRepresentation(Set<AnalysisIdentifier> identifiers, boolean includeInteractors) {
        HierarchiesDataContainer.put(container.getHierarchiesData());
        AnalysisData data = new AnalysisData() {
            @Override
            public IdentifiersMap<EntityNode> getEntitiesMap() {
                return container.getEntitiesMap();
            }

            @Override
            public IdentifiersMap<InteractorNode> getInteractorsMap() {
                return container.getInteractorsMap();
            }
        };
        return new EnrichmentAnalysis(data).overRepresentation(identifiers, null, includeInteractors);
    }
}
