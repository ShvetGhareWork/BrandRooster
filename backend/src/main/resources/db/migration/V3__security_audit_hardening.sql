-- Enforce append-only immutability on change_log audit table
CREATE OR REPLACE FUNCTION prevent_change_log_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'change_log is append-only; % operations are prohibited', TG_OP;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_change_log_immutable ON change_log;
CREATE TRIGGER trg_change_log_immutable
    BEFORE UPDATE OR DELETE ON change_log
    FOR EACH ROW
    EXECUTE FUNCTION prevent_change_log_mutation();
