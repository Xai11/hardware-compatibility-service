package xai11.services;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;
import static xai11.dto.ChainSearchResponse.Status.FOUND;
import static xai11.dto.ChainSearchResponse.Status.NO_ROUTE;
import static xai11.dto.ChainSearchResponse.Status.OVER_BUDGET;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import xai11.dto.ChainSearchResponse;
import xai11.dto.ChainSearchResponse.ComponentStep;
import xai11.dto.ChainSearchResponse.Connection;
import xai11.dto.ChainSearchResponse.Endpoint;
import xai11.dto.ChainSearchResponse.Route;
import xai11.dto.ChainSearchResponse.Transition;
import xai11.entities.Component;
import xai11.entities.InternalTransition;
import xai11.entities.PortMode;
import xai11.exceptions.CatalogRecordNotFoundException;
import xai11.repositories.ComponentRepository;
import xai11.repositories.ConnectionRuleRepository;
import xai11.repositories.InternalTransitionRepository;
import xai11.repositories.PortModeRepository;
import xai11.repositories.SignalModeRepository;

@Service
public class ChainSearchService {

    private static final Comparator<Connection> CONNECTION_ORDER =
            Comparator.comparing((Connection connection) -> connection.source().portId().toString())
                    .thenComparing(connection -> connection.target().portId().toString())
                    .thenComparing(connection -> connection.source().signalModeId().toString());

    private static final Comparator<Route> ROUTE_ORDER = Comparator.comparing(Route::totalCost)
            .thenComparingInt(route -> route.transitions().size())
            .thenComparing(Route::connections, ChainSearchService::compareConnections);

    private final ComponentRepository components;
    private final PortModeRepository portModes;
    private final ConnectionRuleRepository connectionRules;
    private final InternalTransitionRepository internalTransitions;
    private final SignalModeRepository signalModes;

