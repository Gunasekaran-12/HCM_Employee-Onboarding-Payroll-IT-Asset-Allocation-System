-- ============================================================================
-- HCM_COMMON.pll : Shared Oracle Forms PL/SQL Program Unit Library
-- Attach to all 12 HCM_*.fmb Forms modules.
-- ============================================================================
PACKAGE hcm_ui_lib IS
    PROCEDURE show_error_alert(p_message IN VARCHAR2);
    FUNCTION confirm_action(p_title IN VARCHAR2, p_message IN VARCHAR2) RETURN BOOLEAN;
    PROCEDURE enforce_role_access(p_email IN VARCHAR2, p_required_role IN VARCHAR2);
    PROCEDURE set_correlation_context(p_corr_id IN VARCHAR2);
END hcm_ui_lib;
/

PACKAGE BODY hcm_ui_lib IS
    PROCEDURE show_error_alert(p_message IN VARCHAR2) IS
        v_id      ALERT;
        v_btn     NUMBER;
    BEGIN
        v_id := FIND_ALERT('ALT_ERROR');
        IF NOT ID_NULL(v_id) THEN
            SET_ALERT_PROPERTY(v_id, ALERT_MESSAGE_TEXT, SUBSTR(p_message, 1, 200));
            v_btn := SHOW_ALERT(v_id);
        ELSE
            MESSAGE(p_message);
            MESSAGE(' ');
        END IF;
    END show_error_alert;

    FUNCTION confirm_action(p_title IN VARCHAR2, p_message IN VARCHAR2) RETURN BOOLEAN IS
        v_id  ALERT;
        v_btn NUMBER;
    BEGIN
        v_id := FIND_ALERT('ALT_CONFIRM');
        IF ID_NULL(v_id) THEN
            RETURN TRUE;
        END IF;
        SET_ALERT_PROPERTY(v_id, TITLE, p_title);
        SET_ALERT_PROPERTY(v_id, ALERT_MESSAGE_TEXT, SUBSTR(p_message, 1, 200));
        v_btn := SHOW_ALERT(v_id);
        RETURN v_btn = ALERT_BUTTON1;
    END confirm_action;

    PROCEDURE enforce_role_access(p_email IN VARCHAR2, p_required_role IN VARCHAR2) IS
    BEGIN
        IF pkg_hcm_security.has_role(p_email, 'SUPER_ADMIN') = 1 THEN
            RETURN;
        END IF;
        IF pkg_hcm_security.has_role(p_email, p_required_role) = 0 THEN
            show_error_alert('ACCESS DENIED: Role ' || p_required_role || ' is required for this module.');
            RAISE FORM_TRIGGER_FAILURE;
        END IF;
    END enforce_role_access;

    PROCEDURE set_correlation_context(p_corr_id IN VARCHAR2) IS
    BEGIN
        COPY(p_corr_id, 'GLOBAL.CORRELATION_ID');
    END set_correlation_context;
END hcm_ui_lib;
/
