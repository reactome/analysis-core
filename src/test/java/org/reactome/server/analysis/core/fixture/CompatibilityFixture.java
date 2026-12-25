package org.reactome.server.analysis.core.fixture;

import org.reactome.server.analysis.core.data.AnalysisDataUtils;
import org.reactome.server.analysis.core.model.AnalysisReaction;
import org.reactome.server.analysis.core.model.DataContainer;
import org.reactome.server.analysis.core.model.DatabaseInfo;
import org.reactome.server.analysis.core.model.EntityNode;
import org.reactome.server.analysis.core.model.Modification;
import org.reactome.server.analysis.core.model.PathwayNode;
import org.reactome.server.analysis.core.model.PsiModNode;
import org.reactome.server.analysis.core.model.SpeciesNode;

import java.util.ArrayList;
import java.util.List;

import static org.reactome.server.analysis.core.fixture.FixtureBuilder.reaction;

/**
 * The fixture of the {@code analysis.bin} compatibility test: something of every kind the file holds (two species,
 * a pathway chain in each, entities with and without a species, a modification with a parent term, aliases, an
 * orthology, an interactor), placeholder names and identifiers only.
 *
 * <p>Each species has one top-level pathway and each pathway one child and one route. A set of pathway nodes is
 * written in the order of the nodes' identity hash codes, which change with whatever the JVM hashed before, so a set
 * of two nodes is not always written to the same bytes, not even by the same classes. Every other set and map here
 * is keyed by values whose hash codes are fixed.
 *
 * <p>{@code src/test/fixtures/analysis-74e3ffe.bin} is this fixture as analysis-core {@code 74e3ffe} writes it: this
 * class and {@link FixtureBuilder}, compiled against that commit's classes, run with the file's path as argument.
 * {@code analysis-74e3ffe-round-trip.bin} beside it is that file read and written back by the same commit
 * ({@code data.CompatibilityRoundTrip}).
 */
public final class CompatibilityFixture {

    private CompatibilityFixture() {
    }

    public static DataContainer build() {
        FixtureBuilder b = new FixtureBuilder();
        SpeciesNode human = b.species(48887L, "9606", "Homo sapiens");
        SpeciesNode mouse = b.species(48892L, "10090", "Mus musculus");

        PathwayNode h1 = b.topLevel(human, "R-FIX-1000", 1000L, "Fixture pathway H", false);
        PathwayNode h2 = b.child(h1, "R-FIX-1100", 1100L, "Fixture pathway H.1", false, 0);
        b.child(h2, "R-FIX-1110", 1110L, "Fixture pathway H.1.1", true, 0);

        PathwayNode m1 = b.topLevel(mouse, "R-FIX-3000", 3000L, "Fixture pathway M", false);
        b.child(m1, "R-FIX-3100", 3100L, "Fixture pathway M.1", true, 0);

        AnalysisReaction r1 = reaction(5110L, "R-FIX-5110");
        AnalysisReaction r2 = reaction(5120L, "R-FIX-5120");
        AnalysisReaction r3 = reaction(5100L, "R-FIX-5100");
        AnalysisReaction m = reaction(7110L, "R-FIX-7110");

        PsiModNode parent = new PsiModNode("MOD:90000");
        PsiModNode term = new PsiModNode("MOD:90001");
        term.addParent(parent);
        List<Modification> modifications = new ArrayList<>();
        modifications.add(new Modification(42L, term));

        EntityNode pa1 = b.entity(human, "UniProt", "PA0001", 1110L, r1);
        b.entity(human, "UniProt", "PA0001", 1100L, r3);
        b.entity(human, "UniProt", "PA0001", modifications, 1110L, r1, r2);
        EntityNode pa2 = b.entity(human, "UniProt", "PA0002", 1110L, r2);
        b.entity(human, "ENSEMBL", "ENSFIX0001", 1110L, r2);
        b.entity(null, "ChEBI", "900001", 1110L, r1);
        b.alias(pa1, "UniProt", "GENEA");
        b.alias(pa2, "UniProt", "PA0002-OLD");

        EntityNode ma1 = b.entity(mouse, "UniProt", "MA0001", 3100L, m);
        b.orthology(pa1, ma1);

        b.interactor("UniProt", "PX0001", pa1.getIdentifier(), 1110L, r1);
        b.interactor("UniProt", "PX0001", pa2.getIdentifier(), 1110L, r2);

        return b.build(new DatabaseInfo("fixture", 99, 1234567890L));
    }

    /** Writes the fixture to the path given, with the classes on the class path. */
    public static void main(String[] args) {
        if (args.length != 1) throw new IllegalArgumentException("usage: CompatibilityFixture <file>");
        AnalysisDataUtils.kryoSerialisation(build(), args[0]);
    }
}
