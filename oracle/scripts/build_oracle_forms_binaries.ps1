$ErrorActionPreference = "Stop"

$oracleHome = "C:\Oracle\Middleware\Oracle_Home"
$env:ORACLE_HOME = $oracleHome
$xml2f = Join-Path $oracleHome "forms\templates\scripts\frmxml2f.bat"
$xmlv  = Join-Path $oracleHome "forms\templates\scripts\frmxmlv.bat"
$root  = "d:\WEB PROJECTS\HCM\oracle"

# Ensure subdirectories exist
$dirs = @(
    "$root\libraries", "$root\menus",
    "$root\forms\login", "$root\forms\employee", "$root\forms\onboarding",
    "$root\forms\payroll", "$root\forms\assets", "$root\forms\approvals",
    "$root\forms\audit", "$root\forms\lifecycle", "$root\forms\xml"
)
foreach ($d in $dirs) { New-Item -ItemType Directory -Force -Path $d | Out-Null }

function Escape-XmlAttr([string]$s) {
    if ($null -eq $s) { return "" }
    return $s.Replace("&","&amp;").Replace("<","&lt;").Replace(">","&gt;").Replace('"',"&quot;").Replace("`r`n","&#10;").Replace("`n","&#10;")
}

# 1. Object Library: HCM_STANDARDS.olb
$olbXml = @'
<?xml version="1.0" encoding="UTF-8"?>
<Module version="141020000" xmlns="http://xmlns.oracle.com/Forms">
  <ObjectLibrary Name="HCM_STANDARDS" ObjectCount="4">
    <ObjectLibraryTab Name="HCM_UI_STANDARDS" Label="Enterprise HCM Standards" ObjectCount="4">
      <ObjectGroup Name="GRP_HCM_STANDARD_ALERTS" ObjectGroupType="22">
        <ObjectGroupChild Name="ALT_ERROR" Type="Alert"/>
        <ObjectGroupChild Name="ALT_CONFIRM" Type="Alert"/>
        <ObjectGroupChild Name="VA_HEADER" Type="VisualAttribute"/>
        <ObjectGroupChild Name="VA_REQUIRED" Type="VisualAttribute"/>
      </ObjectGroup>
    </ObjectLibraryTab>
    <Alert Name="ALT_ERROR" AlertStyle="Stop" Title="Enterprise HCM Error" AlertMessage="Operation could not be completed." Button1Label="OK"/>
    <Alert Name="ALT_CONFIRM" AlertStyle="Caution" Title="Confirm Governance Action" AlertMessage="Proceed with transaction?" Button1Label="Confirm" Button2Label="Cancel"/>
    <VisualAttribute Name="VA_HEADER" FontName="Segoe UI" FontSize="1100" FontWeight="Bold" ForegroundColor="white" BackColor="r15g23b42"/>
    <VisualAttribute Name="VA_REQUIRED" FontName="Segoe UI" FontSize="900" BackColor="r254g249b195" ForegroundColor="black"/>
  </ObjectLibrary>
</Module>
'@
$olbXmlPath = "$root\forms\xml\HCM_STANDARDS_olb.xml"
[System.IO.File]::WriteAllText($olbXmlPath, $olbXml, [System.Text.UTF8Encoding]::new($false))

