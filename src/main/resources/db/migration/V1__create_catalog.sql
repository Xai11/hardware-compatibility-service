CREATE TABLE component (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    category VARCHAR(255) NOT NULL,
    cost NUMERIC(12, 2) NOT NULL,
    CONSTRAINT ck_component_cost CHECK (cost >= 0)
);

CREATE TABLE interface_profile (
    id UUID PRIMARY KEY,
    connector VARCHAR(255) NOT NULL,
    standard VARCHAR(255) NOT NULL,
    version VARCHAR(255) NOT NULL
);

CREATE TABLE signal_mode (
    id UUID PRIMARY KEY,
    code VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    CONSTRAINT uk_signal_mode_code UNIQUE (code)
);

CREATE TABLE port (
    id UUID PRIMARY KEY,
    component_id UUID NOT NULL REFERENCES component (id),
    interface_profile_id UUID NOT NULL REFERENCES interface_profile (id),
    label VARCHAR(255) NOT NULL,
    direction VARCHAR(16) NOT NULL,
    CONSTRAINT uk_port_component_label UNIQUE (component_id, label),
    CONSTRAINT ck_port_direction CHECK (direction IN ('IN', 'OUT', 'BIDIRECTIONAL'))
);

CREATE TABLE port_mode (
    id UUID PRIMARY KEY,
    port_id UUID NOT NULL REFERENCES port (id),
    signal_mode_id UUID NOT NULL REFERENCES signal_mode (id),
    CONSTRAINT uk_port_mode_port_signal UNIQUE (port_id, signal_mode_id)
);

CREATE TABLE connection_rule (
    id UUID PRIMARY KEY,
    source_profile_id UUID NOT NULL REFERENCES interface_profile (id),
    target_profile_id UUID NOT NULL REFERENCES interface_profile (id),
    signal_mode_id UUID NOT NULL REFERENCES signal_mode (id),
    CONSTRAINT uk_connection_rule_profiles_signal UNIQUE (source_profile_id, target_profile_id, signal_mode_id)
);

CREATE TABLE internal_transition (
    id UUID PRIMARY KEY,
    input_port_mode_id UUID NOT NULL REFERENCES port_mode (id),
    output_port_mode_id UUID NOT NULL REFERENCES port_mode (id),
    CONSTRAINT uk_internal_transition_input_output UNIQUE (input_port_mode_id, output_port_mode_id)
);

CREATE INDEX ix_internal_transition_output ON internal_transition (output_port_mode_id);

CREATE FUNCTION validate_internal_transition(input_mode UUID, output_mode UUID)
RETURNS VOID
LANGUAGE plpgsql
AS $$
DECLARE
    input_component UUID;
    output_component UUID;
    input_direction VARCHAR(16);
    output_direction VARCHAR(16);
BEGIN
    -- Lock the modes and ports so the validation also covers concurrent edits.
    SELECT p.component_id, p.direction
      INTO input_component, input_direction
      FROM port_mode pm
      JOIN port p ON p.id = pm.port_id
     WHERE pm.id = input_mode
       FOR SHARE OF pm, p;

    SELECT p.component_id, p.direction
      INTO output_component, output_direction
      FROM port_mode pm
      JOIN port p ON p.id = pm.port_id
     WHERE pm.id = output_mode
       FOR SHARE OF pm, p;

    IF input_component <> output_component THEN
        RAISE EXCEPTION 'Internal transition ports must belong to the same component'
            USING ERRCODE = 'check_violation', CONSTRAINT = 'ck_internal_transition_component';
    END IF;

    IF input_direction NOT IN ('IN', 'BIDIRECTIONAL')
        OR output_direction NOT IN ('OUT', 'BIDIRECTIONAL') THEN
        RAISE EXCEPTION 'Internal transition requires an input-capable port and an output-capable port'
            USING ERRCODE = 'check_violation', CONSTRAINT = 'ck_internal_transition_direction';
    END IF;
END;
$$;

CREATE FUNCTION validate_transition_from_row()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    PERFORM validate_internal_transition(NEW.input_port_mode_id, NEW.output_port_mode_id);
    RETURN NULL;
END;
$$;

CREATE FUNCTION revalidate_transitions_from_port_mode()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    PERFORM validate_internal_transition(t.input_port_mode_id, t.output_port_mode_id)
      FROM internal_transition t
     WHERE t.input_port_mode_id = NEW.id OR t.output_port_mode_id = NEW.id;
    RETURN NULL;
END;
$$;

CREATE FUNCTION revalidate_transitions_from_port()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    PERFORM validate_internal_transition(t.input_port_mode_id, t.output_port_mode_id)
      FROM internal_transition t
     WHERE t.input_port_mode_id IN (SELECT id FROM port_mode WHERE port_id = NEW.id)
        OR t.output_port_mode_id IN (SELECT id FROM port_mode WHERE port_id = NEW.id);
    RETURN NULL;
END;
$$;

CREATE TRIGGER check_internal_transition
AFTER INSERT OR UPDATE OF input_port_mode_id, output_port_mode_id ON internal_transition
FOR EACH ROW EXECUTE FUNCTION validate_transition_from_row();

CREATE TRIGGER recheck_internal_transitions_after_port_mode_change
AFTER UPDATE OF port_id ON port_mode
FOR EACH ROW
WHEN (OLD.port_id IS DISTINCT FROM NEW.port_id)
EXECUTE FUNCTION revalidate_transitions_from_port_mode();

CREATE TRIGGER recheck_internal_transitions_after_port_change
AFTER UPDATE OF component_id, direction ON port
FOR EACH ROW
WHEN (OLD.component_id IS DISTINCT FROM NEW.component_id OR OLD.direction IS DISTINCT FROM NEW.direction)
EXECUTE FUNCTION revalidate_transitions_from_port();
