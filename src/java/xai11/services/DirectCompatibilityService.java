package xai11.services;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.mapping;
import static java.util.stream.Collectors.toSet;
import static xai11.dto.DirectCompatibilityResponse.ReasonCode.MISSING_PORT_MODES;
import static xai11.dto.DirectCompatibilityResponse.ReasonCode.NO_COMPATIBLE_DIRECTIONS;
import static xai11.dto.DirectCompatibilityResponse.ReasonCode.NO_CONNECTION_RULE;
import static xai11.dto.DirectCompatibilityResponse.ReasonCode.NO_PORTS;
import static xai11.dto.DirectCompatibilityResponse.ReasonCode.NO_SHARED_MODE;
import static xai11.dto.DirectCompatibilityResponse.Status.COMPATIBLE;
import static xai11.dto.DirectCompatibilityResponse.Status.INCOMPATIBLE;
import static xai11.dto.DirectCompatibilityResponse.Status.INSUFFICIENT_DATA;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import xai11.dto.DirectCompatibilityResponse;
import xai11.dto.DirectCompatibilityResponse.Match;
import xai11.dto.DirectCompatibilityResponse.Reason;
import xai11.dto.DirectCompatibilityResponse.ReasonCode;
import xai11.entities.ConnectionRule;
import xai11.entities.Port;
import xai11.exceptions.CatalogRecordNotFoundException;
import xai11.repositories.ComponentRepository;
import xai11.repositories.ConnectionRuleRepository;
import xai11.repositories.PortModeRepository;
import xai11.repositories.PortRepository;
import xai11.repositories.SignalModeRepository;

@Service
public class DirectCompatibilityService {

    private static final Comparator<Match> MATCH_ORDER =
            Comparator.comparing((Match match) -> match.sourcePortId().toString())
                    .thenComparing(match -> match.targetPortId().toString())
                    .thenComparing(match -> match.signalModeId().toString());

    private final ComponentRepository components;
    private final PortRepository ports;
    private final PortModeRepository portModes;
    private final ConnectionRuleRepository connectionRules;
    private final SignalModeRepository signalModes;

    public DirectCompatibilityService(
            ComponentRepository components, PortRepository ports, PortModeRepository portModes,
            ConnectionRuleRepository connectionRules, SignalModeRepository signalModes
    ) {
        this.components = components;
        this.ports = ports;
        this.portModes = portModes;
        this.connectionRules = connectionRules;
        this.signalModes = signalModes;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public DirectCompatibilityResponse check(UUID sourceId, UUID targetId, UUID signalModeId) {
        requireComponent(sourceId);
        requireComponent(targetId);
        if (signalModeId != null && !signalModes.existsById(signalModeId)) {
            throw new CatalogRecordNotFoundException("Режим сигнала", signalModeId);
        }

        Map<UUID, List<Port>> portsByComponent = ports.findAllByComponent_IdIn(List.of(sourceId, targetId))
                .stream().collect(groupingBy(port -> port.getComponent().getId()));
        List<Port> sourcePorts = portsByComponent.getOrDefault(sourceId, List.of());
        List<Port> targetPorts = portsByComponent.getOrDefault(targetId, List.of());
        if (sourcePorts.isEmpty() || targetPorts.isEmpty()) {
            return rejected(NO_PORTS, "У одного или обоих компонентов нет портов.");
        }

        List<Port> outputs = sourcePorts.stream()
                .filter(ExternalConnections::canTransmit)
                .toList();
        List<Port> inputs = targetPorts.stream()
                .filter(ExternalConnections::canReceive)
                .toList();
        if (outputs.isEmpty() || inputs.isEmpty()) {
            return rejected(NO_COMPATIBLE_DIRECTIONS,
                    "У источника нет выходного порта или у получателя нет входного порта.");
        }

        Set<UUID> outputProfiles = profileIds(outputs);
        Set<UUID> inputProfiles = profileIds(inputs);
        List<ConnectionRule> rules = connectionRules
                .findAllBySourceProfile_IdInAndTargetProfile_IdIn(outputProfiles, inputProfiles).stream()
                .filter(rule -> signalModeId == null || signalModeId.equals(rule.getSignalMode().getId()))
                .toList();
        if (rules.isEmpty()) {
            return rejected(NO_CONNECTION_RULE, "Для направленной пары профилей в проверяемых режимах нет правила.");
        }

        List<UUID> portIds = new ArrayList<>();
        outputs.forEach(port -> portIds.add(port.getId()));
        inputs.forEach(port -> portIds.add(port.getId()));
        Map<UUID, Set<UUID>> modesByPort = portModes.findAllByPort_IdIn(portIds).stream()
                .collect(groupingBy(mode -> mode.getPort().getId(),
                        mapping(mode -> mode.getSignalMode().getId(), toSet())));

        return evaluateExternalConnections(outputs, inputs, new ExternalConnections(rules), modesByPort);
    }

    private DirectCompatibilityResponse evaluateExternalConnections(
            List<Port> outputs, List<Port> inputs, ExternalConnections rules,
            Map<UUID, Set<UUID>> modesByPort
    ) {
        List<Match> matches = new ArrayList<>();
        boolean missingModes = false;
        for (Port output : outputs) {
            Set<UUID> outputModes = modesByPort.getOrDefault(output.getId(), Set.of());
            for (Port input : inputs) {
                Set<UUID> inputModes = modesByPort.getOrDefault(input.getId(), Set.of());
                for (ConnectionRule rule : rules.between(output, input)) {
                    UUID mode = rule.getSignalMode().getId();
                    if (outputModes.contains(mode) && inputModes.contains(mode)) {
                        matches.add(new Match(output.getId(), output.getLabel(), input.getId(), input.getLabel(),
                                mode, rule.getSignalMode().getCode(), rule.getId()));
                    } else if (couldMatchWithMoreData(outputModes, inputModes, mode)) {
                        missingModes = true;
                    }
                }
            }
        }

        if (!matches.isEmpty()) {
            matches.sort(MATCH_ORDER);
            return new DirectCompatibilityResponse(COMPATIBLE, List.copyOf(matches), null);
        }
        if (missingModes) {
            return new DirectCompatibilityResponse(INSUFFICIENT_DATA, List.of(),
                    new Reason(MISSING_PORT_MODES, "У портов с применимым правилом не заполнены сведения о режимах."));
        }
        return rejected(NO_SHARED_MODE, "Порты не поддерживают общий режим, разрешённый правилом.");
    }

    private static boolean couldMatchWithMoreData(Set<UUID> outputModes, Set<UUID> inputModes, UUID mode) {
        return (outputModes.isEmpty() && (inputModes.isEmpty() || inputModes.contains(mode)))
                || (inputModes.isEmpty() && outputModes.contains(mode));
    }

    private static Set<UUID> profileIds(List<Port> ports) {
        return ports.stream().map(port -> port.getInterfaceProfile().getId()).collect(toSet());
    }

    private static DirectCompatibilityResponse rejected(ReasonCode code, String message) {
        return new DirectCompatibilityResponse(INCOMPATIBLE, List.of(), new Reason(code, message));
    }

    private void requireComponent(UUID id) {
        if (!components.existsById(id)) {
            throw new CatalogRecordNotFoundException("Компонент", id);
        }
    }
}