# 2. Main Menu Module: HCM_MAIN_MENU.mmb
$mmbXml = @'
<?xml version="1.0" encoding="UTF-8"?>
<Module version="141020000" xmlns="http://xmlns.oracle.com/Forms">
  <MenuModule Name="HCM_MAIN_MENU" MainMenu="MNU_MAIN" ShareLibrary="true">
    <Menu Name="MNU_MAIN" Title="Enterprise HCM">
      <MenuItem Name="MI_CORE" Label="Core HCM" CommandType="Menu" SubMenuName="MNU_CORE"/>
      <MenuItem Name="MI_PAY_AST" Label="Payroll &amp; Assets" CommandType="Menu" SubMenuName="MNU_PAY_AST"/>
      <MenuItem Name="MI_INTEL" Label="Intelligence Engines" CommandType="Menu" SubMenuName="MNU_INTEL"/>
      <MenuItem Name="MI_EXIT" Label="Sign Out" CommandType="PL/SQL" MenuItemCode="EXIT_FORM(NO_VALIDATE);"/>
    </Menu>
    <Menu Name="MNU_CORE" Title="Workforce &amp; Onboarding">
      <MenuItem Name="MI_EMP" Label="Employee Master" CommandType="PL/SQL" MenuItemCode="CALL_FORM('EMPLOYEE_MASTER');"/>
      <MenuItem Name="MI_ONB" Label="Employee Onboarding" CommandType="PL/SQL" MenuItemCode="CALL_FORM('EMPLOYEE_ONBOARDING');"/>
      <MenuItem Name="MI_APP" Label="Approval Center" CommandType="PL/SQL" MenuItemCode="CALL_FORM('APPROVAL_CENTER');"/>
    </Menu>
    <Menu Name="MNU_PAY_AST" Title="Payroll &amp; Assets">
      <MenuItem Name="MI_PAY_M" Label="Payroll Master &amp; Structures" CommandType="PL/SQL" MenuItemCode="CALL_FORM('PAYROLL_MASTER');"/>
      <MenuItem Name="MI_PAY_P" Label="Payroll Processing" CommandType="PL/SQL" MenuItemCode="CALL_FORM('PAYROLL_PROCESSING');"/>
      <MenuItem Name="MI_AST_M" Label="IT Asset Master" CommandType="PL/SQL" MenuItemCode="CALL_FORM('ASSET_MASTER');"/>
      <MenuItem Name="MI_AST_A" Label="IT Asset Allocation" CommandType="PL/SQL" MenuItemCode="CALL_FORM('ASSET_ALLOCATION');"/>
    </Menu>
    <Menu Name="MNU_INTEL" Title="Control Tower &amp; Compliance">
      <MenuItem Name="MI_TOWER" Label="Lifecycle Control Tower" CommandType="PL/SQL" MenuItemCode="CALL_FORM('LIFECYCLE_CONTROL_TOWER');"/>
      <MenuItem Name="MI_SKILLS" Label="Workforce Skills Intelligence" CommandType="PL/SQL" MenuItemCode="CALL_FORM('WORKFORCE_SKILLS');"/>
      <MenuItem Name="MI_AUDIT" Label="Compliance Evidence Viewer" CommandType="PL/SQL" MenuItemCode="CALL_FORM('HCM_AUDIT_VIEWER');"/>
    </Menu>
  </MenuModule>
</Module>
'@
$mmbXmlPath = "$root\forms\xml\HCM_MAIN_MENU_mmb.xml"
[System.IO.File]::WriteAllText($mmbXmlPath, $mmbXml, [System.Text.UTF8Encoding]::new($false))

