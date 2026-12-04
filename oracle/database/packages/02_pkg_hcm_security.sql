-- ============================================================================
-- PKG_HCM_SECURITY : RBAC Authorization & Session Validation for Forms/DB
-- ============================================================================
CREATE OR REPLACE PACKAGE pkg_hcm_security AS
    FUNCTION has_role(
        p_email     IN users.email%TYPE,
        p_role_name IN roles.name%TYPE
    ) RETURN NUMBER;

    FUNCTION has_permission(
        p_email           IN users.email%TYPE,
        p_permission_code IN permissions.code%TYPE
    ) RETURN NUMBER;

    PROCEDURE validate_user_active(
        p_email IN users.email%TYPE
    );
END pkg_hcm_security;
/

CREATE OR REPLACE PACKAGE BODY pkg_hcm_security AS
    FUNCTION has_role(
        p_email     IN users.email%TYPE,
        p_role_name IN roles.name%TYPE
    ) RETURN NUMBER IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt
          FROM users u
          JOIN user_roles ur ON ur.user_id = u.id
          JOIN roles r ON r.id = ur.role_id
         WHERE UPPER(u.email) = UPPER(p_email)
           AND u.active = 1
           AND UPPER(r.name) = UPPER(p_role_name);
        RETURN CASE WHEN v_cnt > 0 THEN 1 ELSE 0 END;
    END has_role;

    FUNCTION has_permission(
        p_email           IN users.email%TYPE,
        p_permission_code IN permissions.code%TYPE
    ) RETURN NUMBER IS
        v_cnt NUMBER;
    BEGIN
        SELECT COUNT(*) INTO v_cnt
          FROM users u
          JOIN user_roles ur ON ur.user_id = u.id
          JOIN role_permissions rp ON rp.role_id = ur.role_id
          JOIN permissions p ON p.id = rp.permission_id
         WHERE UPPER(u.email) = UPPER(p_email)
           AND u.active = 1
           AND UPPER(p.code) = UPPER(p_permission_code);
        RETURN CASE WHEN v_cnt > 0 THEN 1 ELSE 0 END;
    END has_permission;

    PROCEDURE validate_user_active(
        p_email IN users.email%TYPE
    ) IS
        v_active users.active%TYPE;
        v_locked users.account_locked%TYPE;
    BEGIN
        SELECT active, account_locked INTO v_active, v_locked
          FROM users
         WHERE UPPER(email) = UPPER(p_email);

        IF v_active = 0 THEN
            RAISE_APPLICATION_ERROR(-20010, 'SECURITY_ERROR: User account is deactivated.');
        END IF;
        IF v_locked = 1 THEN
            RAISE_APPLICATION_ERROR(-20011, 'SECURITY_ERROR: User account is temporarily locked.');
        END IF;
    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            RAISE_APPLICATION_ERROR(-20012, 'SECURITY_ERROR: User account not found.');
    END validate_user_active;
END pkg_hcm_security;
/