    public ChainSearchService(
            ComponentRepository components, PortModeRepository portModes, ConnectionRuleRepository connectionRules,
            InternalTransitionRepository internalTransitions, SignalModeRepository signalModes
    ) {
        this.components = components;
        this.portModes = portModes;
        this.connectionRules = connectionRules;
        this.internalTransitions = internalTransitions;
        this.signalModes = signalModes;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public ChainSearchResponse search(
            UUID sourceId, UUID targetId, UUID targetModeId, BigDecimal budget, int maxIntermediateComponents, int limit
    ) {
        Component source = requireComponent(sourceId);
        requireComponent(targetId);
        if (targetModeId != null && !signalModes.existsById(targetModeId)) {
            throw new CatalogRecordNotFoundException("Режим сигнала", targetModeId);
        }

        List<PortMode> modes = portModes.findAllForChainSearch();
        var graph = new Graph(modes, new ExternalConnections(connectionRules.findAll()), internalTransitions.findAll());
        var search = new Search(graph, targetId, targetModeId, budget, maxIntermediateComponents, limit, source);
        for (PortMode mode : modes) {
            if (sourceId.equals(mode.getPort().getComponent().getId()) && ExternalConnections.canTransmit(mode.getPort())) {
                search.walk(mode, BigDecimal.ZERO);
            }
        }
        return search.result();
    }

    private Component requireComponent(UUID id) {
        return components.findById(id).orElseThrow(() -> new CatalogRecordNotFoundException("Компонент", id));
    }

    private static ComponentStep componentStep(Component component) {
        return new ComponentStep(component.getId(), component.getName());
    }

    private static Endpoint endpoint(PortMode mode) {
        return new Endpoint(mode.getPort().getId(), mode.getPort().getLabel(),
                mode.getSignalMode().getId(), mode.getSignalMode().getCode());
    }

    private static int compareConnections(List<Connection> first, List<Connection> second) {
        for (int i = 0; i < Math.min(first.size(), second.size()); i++) {
            int order = CONNECTION_ORDER.compare(first.get(i), second.get(i));
            if (order != 0) {
                return order;
            }
        }
        return Integer.compare(first.size(), second.size());
    }

    private record ExternalEdge(PortMode target, Connection connection) {
    }

    private static final class Graph {

        private final ExternalConnections rules;
        private final Map<UUID, PortMode> modesById;
        private final Map<UUID, List<PortMode>> inputsBySignalMode;
        private final Map<UUID, List<InternalTransition>> transitionsByInput;
        private final Map<UUID, List<ExternalEdge>> edgesByOutput = new HashMap<>();

        Graph(List<PortMode> modes, ExternalConnections rules, List<InternalTransition> transitions) {
            this.rules = rules;
            modesById = modes.stream().collect(toMap(PortMode::getId, Function.identity()));
            inputsBySignalMode = modes.stream().filter(mode -> ExternalConnections.canReceive(mode.getPort()))
                    .collect(groupingBy(mode -> mode.getSignalMode().getId()));
            transitionsByInput = transitions.stream().collect(groupingBy(item -> item.getInputPortMode().getId()));
        }

        List<ExternalEdge> connectionsFrom(PortMode output) {
            return edgesByOutput.computeIfAbsent(output.getId(), id -> {
                List<ExternalEdge> edges = new ArrayList<>();
                Endpoint source = endpoint(output);
                for (PortMode input : inputsBySignalMode.getOrDefault(source.signalModeId(), List.of())) {
                    rules.forPortModes(output, input).ifPresent(rule ->
                            edges.add(new ExternalEdge(input, new Connection(source, endpoint(input), rule.getId()))));
                }
                return edges;
            });
        }
    }

    private static final class Search {

        private final Graph graph;
        private final UUID targetId;
        private final UUID targetModeId;
        private final BigDecimal budget;
        private final int maxIntermediateComponents;
        private final int limit;
        private final PriorityQueue<Route> best = new PriorityQueue<>(ROUTE_ORDER.reversed());
        private final Set<UUID> visited = new HashSet<>();
        private final List<ComponentStep> components = new ArrayList<>();
        private final List<Connection> connections = new ArrayList<>();
        private final List<Transition> transitions = new ArrayList<>();
        private BigDecimal minOverBudgetCost;
        private boolean hasMore;

        Search(Graph graph, UUID targetId, UUID targetModeId, BigDecimal budget, int maxIntermediateComponents,
               int limit, Component source) {
            this.graph = graph;
            this.targetId = targetId;
            this.targetModeId = targetModeId;
            this.budget = budget;
            this.maxIntermediateComponents = maxIntermediateComponents;
            this.limit = limit;
            visited.add(source.getId());
            components.add(componentStep(source));
        }

        void walk(PortMode output, BigDecimal cost) {
            for (ExternalEdge edge : graph.connectionsFrom(output)) {
                PortMode input = edge.target();
                Component destination = input.getPort().getComponent();
                UUID destinationId = destination.getId();
                if (visited.contains(destinationId)) {
                    continue;
                }

                connections.add(edge.connection());
                components.add(componentStep(destination));
                if (targetId.equals(destinationId)) {
                    if (targetModeId == null || targetModeId.equals(input.getSignalMode().getId())) {
                        accept(cost);
                    }
                } else if (transitions.size() < maxIntermediateComponents) {
                    through(destination, input, cost);
                }
                connections.removeLast();
                components.removeLast();
            }
        }

        private void through(Component component, PortMode input, BigDecimal cost) {
            visited.add(component.getId());
            BigDecimal nextCost = cost.add(component.getCost());
            for (InternalTransition transition : graph.transitionsByInput.getOrDefault(input.getId(), List.of())) {
                PortMode output = graph.modesById.get(transition.getOutputPortMode().getId());
                transitions.add(new Transition(component.getId(), endpoint(input), endpoint(output), transition.getId()));
                walk(output, nextCost);
                transitions.removeLast();
            }
            visited.remove(component.getId());
        }

        private void accept(BigDecimal cost) {
            if (cost.compareTo(budget) > 0) {
                if (minOverBudgetCost == null || cost.compareTo(minOverBudgetCost) < 0) {
                    minOverBudgetCost = cost;
                }
                return;
            }

            var route = new Route(List.copyOf(components), List.copyOf(connections), List.copyOf(transitions), cost);
            if (best.size() < limit) {
                best.add(route);
                return;
            }
            hasMore = true;
            if (ROUTE_ORDER.compare(route, best.element()) < 0) {
                best.remove();
                best.add(route);
            }
        }

        ChainSearchResponse result() {
            if (!best.isEmpty()) {
                return new ChainSearchResponse(FOUND, best.stream().sorted(ROUTE_ORDER).toList(),
                        minOverBudgetCost, hasMore);
            }
            if (minOverBudgetCost != null) {
                return new ChainSearchResponse(OVER_BUDGET, List.of(), minOverBudgetCost, false);
            }
            return new ChainSearchResponse(NO_ROUTE, List.of(), null, false);
        }
    }
}
