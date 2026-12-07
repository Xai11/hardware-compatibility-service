package xai11.services;

import static java.util.stream.Collectors.groupingBy;
import static xai11.entities.PortDirection.BIDIRECTIONAL;
import static xai11.entities.PortDirection.IN;
import static xai11.entities.PortDirection.OUT;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import xai11.entities.ConnectionRule;
import xai11.entities.Port;
import xai11.entities.PortMode;

final class ExternalConnections {

    private final Map<ProfilePair, List<ConnectionRule>> rulesByProfiles;

    ExternalConnections(List<ConnectionRule> rules) {
        this.rulesByProfiles = rules.stream().collect(groupingBy(rule ->
                new ProfilePair(rule.getSourceProfile().getId(), rule.getTargetProfile().getId())));
    }

    static boolean canTransmit(Port port) {
        return port.getDirection() == OUT || port.getDirection() == BIDIRECTIONAL;
    }

    static boolean canReceive(Port port) {
        return port.getDirection() == IN || port.getDirection() == BIDIRECTIONAL;
    }

    List<ConnectionRule> between(Port source, Port target) {
        if (!canTransmit(source) || !canReceive(target)) {
            return List.of();
        }
        var profiles = new ProfilePair(source.getInterfaceProfile().getId(), target.getInterfaceProfile().getId());
        return rulesByProfiles.getOrDefault(profiles, List.of());
    }

    Optional<ConnectionRule> forPortModes(PortMode source, PortMode target) {
        UUID mode = source.getSignalMode().getId();
        if (!mode.equals(target.getSignalMode().getId())) {
            return Optional.empty();
        }
        return between(source.getPort(), target.getPort()).stream()
                .filter(rule -> mode.equals(rule.getSignalMode().getId()))
                .findFirst();
    }

    private record ProfilePair(UUID source, UUID target) {
    }
}