function Build-FormXml {
    param(
        [string]$ModuleName,
        [string]$WindowTitle,
        [string]$PrimaryBlock,
        [string]$PrimaryTable,
        [string]$PrimaryOrderBy,
        [array]$PrimaryItems,
        [string]$DetailBlock = "",
        [string]$DetailTable = "",
        [string]$DetailJoin = "",
        [array]$DetailItems = @(),
        [string]$LovName = "",
        [string]$LovRgName = "",
        [string]$LovQuery = "",
        [string]$LovCol = "",
        [string]$LovReturnItem = "",
        [string]$ProgramUnitName = "PU_EXEC_ACTION",
        [string]$ProgramUnitCode = "",
        [string]$PrimaryLockMode = "Automatic",
        [bool]$ReadOnlyForm = $false,
        [bool]$UseTabCanvas = $false,
        [string]$ButtonLabel = "Save &amp; Validate",
        [string]$ButtonTrigger = "COMMIT_FORM;"
    )

    $ro = if ($ReadOnlyForm) { 'InsertAllowed="false" UpdateAllowed="false" DeleteAllowed="false"' } else { 'InsertAllowed="true" UpdateAllowed="true" DeleteAllowed="false"' }
    $sb = New-Object System.Text.StringBuilder
    [void]$sb.AppendLine('<?xml version="1.0" encoding="UTF-8"?>')
    [void]$sb.AppendLine('<Module version="141020000" xmlns="http://xmlns.oracle.com/Forms">')
    [void]$sb.AppendLine("  <FormModule Name=`"$ModuleName`" MenuModule=`"HCM_MAIN_MENU`" ConsoleWindow=`"WIN_MAIN`">")
    [void]$sb.AppendLine('    <Coordinate CharacterCellWidth="7" CharacterCellHeight="14" CoordinateSystem="Real" RealUnit="Pixel"/>')
    [void]$sb.AppendLine('    <Alert Name="ALT_ERROR" AlertStyle="Stop" Title="Enterprise HCM Error" AlertMessage="Validation error encountered." Button1Label="OK"/>')
    [void]$sb.AppendLine('    <Alert Name="ALT_CONFIRM" AlertStyle="Caution" Title="Confirm Governance Action" AlertMessage="Confirm submitting changes?" Button1Label="Approve" Button2Label="Cancel"/>')
    [void]$sb.AppendLine("    <Window Name=`"WIN_MAIN`" Title=`"$(Escape-XmlAttr $WindowTitle)`" Width=`"960`" Height=`"620`" PrimaryCanvas=`"CNV_MAIN`"/>")

    if ($UseTabCanvas) {
        [void]$sb.AppendLine('    <Canvas Name="CNV_MAIN" CanvasType="Tab" WindowName="WIN_MAIN" Width="960" Height="620" ViewportWidth="960" ViewportHeight="620">')
        [void]$sb.AppendLine('      <TabPage Name="TP_CORE" Label="Core Record"/>')
        [void]$sb.AppendLine('      <TabPage Name="TP_DETAIL" Label="Related &amp; Audit Details"/>')
        [void]$sb.AppendLine('    </Canvas>')
    } else {
        [void]$sb.AppendLine('    <Canvas Name="CNV_MAIN" CanvasType="Content" WindowName="WIN_MAIN" Width="960" Height="620" ViewportWidth="960" ViewportHeight="620"/>')
    }

    if ($LovName) {
        $q = Escape-XmlAttr $LovQuery
        [void]$sb.AppendLine("    <RecordGroup Name=`"$LovRgName`" RecordGroupType=`"Query`" RecordGroupQuery=`"$q`">")
        [void]$sb.AppendLine("      <RecordGroupColumn Name=`"$LovCol`" DataType=`"Character`" MaximumLength=`"120`"/>")
        [void]$sb.AppendLine('    </RecordGroup>')
        [void]$sb.AppendLine("    <LOV Name=`"$LovName`" RecordGroupName=`"$LovRgName`" Title=`"Select Valid Value`" Width=`"400`" Height=`"300`">")
        [void]$sb.AppendLine("      <LOVColumnMapping Name=`"$LovCol`" Title=`"$LovCol`" DisplayWidth=`"200`" ReturnItem=`"$PrimaryBlock.$LovReturnItem`"/>")
        [void]$sb.AppendLine('    </LOV>')
    }

    # Primary Block
    [void]$sb.AppendLine("    <Block Name=`"$PrimaryBlock`" DatabaseBlock=`"true`" QueryDataSourceName=`"$PrimaryTable`" DMLDataTargetName=`"$PrimaryTable`" OrderByClause=`"$PrimaryOrderBy`" LockMode=`"$PrimaryLockMode`" $ro>")
    $y = 30
    foreach ($it in $PrimaryItems) {
        $iName = $it.Name
        $iType = if ($it.Type) { $it.Type } else { "Text Item" }
        $iLen  = if ($it.MaxLen) { $it.MaxLen } else { 100 }
        $dt    = if ($it.DataType) { $it.DataType } else { "Char" }
        $tab   = if ($UseTabCanvas) { 'TabPageName="TP_CORE"' } else { '' }
        $lovAttr = if ($LovName -and $it.Name -eq $LovReturnItem) { "LovName=`"$LovName`"" } else { "" }
        $roItem  = if ($ReadOnlyForm) { 'InsertAllowed="false" UpdateAllowed="false"' } else { '' }
        [void]$sb.AppendLine("      <Item Name=`"$iName`" ItemType=`"$iType`" ColumnName=`"$iName`" DataType=`"$dt`" MaximumLength=`"$iLen`" Prompt=`"$(Escape-XmlAttr $it.Label)`" CanvasName=`"CNV_MAIN`" $tab XPosition=`"160`" YPosition=`"$y`" Width=`"260`" Height=`"24`" $lovAttr $roItem/>")
        $y += 34
    }
    $btnTab = if ($UseTabCanvas) { 'TabPageName="TP_CORE"' } else { '' }
    $btCode = Escape-XmlAttr $ButtonTrigger
    [void]$sb.AppendLine("      <Item Name=`"BTN_ACTION`" ItemType=`"Push Button`" DatabaseItem=`"false`" Label=`"$ButtonLabel`" CanvasName=`"CNV_MAIN`" $btnTab XPosition=`"160`" YPosition=`"$y`" Width=`"180`" Height=`"28`">")
    [void]$sb.AppendLine("        <Trigger Name=`"WHEN-BUTTON-PRESSED`" TriggerText=`"$btCode`"/>")
    [void]$sb.AppendLine('      </Item>')
    if ($DetailBlock) {
        [void]$sb.AppendLine("      <Relation Name=`"REL_${PrimaryBlock}_${DetailBlock}`" DetailBlock=`"$DetailBlock`" JoinCondition=`"$(Escape-XmlAttr $DetailJoin)`" PreventMasterlessOperations=`"true`" DeleteRecord=`"Isolated`"/>")
    }
    [void]$sb.AppendLine('    </Block>')

    if ($DetailBlock) {
        $dRo = if ($ReadOnlyForm) { 'InsertAllowed="false" UpdateAllowed="false" DeleteAllowed="false"' } else { 'InsertAllowed="true" UpdateAllowed="true" DeleteAllowed="false"' }
        [void]$sb.AppendLine("    <Block Name=`"$DetailBlock`" DatabaseBlock=`"true`" QueryDataSourceName=`"$DetailTable`" DMLDataTargetName=`"$DetailTable`" RecordsDisplayCount=`"6`" $dRo>")
        $x = 40
        foreach ($dit in $DetailItems) {
            $dTab = if ($UseTabCanvas) { 'TabPageName="TP_DETAIL"' } else { '' }
            $dDt  = if ($dit.DataType) { $dit.DataType } else { "Char" }
            $dLen = if ($dit.MaxLen) { $dit.MaxLen } else { 100 }
            [void]$sb.AppendLine("      <Item Name=`"$($dit.Name)`" ItemType=`"Text Item`" ColumnName=`"$($dit.Name)`" DataType=`"$dDt`" MaximumLength=`"$dLen`" Prompt=`"$(Escape-XmlAttr $dit.Label)`" CanvasName=`"CNV_MAIN`" $dTab XPosition=`"$x`" YPosition=`"320`" Width=`"160`" Height=`"24`"/>")
            $x += 170
        }
        [void]$sb.AppendLine('    </Block>')
    }

    if ($ProgramUnitCode) {
        [void]$sb.AppendLine("    <ProgramUnit Name=`"$ProgramUnitName`" ProgramUnitType=`"Procedure`" ProgramUnitText=`"$(Escape-XmlAttr $ProgramUnitCode)`"/>")
    }
    [void]$sb.AppendLine("    <Trigger Name=`"WHEN-NEW-FORM-INSTANCE`" TriggerText=`"$(Escape-XmlAttr "SET_WINDOW_PROPERTY(FORMS_MDI_WINDOW, WINDOW_STATE, MAXIMIZE); EXECUTE_QUERY;")`"/>")
    [void]$sb.AppendLine("    <Trigger Name=`"ON-ERROR`" TriggerText=`"$(Escape-XmlAttr "DECLARE v_err VARCHAR2(200) := ERROR_TYPE || '-' || TO_CHAR(ERROR_CODE) || ': ' || ERROR_TEXT; BEGIN SET_ALERT_PROPERTY('ALT_ERROR', ALERT_MESSAGE_TEXT, v_err); IF SHOW_ALERT('ALT_ERROR') = ALERT_BUTTON1 THEN NULL; END IF; RAISE FORM_TRIGGER_FAILURE; END;")`"/>")
    [void]$sb.AppendLine('  </FormModule>')
    [void]$sb.AppendLine('</Module>')
    return $sb.ToString()
}

$forms = @(
    @{
        Name="HCM_LOGIN"; SubDir="login"; Title="Enterprise HCM - Secure Forms Sign In";
        Block="USERS"; Table="USERS"; Order="EMAIL";
        Items=@(@{Name="EMAIL";Label="Corporate Email";MaxLen=150},@{Name="FIRST_NAME";Label="First Name";MaxLen=80},@{Name="LAST_NAME";Label="Last Name";MaxLen=80});
        BtnLabel="Verify Active Account"; BtnTrig="pkg_hcm_security.validate_user_active(:USERS.EMAIL); CALL_FORM('HCM_MAIN_MENU');";
        PU="PROCEDURE pu_verify_login IS BEGIN pkg_hcm_security.validate_user_active(:USERS.EMAIL); END;"
    },
    @{
        Name="HCM_MAIN_MENU"; SubDir="login"; Title="Oracle Enterprise HCM - Executive Command Portal";
        Block="DEPARTMENTS"; Table="DEPARTMENTS"; Order="NAME";
        Items=@(@{Name="CODE";Label="Dept Code";MaxLen=30},@{Name="NAME";Label="Department Name";MaxLen=100},@{Name="HEAD_NAME";Label="Department Head";MaxLen=120});
        BtnLabel="Open Lifecycle Tower"; BtnTrig="CALL_FORM('LIFECYCLE_CONTROL_TOWER');";
        PU="PROCEDURE pu_exec_action IS BEGIN GO_BLOCK('DEPARTMENTS'); EXECUTE_QUERY; END;"
    },
    @{
        Name="EMPLOYEE_MASTER"; SubDir="employee"; Title="Employee Master &amp; Lifecycle Registry";
        Block="EMPLOYEES"; Table="EMPLOYEES"; Order="EMPLOYEE_CODE"; UseTab=$true;
        Items=@(@{Name="ID";Label="Employee ID";MaxLen=36},@{Name="EMPLOYEE_CODE";Label="Employee Code";MaxLen=30},@{Name="FIRST_NAME";Label="First Name";MaxLen=80},@{Name="LAST_NAME";Label="Last Name";MaxLen=80},@{Name="EMAIL";Label="Email";MaxLen=150},@{Name="DEPARTMENT_ID";Label="Department ID";MaxLen=36},@{Name="STATUS";Label="Status";MaxLen=30});
        DetailBlock="EMPLOYEE_DOCUMENTS"; DetailTable="EMPLOYEE_DOCUMENTS"; DetailJoin="EMPLOYEE_DOCUMENTS.EMPLOYEE_ID = EMPLOYEES.ID";
        DetailItems=@(@{Name="DOCUMENT_TYPE";Label="Document Type";MaxLen=60},@{Name="FILE_NAME";Label="File Name";MaxLen=255},@{Name="VERIFICATION_STATUS";Label="Status";MaxLen=30});
        LovName="LOV_DEPARTMENTS"; LovRg="RG_DEPARTMENTS"; LovQuery="SELECT id, name FROM departments WHERE active = 1 ORDER BY name"; LovCol="ID"; LovRet="DEPARTMENT_ID";
        BtnLabel="Commit &amp; Audit Employee"; BtnTrig="COMMIT_FORM;";
        PU="PROCEDURE pu_exec_action IS BEGIN IF :EMPLOYEES.ID IS NOT NULL THEN COMMIT_FORM; END IF; END;"
    },
    @{
        Name="EMPLOYEE_ONBOARDING"; SubDir="onboarding"; Title="Candidate Onboarding &amp; Departmental Checklists";
        Block="ONBOARDING_RECORDS"; Table="ONBOARDING_RECORDS"; Order="CREATED_AT DESC"; UseTab=$true;
        Items=@(@{Name="ID";Label="Onboarding ID";MaxLen=36},@{Name="CANDIDATE_NAME";Label="Candidate Name";MaxLen=160},@{Name="EMAIL";Label="Email";MaxLen=150},@{Name="STATUS";Label="Status";MaxLen=30},@{Name="PROGRESS_PERCENT";Label="Readiness %";MaxLen=5;DataType="Integer"});
        DetailBlock="ONBOARDING_TASKS"; DetailTable="ONBOARDING_TASKS"; DetailJoin="ONBOARDING_TASKS.ONBOARDING_ID = ONBOARDING_RECORDS.ID";
        DetailItems=@(@{Name="TITLE";Label="Task Title";MaxLen=200},@{Name="ASSIGNED_DEPARTMENT";Label="Dept";MaxLen=80},@{Name="STATUS";Label="Status";MaxLen=30});
        BtnLabel="Refresh Readiness Score"; BtnTrig=":ONBOARDING_RECORDS.PROGRESS_PERCENT := pkg_hcm_onboarding.calculate_progress_pct(:ONBOARDING_RECORDS.ID); COMMIT_FORM;";
        PU="PROCEDURE pu_exec_action IS BEGIN :ONBOARDING_RECORDS.PROGRESS_PERCENT := pkg_hcm_onboarding.calculate_progress_pct(:ONBOARDING_RECORDS.ID); END;"
    },
    @{
        Name="PAYROLL_MASTER"; SubDir="payroll"; Title="Salary Structures &amp; Compensation History";
        Block="EMPLOYEES"; Table="EMPLOYEES"; Order="EMPLOYEE_CODE"; UseTab=$true;
        Items=@(@{Name="ID";Label="Employee ID";MaxLen=36},@{Name="EMPLOYEE_CODE";Label="Code";MaxLen=30},@{Name="FIRST_NAME";Label="First Name";MaxLen=80},@{Name="EMAIL";Label="Email";MaxLen=150});
        DetailBlock="EMPLOYEE_SALARY_HISTORY"; DetailTable="EMPLOYEE_SALARY_HISTORY"; DetailJoin="EMPLOYEE_SALARY_HISTORY.EMPLOYEE_ID = EMPLOYEES.ID";
        DetailItems=@(@{Name="BASIC_SALARY";Label="Basic";MaxLen=20;DataType="Number"},@{Name="GROSS_SALARY";Label="Gross";MaxLen=20;DataType="Number"},@{Name="PF_DEDUCTION";Label="PF";MaxLen=20;DataType="Number"},@{Name="EFFECTIVE_FROM";Label="Effective";MaxLen=15;DataType="Date"});
        BtnLabel="Detect Variance &amp; Save"; BtnTrig="pkg_hcm_payroll.detect_salary_variance(:EMPLOYEES.ID, :EMPLOYEE_SALARY_HISTORY.GROSS_SALARY, TO_CHAR(SYSDATE,'YYYY-MM'), USER); COMMIT_FORM;";
        PU="PROCEDURE pu_exec_action IS BEGIN COMMIT_FORM; END;"
    },
    @{
        Name="PAYROLL_PROCESSING"; SubDir="payroll"; Title="Monthly Payroll Cycle Processing &amp; Payslips";
        Block="PAYROLL_RUNS"; Table="PAYROLL_RUNS"; Order="PERIOD DESC"; UseTab=$true;
        Items=@(@{Name="ID";Label="Run ID";MaxLen=36},@{Name="PERIOD";Label="Period (YYYY-MM)";MaxLen=7},@{Name="STATUS";Label="Status";MaxLen=30},@{Name="TOTAL_GROSS_PAY";Label="Gross Total";MaxLen=22;DataType="Number"},@{Name="TOTAL_NET_PAY";Label="Net Pay";MaxLen=22;DataType="Number"});
        DetailBlock="PAYSLIPS"; DetailTable="PAYSLIPS"; DetailJoin="PAYSLIPS.PAYROLL_RUN_ID = PAYROLL_RUNS.ID";
        DetailItems=@(@{Name="EMPLOYEE_CODE";Label="Code";MaxLen=30},@{Name="EMPLOYEE_NAME";Label="Name";MaxLen=160},@{Name="NET_SALARY";Label="Net Pay";MaxLen=22;DataType="Number"},@{Name="PAYMENT_STATUS";Label="Status";MaxLen=30});
        BtnLabel="Verify Financials"; BtnTrig="COMMIT_FORM;";
        PU="PROCEDURE pu_exec_action IS BEGIN EXECUTE_QUERY; END;"
    },
    @{
        Name="ASSET_MASTER"; SubDir="assets"; Title="IT Asset Inventory, Warranty &amp; Maintenance";
        Block="ASSETS"; Table="ASSETS"; Order="ASSET_TAG"; UseTab=$true;
        Items=@(@{Name="ID";Label="Asset ID";MaxLen=36},@{Name="ASSET_TAG";Label="Asset Tag";MaxLen=50},@{Name="SERIAL_NUMBER";Label="Serial Number";MaxLen=100},@{Name="NAME";Label="Asset Name";MaxLen=150},@{Name="CATEGORY_ID";Label="Category";MaxLen=36},@{Name="STATUS";Label="Status";MaxLen=30},@{Name="PURCHASE_COST";Label="Cost";MaxLen=20;DataType="Number"});
        DetailBlock="ASSET_MAINTENANCE"; DetailTable="ASSET_MAINTENANCE"; DetailJoin="ASSET_MAINTENANCE.ASSET_ID = ASSETS.ID";
        DetailItems=@(@{Name="ISSUE_DESCRIPTION";Label="Issue";MaxLen=200},@{Name="MAINTENANCE_COST";Label="Repair Cost";MaxLen=20;DataType="Number"},@{Name="STATUS";Label="Ticket Status";MaxLen=30});
        LovName="LOV_ASSET_CATS"; LovRg="RG_ASSET_CATS"; LovQuery="SELECT id, name FROM asset_categories ORDER BY name"; LovCol="ID"; LovRet="CATEGORY_ID";
        BtnLabel="Save Asset Record"; BtnTrig="COMMIT_FORM;";
        PU="PROCEDURE pu_exec_action IS BEGIN COMMIT_FORM; END;"
    },
    @{
        Name="ASSET_ALLOCATION"; SubDir="assets"; Title="IT Hardware Custody Allocation (Lock Protected)";
        Block="ASSETS"; Table="ASSETS"; Order="ASSET_TAG"; LockMode="Immediate"; UseTab=$true;
        Items=@(@{Name="ID";Label="Asset ID";MaxLen=36},@{Name="ASSET_TAG";Label="Asset Tag";MaxLen=50},@{Name="STATUS";Label="Status";MaxLen=30},@{Name="ALLOCATED_EMPLOYEE_ID";Label="Custodian Emp ID";MaxLen=36});
        DetailBlock="ASSET_ALLOCATIONS"; DetailTable="ASSET_ALLOCATIONS"; DetailJoin="ASSET_ALLOCATIONS.ASSET_ID = ASSETS.ID";
        DetailItems=@(@{Name="EMPLOYEE_ID";Label="Employee ID";MaxLen=36},@{Name="ALLOCATED_DATE";Label="Allocated";MaxLen=15;DataType="Date"},@{Name="STATUS";Label="Custody Status";MaxLen=30});
        LovName="LOV_ACTIVE_EMPLOYEES"; LovRg="RG_ACTIVE_EMP"; LovQuery="SELECT id, employee_code FROM employees WHERE status IN ('ACTIVE','PROBATION') ORDER BY employee_code"; LovCol="ID"; LovRet="ALLOCATED_EMPLOYEE_ID";
        BtnLabel="Lock &amp; Allocate Asset"; BtnTrig="LOCK_RECORD; pkg_hcm_asset.allocate_asset(:ASSETS.ID, :ASSETS.ALLOCATED_EMPLOYEE_ID, SYSDATE + 365, NULL, USER, 'Allocated via Forms'); COMMIT_FORM;";
        PU="PROCEDURE pu_exec_action IS BEGIN LOCK_RECORD; COMMIT_FORM; END;"
    },
    @{
        Name="APPROVAL_CENTER"; SubDir="approvals"; Title="Governance Approvals &amp; Decision Audit";
        Block="APPROVAL_REQUESTS"; Table="APPROVAL_REQUESTS"; Order="CREATED_AT DESC"; UseTab=$true;
        Items=@(@{Name="ID";Label="Request ID";MaxLen=36},@{Name="REQUEST_TYPE";Label="Category";MaxLen=50},@{Name="TITLE";Label="Title";MaxLen=200},@{Name="STATUS";Label="Status";MaxLen=30},@{Name="REMARKS";Label="Decision Remarks";MaxLen=500});
        DetailBlock="APPROVAL_HISTORY"; DetailTable="APPROVAL_HISTORY"; DetailJoin="APPROVAL_HISTORY.APPROVAL_REQUEST_ID = APPROVAL_REQUESTS.ID";
        DetailItems=@(@{Name="ACTION";Label="Action";MaxLen=30},@{Name="ACTOR_NAME";Label="Actor";MaxLen=160},@{Name="ACTOR_ROLE";Label="Role";MaxLen=50});
        BtnLabel="Authorize &amp; Record"; BtnTrig="pkg_hcm_approval.decide_request(:APPROVAL_REQUESTS.ID, 'APPROVE', :APPROVAL_REQUESTS.REMARKS, NULL, USER, 'SUPER_ADMIN'); COMMIT_FORM;";
        PU="PROCEDURE pu_exec_action IS BEGIN COMMIT_FORM; END;"
    },
    @{
        Name="HCM_AUDIT_VIEWER"; SubDir="audit"; Title="Compliance Evidence Center (Immutable Audit Log)";
        Block="AUDIT_LOGS"; Table="AUDIT_LOGS"; Order="CREATED_AT DESC"; ReadOnly=$true;
        Items=@(@{Name="ID";Label="Audit ID";MaxLen=36},@{Name="ACTION";Label="Action";MaxLen=80},@{Name="ACTOR_NAME";Label="Actor";MaxLen=150},@{Name="ENTITY_TYPE";Label="Entity Type";MaxLen=60},@{Name="CORRELATION_ID";Label="Correlation ID";MaxLen=64},@{Name="CHECKSUM_SHA256";Label="SHA-256 Chain";MaxLen=64});
        BtnLabel="Refresh Evidence"; BtnTrig="EXECUTE_QUERY;";
        PU="PROCEDURE pu_exec_action IS BEGIN EXECUTE_QUERY; END;"
    },
    @{
        Name="WORKFORCE_SKILLS"; SubDir="employee"; Title="Workforce Skills &amp; Internal Mobility Catalog";
        Block="EMPLOYEES"; Table="EMPLOYEES"; Order="EMPLOYEE_CODE"; UseTab=$true;
        Items=@(@{Name="ID";Label="Employee ID";MaxLen=36},@{Name="EMPLOYEE_CODE";Label="Code";MaxLen=30},@{Name="FIRST_NAME";Label="First Name";MaxLen=80},@{Name="EMAIL";Label="Email";MaxLen=150});
        DetailBlock="EMPLOYEE_SKILLS"; DetailTable="EMPLOYEE_SKILLS"; DetailJoin="EMPLOYEE_SKILLS.EMPLOYEE_ID = EMPLOYEES.ID";
        DetailItems=@(@{Name="SKILL_ID";Label="Skill ID";MaxLen=36},@{Name="PROFICIENCY_LEVEL";Label="Level";MaxLen=20},@{Name="YEARS_EXPERIENCE";Label="Years";MaxLen=6;DataType="Number"});
        BtnLabel="Save Skills Profile"; BtnTrig="COMMIT_FORM;";
        PU="PROCEDURE pu_exec_action IS BEGIN COMMIT_FORM; END;"
    },
    @{
        Name="LIFECYCLE_CONTROL_TOWER"; SubDir="lifecycle"; Title="Employee Lifecycle Control Tower &amp; Exit Gate";
        Block="LIFECYCLE_STAGES"; Table="LIFECYCLE_STAGES"; Order="UPDATED_AT DESC"; UseTab=$true;
        Items=@(@{Name="ID";Label="Stage ID";MaxLen=36},@{Name="EMPLOYEE_ID";Label="Employee ID";MaxLen=36},@{Name="STAGE_CODE";Label="Stage";MaxLen=40},@{Name="STAGE_STATUS";Label="Status";MaxLen=30},@{Name="READINESS_SCORE";Label="Readiness %";MaxLen=5;DataType="Integer"},@{Name="BLOCKING_DEPARTMENT";Label="Blocking Dept";MaxLen=80});
        DetailBlock="EMPLOYEE_EXITS"; DetailTable="EMPLOYEE_EXITS"; DetailJoin="EMPLOYEE_EXITS.EMPLOYEE_ID = LIFECYCLE_STAGES.EMPLOYEE_ID";
        DetailItems=@(@{Name="EXIT_TYPE";Label="Exit Type";MaxLen=40},@{Name="STATUS";Label="Exit Status";MaxLen=30},@{Name="ASSET_CLEARANCE_STATUS";Label="Asset Clearance";MaxLen=30});
        BtnLabel="Recalculate Readiness"; BtnTrig="pkg_hcm_lifecycle.refresh_stage_snapshot(:LIFECYCLE_STAGES.ONBOARDING_ID, :LIFECYCLE_STAGES.EMPLOYEE_ID); COMMIT_FORM;";
        PU="PROCEDURE pu_exec_action IS BEGIN EXECUTE_QUERY; END;"
    }
)

# Convert ObjectLibrary & MenuModule
Write-Host "Converting ObjectLibrary HCM_STANDARDS.olb..."
& $xmlv $olbXmlPath
if ($LASTEXITCODE -ne 0) { throw "XML validation failed for HCM_STANDARDS_olb.xml" }
& $xml2f OVERWRITE=YES $olbXmlPath
if ($LASTEXITCODE -ne 0) { throw "XML2Forms failed for HCM_STANDARDS_olb.xml" }
Move-Item -Force "$root\forms\xml\HCM_STANDARDS.olb" "$root\libraries\HCM_STANDARDS.olb"

Write-Host "Converting MenuModule HCM_MAIN_MENU.mmb..."
& $xmlv $mmbXmlPath
if ($LASTEXITCODE -ne 0) { throw "XML validation failed for HCM_MAIN_MENU_mmb.xml" }
& $xml2f OVERWRITE=YES $mmbXmlPath
if ($LASTEXITCODE -ne 0) { throw "XML2Forms failed for HCM_MAIN_MENU_mmb.xml" }
Move-Item -Force "$root\forms\xml\HCM_MAIN_MENU.mmb" "$root\menus\HCM_MAIN_MENU.mmb"

# Generate, XSD-validate, and convert all 12 Forms .fmb modules
foreach ($f in $forms) {
    $xmlStr = Build-FormXml `
        -ModuleName $f.Name `
        -WindowTitle $f.Title `
        -PrimaryBlock $f.Block `
        -PrimaryTable $f.Table `
        -PrimaryOrderBy $f.Order `
        -PrimaryItems $f.Items `
        -DetailBlock $(if ($f.DetailBlock) { $f.DetailBlock } else { "" }) `
        -DetailTable $(if ($f.DetailTable) { $f.DetailTable } else { "" }) `
        -DetailJoin $(if ($f.DetailJoin) { $f.DetailJoin } else { "" }) `
        -DetailItems $(if ($f.DetailItems) { $f.DetailItems } else { @() }) `
        -LovName $(if ($f.LovName) { $f.LovName } else { "" }) `
        -LovRgName $(if ($f.LovRg) { $f.LovRg } else { "" }) `
        -LovQuery $(if ($f.LovQuery) { $f.LovQuery } else { "" }) `
        -LovCol $(if ($f.LovCol) { $f.LovCol } else { "" }) `
        -LovReturnItem $(if ($f.LovRet) { $f.LovRet } else { "" }) `
        -ProgramUnitCode $f.PU `
        -PrimaryLockMode $(if ($f.LockMode) { $f.LockMode } else { "Automatic" }) `
        -ReadOnlyForm $([bool]$f.ReadOnly) `
        -UseTabCanvas $([bool]$f.UseTab) `
        -ButtonLabel $f.BtnLabel `
        -ButtonTrigger $f.BtnTrig

    $xmlPath = "$root\forms\xml\$($f.Name)_fmb.xml"
    [System.IO.File]::WriteAllText($xmlPath, $xmlStr, [System.Text.UTF8Encoding]::new($false))
    & $xmlv $xmlPath
    if ($LASTEXITCODE -ne 0) { throw "XML validation failed for $($f.Name)" }
    & $xml2f OVERWRITE=YES $xmlPath
    if ($LASTEXITCODE -ne 0) { throw "XML2Forms failed for $($f.Name)" }
    $generatedFmb = "$root\forms\xml\$($f.Name).fmb"
    Move-Item -Force $generatedFmb "$root\forms\$($f.SubDir)\$($f.Name).fmb"
    Write-Host "Built genuine Oracle Form: oracle/forms/$($f.SubDir)/$($f.Name).fmb" -ForegroundColor Green
}

