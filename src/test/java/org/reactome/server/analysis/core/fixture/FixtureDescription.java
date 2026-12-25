package org.reactome.server.analysis.core.fixture;

import org.reactome.server.analysis.core.model.AnalysisReaction;
import org.reactome.server.analysis.core.model.DataContainer;
import org.reactome.server.analysis.core.model.DatabaseInfo;
import org.reactome.server.analysis.core.model.EntityNode;
import org.reactome.server.analysis.core.model.IdentifiersMap;
import org.reactome.server.analysis.core.model.InteractorNode;
import org.reactome.server.analysis.core.model.Modification;
import org.reactome.server.analysis.core.model.PathwayHierarchy;
import org.reactome.server.analysis.core.model.PathwayNode;
import org.reactome.server.analysis.core.model.PathwayNodeData;
import org.reactome.server.analysis.core.model.SpeciesNode;
import org.reactome.server.analysis.core.model.identifier.MainIdentifier;
import org.reactome.server.analysis.core.model.resource.MainResource;
import org.reactome.server.analysis.core.model.resource.Resource;
import org.reactome.server.analysis.core.util.MapSet;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * A container described as text, through the classes' own getters, in an order that does not depend on how its
 * sets and maps iterate: two containers holding the same data are described alike, whichever order they were built
 * or read in.
 */
public final class FixtureDescription {

    private FixtureDescription() {
    }

    public static String describe(DataContainer container) {
        List<String> lines = new ArrayList<>();
        DatabaseInfo info = container.getDatabaseInfo();
        lines.add("database " + info.getName() + " " + info.getVersion() + " " + info.getChecksum());

        Map<SpeciesNode, PathwayHierarchy> hierarchies = container.getHierarchiesData().getPathwayHierarchies();
        for (SpeciesNode species : sorted(hierarchies.keySet(), s -> String.valueOf(s.getSpeciesID()))) {
            PathwayHierarchy hierarchy = hierarchies.get(species);
            String prefix = "species " + species(species);
            lines.add(prefix + " " + counters(hierarchy.getData()));
            for (PathwayNode root : sorted(hierarchy.getChildren(), PathwayNode::getStId)) {
                pathway(lines, prefix, root);
            }
        }

        MapSet<Long, PathwayNode> locations = container.getHierarchiesData().getPathwayLocation();
        for (Long pathwayId : sorted(locations.keySet(), String::valueOf)) {
            List<String> routes = locations.getElements(pathwayId).stream().map(FixtureDescription::route).sorted()
                    .collect(Collectors.toList());
            lines.add("location " + pathwayId + " " + routes);
        }

        identifiers(lines, "entity", container.getEntitiesMap(), FixtureDescription::entity);
        identifiers(lines, "interactor", container.getInteractorsMap(), FixtureDescription::interactor);
        for (EntityNode node : sorted(container.getEntitiesContainer().getAllNodes(), FixtureDescription::entity)) {
            lines.add("container " + entity(node));
        }
        return String.join("\n", lines) + "\n";
    }

    private static void pathway(List<String> lines, String prefix, PathwayNode node) {
        String path = prefix + " " + route(node);
        lines.add(path + " " + node.getPathwayId() + " '" + node.getName() + "' llp=" + node.isLowerLevelPathway()
                + " diagram=" + node.isHasDiagram() + " disease=" + node.isInDisease() + " order=" + node.getOrder()
                + " type=" + node.getType() + " " + counters(node.getPathwayNodeData()));
        for (PathwayNode child : sorted(node.getChildren(), PathwayNode::getStId)) {
            pathway(lines, prefix, child);
        }
    }

    private static String route(PathwayNode node) {
        return node.getParent() == null ? node.getStId() : route(node.getParent()) + "/" + node.getStId();
    }

