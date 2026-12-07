package xai11.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.UUID;

@Entity
@Table(
        name = "connection_rule",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_connection_rule_profiles_signal",
                        columnNames = {"source_profile_id", "target_profile_id", "signal_mode_id"}
                )
        }
)
public class ConnectionRule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "source_profile_id", nullable = false)
    private InterfaceProfile sourceProfile;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "target_profile_id", nullable = false)
    private InterfaceProfile targetProfile;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "signal_mode_id", nullable = false)
    private SignalMode signalMode;

    public UUID getId() {
        return id;
    }

    public InterfaceProfile getSourceProfile() {
        return sourceProfile;
    }

    public void setSourceProfile(InterfaceProfile sourceProfile) {
        this.sourceProfile = sourceProfile;
    }

    public InterfaceProfile getTargetProfile() {
        return targetProfile;
    }

    public void setTargetProfile(InterfaceProfile targetProfile) {
        this.targetProfile = targetProfile;
    }

    public SignalMode getSignalMode() {
        return signalMode;
    }

    public void setSignalMode(SignalMode signalMode) {
        this.signalMode = signalMode;
    }
}
