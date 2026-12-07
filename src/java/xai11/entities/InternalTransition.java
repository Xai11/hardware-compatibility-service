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
        name = "internal_transition",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_internal_transition_input_output",
                        columnNames = {"input_port_mode_id", "output_port_mode_id"}
                )
        }
)
public class InternalTransition {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "input_port_mode_id", nullable = false)
    private PortMode inputPortMode;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "output_port_mode_id", nullable = false)
    private PortMode outputPortMode;

    public UUID getId() {
        return id;
    }

    public PortMode getInputPortMode() {
        return inputPortMode;
    }

    public void setInputPortMode(PortMode inputPortMode) {
        this.inputPortMode = inputPortMode;
    }

    public PortMode getOutputPortMode() {
        return outputPortMode;
    }

    public void setOutputPortMode(PortMode outputPortMode) {
        this.outputPortMode = outputPortMode;
    }
}
