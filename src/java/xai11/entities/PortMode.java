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
        name = "port_mode",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_port_mode_port_signal",
                        columnNames = {"port_id", "signal_mode_id"}
                )
        }
)
public class PortMode {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "port_id", nullable = false)
    private Port port;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "signal_mode_id", nullable = false)
    private SignalMode signalMode;

    public UUID getId() {
        return id;
    }

    public Port getPort() {
        return port;
    }

    public void setPort(Port port) {
        this.port = port;
    }

    public SignalMode getSignalMode() {
        return signalMode;
    }

    public void setSignalMode(SignalMode signalMode) {
        this.signalMode = signalMode;
    }
}