    private static String counters(PathwayNodeData data) {
        StringBuilder sb = new StringBuilder();
        sb.append("all[").append(data.getEntitiesCount()).append(' ').append(data.getEntitiesRatio()).append(' ')
                .append(data.getInteractorsCount()).append(' ').append(data.getInteractorsRatio()).append(' ')
                .append(data.getEntitiesAndInteractorsCount()).append(' ')
                .append(data.getReactionsCount()).append(' ').append(data.getReactionsRatio()).append(']');
        sb.append(" importable[").append(data.getEntitiesCount(true)).append(' ').append(data.getEntitiesRatio(true))
                .append(' ').append(data.getInteractorsCount(true)).append(' ').append(data.getInteractorsRatio(true))
                .append(' ').append(data.getEntitiesAndInteractorsCount(true)).append(' ')
                .append(data.getReactionsCount(true)).append(' ').append(data.getReactionsRatio(true)).append(']');
        for (MainResource r : sorted(data.getResources(), Resource::getName)) {
            sb.append(' ').append(r.getName()).append(r.isAuxMainResource() ? "(aux)" : "").append('[')
                    .append(data.getEntitiesCount(r)).append(' ').append(data.getEntitiesRatio(r)).append(' ')
                    .append(data.getInteractorsCount(r)).append(' ').append(data.getInteractorsRatio(r)).append(' ')
                    .append(data.getEntitiesAndInteractorsCount(r)).append(' ')
                    .append(data.getReactionsCount(r)).append(' ').append(data.getReactionsRatio(r)).append(']');
        }
        return sb.toString();
    }

    private static <T> void identifiers(List<String> lines, String kind, IdentifiersMap<T> map,
                                        Function<T, String> describe) {
        for (String key : sorted(map.keySet(), k -> k)) {
            MapSet<Resource, T> byResource = map.get(key);
            for (Resource resource : sorted(byResource.keySet(), Resource::getName)) {
                List<String> nodes = byResource.getElements(resource).stream().map(describe).sorted()
                        .collect(Collectors.toList());
                lines.add(kind + " " + key + " " + resource.getName() + " " + nodes);
            }
        }
    }

    private static String entity(EntityNode node) {
        List<String> modifications = new ArrayList<>();
        for (Modification m : node.getModifications()) {
            modifications.add(m.getCoordinate() + ":" + m.getPsiMod().getIdentifier());
        }
        return identifier(node.getIdentifier()) + " species=" + species(node.getSpecies()) + " mods=" + modifications
                + " reactions=" + reactions(node.getPathwayReactions())
                + " inferredFrom=" + projections(node.getInferredFrom())
                + " inferredTo=" + projections(node.getInferredTo());
    }

    private static String interactor(InteractorNode node) {
        List<String> with = new ArrayList<>();
        for (MainIdentifier target : sorted(node.getInteractsWith(), FixtureDescription::identifier)) {
            with.add(identifier(target));
        }
        return node.getAccession() + " with=" + with + " reactions=" + reactions(node.getPathwayReactions());
    }

    private static String projections(Map<SpeciesNode, EntityNode> map) {
        return map.entrySet().stream().map(e -> species(e.getKey()) + "=" + identifier(e.getValue().getIdentifier()))
                .sorted().collect(Collectors.toList()).toString();
    }

    private static String reactions(MapSet<Long, AnalysisReaction> map) {
        if (map == null) return "none";
        List<String> rtn = new ArrayList<>();
        for (Long pathwayId : sorted(map.keySet(), String::valueOf)) {
            List<String> reactions = map.getElements(pathwayId).stream().map(r -> r.getDbId() + ":" + r.getStId())
                    .sorted().collect(Collectors.toList());
            rtn.add(pathwayId + "=" + reactions);
        }
        return rtn.toString();
    }

    private static String identifier(MainIdentifier identifier) {
        return identifier.getResource().getName() + ":" + identifier.getValue().getId();
    }

    private static String species(SpeciesNode species) {
        return species == null ? "none" : species.getSpeciesID() + "/" + species.getTaxID() + "/" + species.getName();
    }

    private static <T> List<T> sorted(Collection<T> items, Function<T, String> key) {
        List<T> rtn = new ArrayList<>(items);
        rtn.sort(Comparator.comparing(key));
        return rtn;
    }
}
