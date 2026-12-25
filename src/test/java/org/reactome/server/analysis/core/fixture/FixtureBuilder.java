package org.reactome.server.analysis.core.fixture;

import org.reactome.server.analysis.core.model.AnalysisReaction;
import org.reactome.server.analysis.core.model.DataContainer;
import org.reactome.server.analysis.core.model.DatabaseInfo;
import org.reactome.server.analysis.core.model.EntitiesContainer;
import org.reactome.server.analysis.core.model.EntityNode;
import org.reactome.server.analysis.core.model.IdentifiersMap;
import org.reactome.server.analysis.core.model.InteractorNode;
import org.reactome.server.analysis.core.model.Modification;
import org.reactome.server.analysis.core.model.PathwayHierarchy;
import org.reactome.server.analysis.core.model.PathwayNode;
import org.reactome.server.analysis.core.model.SpeciesNode;
import org.reactome.server.analysis.core.model.SpeciesNodeFactory;
import org.reactome.server.analysis.core.model.identifier.InteractorIdentifier;
import org.reactome.server.analysis.core.model.identifier.MainIdentifier;
import org.reactome.server.analysis.core.model.resource.MainResource;
import org.reactome.server.analysis.core.model.resource.Resource;
import org.reactome.server.analysis.core.model.resource.ResourceFactory;
import org.reactome.server.analysis.core.util.MapSet;
import org.reactome.server.graph.domain.model.Pathway;
import org.reactome.server.graph.domain.model.TopLevelPathway;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds a {@link DataContainer} in code, the way {@code Main} builds one from the graph: the hierarchy
 * ({@code HierarchyBuilder}), the entities and their identifiers ({@code EntitiesBuilder}), the interactors
 * ({@code InteractorsBuilder}), then the counters ({@code Main.calculateNumbersInHierarchyNodesForMainResources}
 * and {@code HierarchyBuilder.prepareToSerialise}).
 *
 * <p>Every call is made in a fixed order, so two builds of one fixture are equal, and a fixture whose sets of
 * pathway nodes each hold one node is written to the same bytes every time (see {@link CompatibilityFixture}).
 */
public final class FixtureBuilder {

    private final Map<SpeciesNode, PathwayHierarchy> hierarchies = new HashMap<>();
    private final Map<SpeciesNode, Integer> topLevelOrder = new HashMap<>();
    private final MapSet<Long, PathwayNode> pathwayLocation = new MapSet<>();
    private final EntitiesContainer entitiesContainer = new EntitiesContainer();
    private final IdentifiersMap<EntityNode> entitiesMap = new IdentifiersMap<>();
    private final IdentifiersMap<InteractorNode> interactorsMap = new IdentifiersMap<>();

    public SpeciesNode species(long dbId, String taxId, String name) {
        SpeciesNode species = SpeciesNodeFactory.getSpeciesNode(dbId, taxId, name);
        hierarchies.put(species, new PathwayHierarchy(species));
        topLevelOrder.put(species, 0);
        return species;
    }

    /** A top-level pathway of the species, in the order of the calls, as the graph lists them. */
    public PathwayNode topLevel(SpeciesNode species, String stId, long dbId, String name, boolean llp) {
        TopLevelPathway tlp = new TopLevelPathway();
        describe(tlp, stId, dbId, name);
        int order = topLevelOrder.merge(species, 1, Integer::sum) - 1;
        PathwayNode node = hierarchies.get(species).addTopLevelPathway(tlp, order);
        pathwayLocation.add(dbId, node);
        node.setLowerLevelPathway(llp);
        return node;
    }

    /** A pathway under {@code parent}; calling it again with the same dbId puts the pathway on a second route. */
    public PathwayNode child(PathwayNode parent, String stId, long dbId, String name, boolean llp, int order) {
        Pathway pathway = new Pathway();
        describe(pathway, stId, dbId, name);
        PathwayNode node = parent.addChild(pathway, order);
        pathwayLocation.add(dbId, node);
        node.setLowerLevelPathway(llp);
        return node;
    }

    private static void describe(Pathway pathway, String stId, long dbId, String name) {
        pathway.setStId(stId);
        pathway.setDbId(dbId);
        pathway.setDisplayName(name);
        pathway.setHasDiagram(true);
        pathway.setIsInDisease(false);
    }

