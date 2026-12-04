-- ============================================================================
-- PKG_HCM_ASSET : Pessimistic Row-Locked Allocation, Returns & Depreciation
-- ============================================================================
CREATE OR REPLACE PACKAGE pkg_hcm_asset AS
    PROCEDURE allocate_asset(
        p_asset_id             IN assets.id%TYPE,
        p_employee_id          IN employees.id%TYPE,
        p_expected_return_date IN DATE,
        p_actor_user_id        IN VARCHAR2,
        p_actor_email          IN VARCHAR2,
        p_notes                IN VARCHAR2
    );

    PROCEDURE return_asset(
        p_asset_id         IN assets.id%TYPE,
        p_return_condition IN assets.asset_condition%TYPE,
        p_actor_email      IN VARCHAR2,
        p_notes            IN VARCHAR2
    );

    FUNCTION calculate_book_value(
        p_purchase_cost     IN NUMBER,
        p_salvage_value     IN NUMBER,
        p_useful_months     IN NUMBER,
        p_elapsed_months    IN NUMBER
    ) RETURN NUMBER;
END pkg_hcm_asset;
/

CREATE OR REPLACE PACKAGE BODY pkg_hcm_asset AS
    PROCEDURE allocate_asset(
        p_asset_id             IN assets.id%TYPE,
        p_employee_id          IN employees.id%TYPE,
        p_expected_return_date IN DATE,
        p_actor_user_id        IN VARCHAR2,
        p_actor_email          IN VARCHAR2,
        p_notes                IN VARCHAR2
    ) IS
        v_asset  assets%ROWTYPE;
        v_status employees.status%TYPE;
    BEGIN
        SAVEPOINT sp_alloc;
        SELECT * INTO v_asset FROM assets WHERE id = p_asset_id FOR UPDATE NOWAIT;

        IF v_asset.status <> 'AVAILABLE' THEN
            RAISE_APPLICATION_ERROR(-20051, 'CONFLICT: Asset ' || v_asset.asset_tag || ' is currently ' || v_asset.status);
        END IF;

        SELECT status INTO v_status FROM employees WHERE id = p_employee_id;
        IF v_status IN ('TERMINATED', 'INACTIVE') THEN
            RAISE_APPLICATION_ERROR(-20052, 'ASSET_RULE: Cannot allocate hardware to terminated/inactive employee.');
        END IF;

        UPDATE assets
           SET status = 'ALLOCATED',
               allocated_employee_id = p_employee_id,
               allocated_date = TRUNC(SYSDATE),
               expected_return_date = p_expected_return_date,
               version = version + 1
         WHERE id = p_asset_id;

        INSERT INTO asset_allocations (
            id, asset_id, employee_id, allocated_by_user_id, allocated_date,
            expected_return_date, status, notes
        ) VALUES (
            LOWER(RAWTOHEX(SYS_GUID())), p_asset_id, p_employee_id, p_actor_user_id,
            TRUNC(SYSDATE), p_expected_return_date, 'ACTIVE', p_notes
        );

        pkg_hcm_audit.record_event('ALLOCATE_ASSET', p_actor_user_id, p_actor_email, 'IT_ADMIN',
            'ASSET', p_asset_id, 'Allocated ' || v_asset.asset_tag || ' to employee ' || p_employee_id,
            NULL, 'AVAILABLE', 'ALLOCATED', p_notes);
    EXCEPTION
        WHEN OTHERS THEN
            ROLLBACK TO sp_alloc;
            RAISE;
    END allocate_asset;

    PROCEDURE return_asset(
        p_asset_id         IN assets.id%TYPE,
        p_return_condition IN assets.asset_condition%TYPE,
        p_actor_email      IN VARCHAR2,
        p_notes            IN VARCHAR2
    ) IS
        v_asset  assets%ROWTYPE;
        v_next   assets.status%TYPE;
    BEGIN
        SAVEPOINT sp_ret;
        SELECT * INTO v_asset FROM assets WHERE id = p_asset_id FOR UPDATE NOWAIT;
        IF v_asset.status <> 'ALLOCATED' THEN
            RAISE_APPLICATION_ERROR(-20053, 'CONFLICT: Asset is not currently allocated.');
        END IF;

        UPDATE asset_allocations
           SET returned_date = TRUNC(SYSDATE),
               return_condition = UPPER(p_return_condition),
               status = 'RETURNED',
               notes = NVL(notes, '') || ' | Return: ' || NVL(p_notes, '')
         WHERE asset_id = p_asset_id AND status = 'ACTIVE';

        v_next := CASE WHEN UPPER(p_return_condition) = 'DAMAGED' THEN 'DAMAGED' ELSE 'AVAILABLE' END;

        UPDATE assets
           SET status = v_next,
               asset_condition = UPPER(p_return_condition),
               allocated_employee_id = NULL,
               allocated_date = NULL,
               expected_return_date = NULL,
               version = version + 1
         WHERE id = p_asset_id;

        pkg_hcm_audit.record_event('RETURN_ASSET', NULL, p_actor_email, 'IT_ADMIN',
            'ASSET', p_asset_id, 'Returned ' || v_asset.asset_tag, NULL, 'ALLOCATED', v_next, p_notes);
    EXCEPTION
        WHEN OTHERS THEN
            ROLLBACK TO sp_ret;
            RAISE;
    END return_asset;

    FUNCTION calculate_book_value(
        p_purchase_cost  IN NUMBER,
        p_salvage_value  IN NUMBER,
        p_useful_months  IN NUMBER,
        p_elapsed_months IN NUMBER
    ) RETURN NUMBER IS
        v_monthly NUMBER(19,2);
        v_accum   NUMBER(19,2);
    BEGIN
        IF NVL(p_useful_months, 0) <= 0 OR NVL(p_purchase_cost, 0) <= 0 THEN
            RETURN 0;
        END IF;
        v_monthly := ROUND((p_purchase_cost - NVL(p_salvage_value, 0)) / p_useful_months, 2);
        v_accum := LEAST(p_purchase_cost - NVL(p_salvage_value, 0), ROUND(v_monthly * GREATEST(p_elapsed_months, 0), 2));
        RETURN GREATEST(NVL(p_salvage_value, 0), ROUND(p_purchase_cost - v_accum, 2));
    END calculate_book_value;
END pkg_hcm_asset;
/
