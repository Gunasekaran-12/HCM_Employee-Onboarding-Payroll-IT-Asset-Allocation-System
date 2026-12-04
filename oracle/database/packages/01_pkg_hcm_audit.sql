-- ============================================================================
-- PKG_HCM_AUDIT : Tamper-Evident Audit Logging & Correlation Tracking
-- ============================================================================
CREATE OR REPLACE PACKAGE pkg_hcm_audit AS
    PROCEDURE record_event(
        p_action         IN audit_logs.action%TYPE,
        p_actor_id       IN audit_logs.actor_id%TYPE,
        p_actor_name     IN audit_logs.actor_name%TYPE,
        p_actor_role     IN audit_logs.actor_role%TYPE,
        p_entity_type    IN audit_logs.entity_type%TYPE,
        p_entity_id      IN audit_logs.entity_id%TYPE,
        p_details        IN audit_logs.details%TYPE,
        p_correlation_id IN audit_logs.correlation_id%TYPE DEFAULT NULL,
        p_prev_val       IN audit_logs.previous_value%TYPE DEFAULT NULL,
        p_new_val        IN audit_logs.new_value%TYPE DEFAULT NULL,
        p_reason         IN audit_logs.reason%TYPE DEFAULT NULL,
        p_ip_address     IN audit_logs.ip_address%TYPE DEFAULT NULL
    );

    FUNCTION verify_chain_count RETURN NUMBER;
END pkg_hcm_audit;
/

CREATE OR REPLACE PACKAGE BODY pkg_hcm_audit AS
    PROCEDURE record_event(
        p_action         IN audit_logs.action%TYPE,
        p_actor_id       IN audit_logs.actor_id%TYPE,
        p_actor_name     IN audit_logs.actor_name%TYPE,
        p_actor_role     IN audit_logs.actor_role%TYPE,
        p_entity_type    IN audit_logs.entity_type%TYPE,
        p_entity_id      IN audit_logs.entity_id%TYPE,
        p_details        IN audit_logs.details%TYPE,
        p_correlation_id IN audit_logs.correlation_id%TYPE DEFAULT NULL,
        p_prev_val       IN audit_logs.previous_value%TYPE DEFAULT NULL,
        p_new_val        IN audit_logs.new_value%TYPE DEFAULT NULL,
        p_reason         IN audit_logs.reason%TYPE DEFAULT NULL,
        p_ip_address     IN audit_logs.ip_address%TYPE DEFAULT NULL
    ) IS
        v_id         VARCHAR2(36) := LOWER(RAWTOHEX(SYS_GUID()));
        v_prev_hash  VARCHAR2(64);
        v_payload    VARCHAR2(4000);
        v_checksum   VARCHAR2(64);
    BEGIN
        BEGIN
            SELECT checksum_sha256 INTO v_prev_hash
              FROM (SELECT checksum_sha256 FROM audit_logs ORDER BY created_at DESC)
             WHERE ROWNUM = 1;
        EXCEPTION
            WHEN NO_DATA_FOUND THEN
                v_prev_hash := 'GENESIS';
        END;

        v_payload := NVL(v_prev_hash, 'GENESIS') || '|' || p_action || '|' || p_actor_name || '|' || p_entity_type || '|' || NVL(p_entity_id, '');
        v_checksum := LOWER(RAWTOHEX(DBMS_CRYPTO.HASH(UTL_RAW.CAST_TO_RAW(v_payload), DBMS_CRYPTO.HASH_SH256)));

        INSERT INTO audit_logs (
            id, action, actor_id, actor_name, actor_role, entity_type, entity_id,
            details, ip_address, correlation_id, previous_value, new_value, reason,
            checksum_sha256, prev_checksum_sha256, created_at
        ) VALUES (
            v_id, p_action, p_actor_id, p_actor_name, p_actor_role, p_entity_type, p_entity_id,
            p_details, p_ip_address, p_correlation_id, p_prev_val, p_new_val, p_reason,
            v_checksum, v_prev_hash, CURRENT_TIMESTAMP
        );
    END record_event;

    FUNCTION verify_chain_count RETURN NUMBER IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt FROM audit_logs WHERE checksum_sha256 IS NOT NULL;
        RETURN v_cnt;
    END verify_chain_count;
END pkg_hcm_audit;
/