    /**
     * An entity of the species ({@code null} for a small molecule) whose main identifier is {@code identifier} in
     * {@code database}, taking part in {@code reactions} of the pathway {@code pathwayDbId}. A second call for the
     * same entity adds another pathway to it, as {@code EntitiesBuilder} does.
     */
    public EntityNode entity(SpeciesNode species, String database, String identifier, long pathwayDbId,
                             AnalysisReaction... reactions) {
        return entity(species, database, identifier, new ArrayList<>(), pathwayDbId, reactions);
    }

    public EntityNode entity(SpeciesNode species, String database, String identifier, List<Modification> modifications,
                             long pathwayDbId, AnalysisReaction... reactions) {
        MainResource resource = (MainResource) ResourceFactory.getResource(database);
        EntityNode node = entitiesContainer.add(new EntityNode(species, resource, identifier, modifications));
        node.addPathwayReactions(pathwayReactions(pathwayDbId, reactions));
        entitiesMap.add(identifier, resource, node);
        return node;
    }

    /** Another name the entity is found by (a secondary identifier, a gene name), under {@code "#" + database}. */
    public void alias(EntityNode node, String database, String alias) {
        entitiesMap.add(alias, ResourceFactory.getResource("#" + database), node);
    }

    /** {@code to} is inferred from {@code from}, recorded as {@code EntitiesBuilder.setOrthologous} records it. */
    public void orthology(EntityNode from, EntityNode to) {
        from.addInferredTo(to);
        to.addInferredFrom(from);
    }

    /** An interactor that interacts with {@code target} in {@code reactions} of the pathway {@code pathwayDbId}. */
    public InteractorNode interactor(String database, String accession, MainIdentifier target, long pathwayDbId,
                                     AnalysisReaction... reactions) {
        Resource resource = ResourceFactory.getResource(database);
        Set<InteractorNode> existing = interactorsMap.get(accession).getElements(resource);
        InteractorNode node;
        if (existing == null || existing.isEmpty()) {
            node = new InteractorNode(accession);
            interactorsMap.add(accession, resource, node);
        } else {
            node = existing.iterator().next();
        }
        node.addInteractsWith(pathwayDbId, target);
        node.addPathwayReactions(pathwayReactions(pathwayDbId, reactions));
        return node;
    }

    public static AnalysisReaction reaction(long dbId, String stId) {
        return new AnalysisReaction(dbId, stId);
    }

    private static MapSet<Long, AnalysisReaction> pathwayReactions(long pathwayDbId, AnalysisReaction... reactions) {
        MapSet<Long, AnalysisReaction> rtn = new MapSet<>();
        rtn.add(pathwayDbId, new HashSet<>(Arrays.asList(reactions)));
        return rtn;
    }

    /** The container as {@code Main} writes it: counters set, cleaned up, orthologies one way only. */
    public DataContainer build(DatabaseInfo databaseInfo) {
        for (EntityNode entity : entitiesContainer.getAllNodes()) {
            MainIdentifier mainIdentifier = entity.getIdentifier();
            if (mainIdentifier == null) continue;
            for (Long pathwayId : entity.getPathwayIds()) {
                Set<PathwayNode> nodes = pathwayLocation.getElements(pathwayId);
                if (nodes == null) continue;
                for (PathwayNode node : nodes) {
                    node.process(mainIdentifier, entity.getReactions(pathwayId));
                }
            }
        }
        for (InteractorNode interactor : interactorsMap.values()) {
            InteractorIdentifier identifier = new InteractorIdentifier(interactor.getAccession());
            MapSet<Long, AnalysisReaction> pathwayReactions = interactor.getPathwayReactions();
            for (Long pathwayId : pathwayReactions.keySet()) {
                for (MainIdentifier target : interactor.getInteractsWith(pathwayId)) {
                    for (PathwayNode node : pathwayLocation.getElements(pathwayId)) {
                        node.processInteractor(identifier, target, pathwayReactions.getElements(pathwayId));
                    }
                }
            }
        }
        for (PathwayHierarchy hierarchy : hierarchies.values()) {
            hierarchy.setCountersAndCleanUp();
        }
        return new DataContainer(databaseInfo, hierarchies, pathwayLocation, entitiesContainer, entitiesMap,
                interactorsMap);
    }
}
