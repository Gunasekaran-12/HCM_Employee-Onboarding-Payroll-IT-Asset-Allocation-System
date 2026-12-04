import os
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN, MSO_ANCHOR
from pptx.enum.shapes import MSO_SHAPE
from pptx.enum.chart import XL_CHART_TYPE, XL_LEGEND_POSITION, XL_LABEL_POSITION
from pptx.chart.data import CategoryChartData
from pptx.oxml import parse_xml
from pptx.oxml.ns import nsdecls

BASE_DIR = Path(r"d:\WEB PROJECTS\HCM\presentation")
PHOTO_DIR = BASE_DIR / "assets" / "photos"
SCREEN_DIR = BASE_DIR / "assets" / "screenshots"
LOGO_DIR = BASE_DIR / "assets" / "logos"
FRAMED_DIR = BASE_DIR / "assets" / "framed"
OUT_PPTX = BASE_DIR / "HCM_Project_Presentation.pptx"

FRAMED_DIR.mkdir(parents=True, exist_ok=True)

# Enterprise Palette
C_MIDNIGHT = RGBColor(0x07, 0x14, 0x26)   # #071426
C_DEEP_BLUE = RGBColor(0x10, 0x2B, 0x50)  # #102B50
C_ELECTRIC = RGBColor(0x28, 0x7B, 0xFF)   # #287BFF
C_CYAN = RGBColor(0x36, 0xD5, 0xF2)       # #36D5F2
C_WHITE = RGBColor(0xFF, 0xFF, 0xFF)      # #FFFFFF
C_LIGHT = RGBColor(0xE9, 0xEE, 0xF5)      # #E9EEF5
C_SLATE_SOFT = RGBColor(0xB8, 0xC7, 0xDB)
C_TEXT_DARK = RGBColor(0x0F, 0x1E, 0x36)
C_TEXT_MUTED = RGBColor(0x47, 0x55, 0x69)
C_VIOLET = RGBColor(0x8B, 0x5C, 0xF6)
C_EMERALD = RGBColor(0x10, 0xB9, 0x81)
C_AMBER = RGBColor(0xF5, 0x9E, 0x0B)
C_ROSE = RGBColor(0xF4, 0x3F, 0x5E)

FONT_HEAD = "Segoe UI"
FONT_BODY = "Segoe UI"


def frame_screenshot(src_name: str, crop_box=None, border_color=(54, 213, 242, 160), radius=24) -> str:
    """Wraps a real UI screenshot in a sleek dark-glass bezel with subtle rounded corners and soft shadow."""
    out_path = FRAMED_DIR / f"framed_{src_name}"
    img = Image.open(SCREEN_DIR / src_name).convert("RGBA")
    if crop_box:
        w, h = img.size
        img = img.crop((int(w * crop_box[0]), int(h * crop_box[1]), int(w * crop_box[2]), int(h * crop_box[3])))

    pad = 18
    bezel = Image.new("RGBA", (img.width + pad * 2, img.height + pad * 2), (0, 0, 0, 0))
    shadow = Image.new("RGBA", bezel.size, (0, 0, 0, 0))
    sdraw = ImageDraw.Draw(shadow)
    sdraw.rounded_rectangle((6, 10, bezel.width - 6, bezel.height - 2), radius=radius + 6, fill=(4, 10, 22, 175))
    shadow = shadow.filter(ImageFilter.GaussianBlur(10))
    bezel = Image.alpha_composite(bezel, shadow)

    # Rounded mask for screenshot
    mask = Image.new("L", img.size, 0)
    mdraw = ImageDraw.Draw(mask)
    mdraw.rounded_rectangle((0, 0, img.width, img.height), radius=radius, fill=255)
    img.putalpha(mask)

    bezel.paste(img, (pad, pad), img)
    bdraw = ImageDraw.Draw(bezel)
    bdraw.rounded_rectangle(
        (pad - 2, pad - 2, pad + img.width + 2, pad + img.height + 2),
        radius=radius + 2,
        outline=border_color,
        width=3,
    )
    bezel.save(out_path, "PNG")
    return str(out_path)


def prepare_photo(src_name: str, darken_alpha=0, tint=(7, 20, 38), target_ratio=(16, 9)) -> str:
    """Optionally prepares darkened/cropped photo variant for crisp slide contrast."""
    out_path = FRAMED_DIR / f"bg_{darken_alpha}_{src_name}.jpg"
    img = Image.open(PHOTO_DIR / src_name).convert("RGBA")
    w, h = img.size
    tr = target_ratio[0] / target_ratio[1]
    cr = w / h
    if abs(cr - tr) > 0.02:
        if cr > tr:
            nw = int(h * tr)
            left = (w - nw) // 2
            img = img.crop((left, 0, left + nw, h))
        else:
            nh = int(w / tr)
            top = (h - nh) // 2
            img = img.crop((0, top, w, top + nh))
    if darken_alpha > 0:
        overlay = Image.new("RGBA", img.size, (tint[0], tint[1], tint[2], darken_alpha))
        img = Image.alpha_composite(img, overlay)
    img.convert("RGB").save(out_path, "JPEG", quality=93)
    return str(out_path)


def set_shape_alpha_fill(shape, rgb: RGBColor, alpha_pct: int):
    """Sets solid fill with OOXML transparency (0-100 opaque %)."""
    shape.fill.solid()
    shape.fill.fore_color.rgb = rgb
    spPr = shape._element.spPr
    solidFill = spPr.find(f"{{{spPr.nsmap['a']}}}solidFill")
    if solidFill is not None:
        srgb = solidFill[0]
        for child in list(srgb):
            if child.tag.endswith("alpha"):
                srgb.remove(child)
        alpha_val = int(alpha_pct * 1000)
        srgb.append(parse_xml(f'<a:alpha {nsdecls("a")} val="{alpha_val}"/>'))


def set_gradient_bg(slide, c1: RGBColor, c2: RGBColor, angle=270):
    bg = slide.background
    fill = bg.fill
    fill.gradient()
    fill.gradient_angle = angle
    fill.gradient_stops[0].color.rgb = c1
    fill.gradient_stops[1].color.rgb = c2


def add_shadow(shape, blur_pt=10, dist_pt=4, alpha_pct=45):
    spPr = shape._element.spPr
    existing = spPr.find(f"{{{spPr.nsmap['a']}}}effectLst")
    if existing is not None:
        spPr.remove(existing)
    blur = int(blur_pt * 12700)
    dist = int(dist_pt * 12700)
    alpha = int(alpha_pct * 1000)
    xml = (
        f'<a:effectLst {nsdecls("a")}>'
        f'<a:outerShdw blurRad="{blur}" dist="{dist}" dir="5400000" algn="ctr" rotWithShape="0">'
        f'<a:srgbClr val="030A14"><a:alpha val="{alpha}"/></a:srgbClr>'
        f'</a:outerShdw>'
        f'</a:effectLst>'
    )
    spPr.append(parse_xml(xml))


def add_card(
    slide,
    left,
    top,
    width,
    height,
    fill_rgb=C_DEEP_BLUE,
    alpha_pct=88,
    border_rgb=C_CYAN,
    border_width=1.0,
    rounded=True,
    shadow=True,
    name=None,
):
    shape_type = MSO_SHAPE.ROUNDED_RECTANGLE if rounded else MSO_SHAPE.RECTANGLE
    sh = slide.shapes.add_shape(shape_type, Inches(left), Inches(top), Inches(width), Inches(height))
    if rounded:
        sh.adjustments[0] = 0.06
    set_shape_alpha_fill(sh, fill_rgb, alpha_pct)
    if border_rgb is not None:
        sh.line.color.rgb = border_rgb
        sh.line.width = Pt(border_width)
    else:
        sh.line.fill.background()
    if shadow:
        add_shadow(sh)
    if name:
        sh.name = name
    return sh


def add_text(
    slide,
    left,
    top,
    width,
    height,
    text,
    size=14,
    color=C_WHITE,
    bold=False,
    italic=False,
    align=PP_ALIGN.LEFT,
    valign=MSO_ANCHOR.TOP,
    font_name=FONT_BODY,
    name=None,
    line_spacing=1.15,
):
    tb = slide.shapes.add_textbox(Inches(left), Inches(top), Inches(width), Inches(height))
    tf = tb.text_frame
    tf.word_wrap = True
    tf.vertical_anchor = valign
    tf.margin_left = Inches(0.04)
    tf.margin_right = Inches(0.04)
    tf.margin_top = Inches(0.02)
    tf.margin_bottom = Inches(0.02)
    p = tf.paragraphs[0]
    p.alignment = align
    p.line_spacing = line_spacing
    run = p.add_run()
    run.text = text
    run.font.name = font_name
    run.font.size = Pt(size)
    run.font.bold = bold
    run.font.italic = italic
    run.font.color.rgb = color
    if name:
        tb.name = name
    return tb


def add_bullets(
    slide,
    left,
    top,
    width,
    height,
    items,
    size=12.5,
    color=C_WHITE,
    bullet_char="• ",
    space_after=5,
    name=None,
):
    tb = slide.shapes.add_textbox(Inches(left), Inches(top), Inches(width), Inches(height))
    tf = tb.text_frame
    tf.word_wrap = True
    tf.margin_left = Inches(0.05)
    tf.margin_right = Inches(0.05)
    tf.margin_top = Inches(0.02)
    tf.margin_bottom = Inches(0.02)
    for idx, item in enumerate(items):
        p = tf.paragraphs[0] if idx == 0 else tf.add_paragraph()
        p.space_after = Pt(space_after)
        p.line_spacing = 1.15
        if isinstance(item, tuple):
            lead, rest = item
            r1 = p.add_run()
            r1.text = f"{bullet_char}{lead}: "
            r1.font.name = FONT_BODY
            r1.font.size = Pt(size)
            r1.font.bold = True
            r1.font.color.rgb = C_CYAN if color == C_WHITE else C_ELECTRIC
            r2 = p.add_run()
            r2.text = rest
            r2.font.name = FONT_BODY
            r2.font.size = Pt(size)
            r2.font.color.rgb = color
        else:
            r = p.add_run()
            r.text = f"{bullet_char}{item}"
            r.font.name = FONT_BODY
            r.font.size = Pt(size)
            r.font.color.rgb = color
    if name:
        tb.name = name
    return tb


def add_header(slide, category: str, title: str, slide_num: int, dark=True, anim_step="01"):
    accent = C_CYAN if dark else C_ELECTRIC
    title_col = C_WHITE if dark else C_TEXT_DARK
    sub_col = C_SLATE_SOFT if dark else C_TEXT_MUTED

    # Category pill
    pill = add_card(
        slide,
        0.55,
        0.30,
        len(category) * 0.085 + 0.45,
        0.28,
        fill_rgb=C_ELECTRIC if dark else C_DEEP_BLUE,
        alpha_pct=30 if dark else 15,
        border_rgb=accent,
        border_width=0.9,
        shadow=False,
        name=f"ANIM_{anim_step}_FADE",
    )
    add_text(
        slide,
        0.62,
        0.32,
        len(category) * 0.085 + 0.35,
        0.24,
        category.upper(),
        size=9.5,
        color=accent if dark else C_DEEP_BLUE,
        bold=True,
        name=f"ANIM_{anim_step}_FADE",
    )

    add_text(
        slide,
        0.55,
        0.62,
        11.6,
        0.52,
        title,
        size=24,
        color=title_col,
        bold=True,
        font_name=FONT_HEAD,
        name=f"ANIM_{anim_step}_RISE",
    )

    # Bottom footer
    add_text(
        slide,
        0.55,
        7.15,
        9.0,
        0.25,
        "Employee Onboarding, Payroll & IT Asset Allocation System (HCM)  |  One Integrated Platform",
        size=9,
        color=sub_col,
    )
    add_text(
        slide,
        11.8,
        7.15,
        0.98,
        0.25,
        f"{slide_num:02d} / 16",
        size=9.5,
        color=accent if dark else C_DEEP_BLUE,
        bold=True,
        align=PP_ALIGN.RIGHT,
    )


def add_arrow(slide, left, top, width, height, color=C_CYAN, direction="right", name=None):
    shape_map = {
        "right": MSO_SHAPE.RIGHT_ARROW,
        "down": MSO_SHAPE.DOWN_ARROW,
        "up": MSO_SHAPE.UP_ARROW,
        "left": MSO_SHAPE.LEFT_ARROW,
        "left_right": MSO_SHAPE.LEFT_RIGHT_ARROW,
    }
    sh = slide.shapes.add_shape(shape_map[direction], Inches(left), Inches(top), Inches(width), Inches(height))
    sh.fill.solid()
    sh.fill.fore_color.rgb = color
    sh.line.fill.background()
    if name:
        sh.name = name
    return sh


def set_notes(slide, text: str):
    notes_slide = slide.notes_slide
    notes_slide.notes_text_frame.text = text


def build_deck():
    prs = Presentation()
    prs.slide_width = Inches(13.333)
    prs.slide_height = Inches(7.5)
    blank = prs.slide_layouts[6]

    # Pre-frame real application screenshots
    f_dash = frame_screenshot("02_dashboard.png", crop_box=(0.0, 0.0, 1.0, 0.96))
    f_emp = frame_screenshot("03_employees.png", crop_box=(0.17, 0.08, 0.99, 0.95))
    f_emp_det = frame_screenshot("04_employee_detail.png", crop_box=(0.17, 0.08, 0.99, 0.95))
    f_onb = frame_screenshot("05b_onboarding_detail.png", crop_box=(0.17, 0.08, 0.99, 0.62))
    f_tower = frame_screenshot("06_control_tower.png", crop_box=(0.17, 0.08, 0.99, 0.72))
    f_pay = frame_screenshot("07_payroll.png", crop_box=(0.17, 0.08, 0.99, 0.88))
    f_assets = frame_screenshot("09_assets.png", crop_box=(0.17, 0.08, 0.99, 0.94))
    f_approvals = frame_screenshot("11_approvals.png", crop_box=(0.17, 0.08, 0.99, 0.82))
    f_comp = frame_screenshot("12_compliance.png", crop_box=(0.17, 0.08, 0.99, 0.78))

    # =========================================================================
    # SLIDE 1: CINEMATIC PROJECT OPENING
    # =========================================================================
    s1 = prs.slides.add_slide(blank)
    set_gradient_bg(s1, C_MIDNIGHT, C_DEEP_BLUE, 315)
    bg1 = s1.shapes.add_picture(prepare_photo("photo_01.jpg", darken_alpha=155), Inches(0), Inches(0), Inches(13.333), Inches(7.5))
    bg1.name = "ANIM_01_FADE"

    # Left glass scrim & subtle neon glow line
    scrim1 = add_card(s1, 0.45, 0.85, 6.85, 5.20, fill_rgb=C_MIDNIGHT, alpha_pct=78, border_rgb=C_ELECTRIC, border_width=1.1, name="ANIM_02_FADE")
    bar1 = add_card(s1, 0.45, 0.85, 0.10, 5.20, fill_rgb=C_CYAN, alpha_pct=100, border_rgb=None, rounded=False, shadow=False, name="ANIM_02_WIPE_D")

    # Tag pill + Title + Tagline
    add_card(s1, 0.82, 1.15, 3.65, 0.34, fill_rgb=C_ELECTRIC, alpha_pct=30, border_rgb=C_CYAN, border_width=1.0, shadow=False, name="ANIM_03_FADE")
    add_text(s1, 0.90, 1.19, 3.5, 0.28, "ENTERPRISE FINAL-YEAR ENGINEERING PROJECT", size=10, color=C_CYAN, bold=True, name="ANIM_03_FADE")

    add_text(
        s1, 0.80, 1.68, 6.25, 2.35,
        "EMPLOYEE ONBOARDING,\nPAYROLL & IT ASSET\nALLOCATION SYSTEM (HCM)",
        size=31, color=C_WHITE, bold=True, font_name=FONT_HEAD, line_spacing=1.12,
        name="ANIM_04_ZOOM",
    )
    add_text(
        s1, 0.80, 4.18, 6.15, 0.65,
        "One Integrated Platform for Smarter Employee Management.",
        size=16.5, color=C_CYAN, bold=True, name="ANIM_05_RISE",
    )
    add_text(
        s1, 0.80, 4.92, 6.15, 0.95,
        "Unified Workforce Operations  •  Decimal-Safe Payroll  •  Pessimistic-Locked Hardware Governance  •  8-Role RBAC & Audited Compliance",
        size=12, color=C_SLATE_SOFT, line_spacing=1.25, name="ANIM_05_FADE",
    )

    # Right floating live dashboard preview
    add_card(s1, 7.50, 1.15, 5.45, 4.35, fill_rgb=C_DEEP_BLUE, alpha_pct=88, border_rgb=C_CYAN, border_width=1.4, name="ANIM_06_FLY_R")
    p_dash1 = s1.shapes.add_picture(f_dash, Inches(7.62), Inches(1.27), Inches(5.21), Inches(3.26))
    p_dash1.name = "ANIM_06_FLY_R"
    add_text(s1, 7.68, 4.66, 5.05, 0.68, "LIVE SYSTEM PREVIEW: Executive Overview Dashboard with Real-Time KPIs, Recharts Analytics & Audited Controls", size=10.5, color=C_SLATE_SOFT, name="ANIM_06_FADE")

    # Bottom tech badge strip
    strip = add_card(s1, 0.45, 6.25, 12.43, 0.85, fill_rgb=C_MIDNIGHT, alpha_pct=86, border_rgb=C_DEEP_BLUE, border_width=1.0, name="ANIM_07_FADE")
    logos_s1 = [("react.png", "React 18"), ("typescript.png", "TypeScript"), ("tailwind.png", "Tailwind"), ("java.png", "Java 21"), ("springboot.png", "Spring Boot"), ("security.png", "Spring Security"), ("mysql.png", "MySQL 8"), ("maven.png", "Maven")]
    for idx, (lfile, lname) in enumerate(logos_s1):
        lx = 0.72 + idx * 1.52
        im = s1.shapes.add_picture(str(LOGO_DIR / lfile), Inches(lx), Inches(6.38), Inches(0.42), Inches(0.42))
        im.name = f"ANIM_07_FADE"
        add_text(s1, lx + 0.46, 6.46, 0.98, 0.30, lname, size=10.5, color=C_WHITE, bold=True, name="ANIM_07_FADE")

    set_notes(s1, "Opening slide introducing the Enterprise HCM Platform built with React 18, TypeScript, Spring Boot 3.4.3, Spring Security, and Flyway-managed MySQL 8 / Oracle schema.")

    # =========================================================================
    # SLIDE 2: REAL-WORLD BUSINESS ENVIRONMENT
    # =========================================================================
    s2 = prs.slides.add_slide(blank)
    set_gradient_bg(s2, C_MIDNIGHT, C_DEEP_BLUE)
    bg2 = s2.shapes.add_picture(prepare_photo("photo_02.jpg", darken_alpha=178), Inches(0), Inches(0), Inches(13.333), Inches(7.5))
    bg2.name = "ANIM_01_FADE"
    add_header(s2, "Business Context", "Modern Organizations Need Connected Workforce Management", 2, dark=True, anim_step="02")

    depts = [
        ("HR Department", C_CYAN, "01  TALENT & LIFECYCLE", [
            ("Hiring & Onboarding", "10-step cross-team checklists"),
            ("Employee Master", "Profiles, transfers & verified docs"),
            ("Governance", "Approvals & SLA completion"),
        ]),
        ("Finance Department", C_ELECTRIC, "02  COMPENSATION & PAY", [
            ("Salary Structures", "Basic, HRA, allowances & statutory rules"),
            ("Payroll Cycles", "BigDecimal gross-to-net calculations"),
            ("Compliance", "Payslip PDFs & variance alerts"),
        ]),
        ("IT Department", C_VIOLET, "03  ASSETS & ACCESS", [
            ("Hardware Inventory", "Laptops, monitors & peripherals"),
            ("Asset Allocation", "Serial-tracked custody & maintenance"),
            ("Separation Gate", "Mandatory hardware return on exit"),
        ]),
    ]
    for i, (dname, dcol, tag, pts) in enumerate(depts):
        x = 0.55 + i * 4.18
        step = f"{3 + i:02d}"
        add_card(s2, x, 1.48, 3.88, 3.65, fill_rgb=C_MIDNIGHT, alpha_pct=86, border_rgb=dcol, border_width=1.4, name=f"ANIM_{step}_FLY_B")
        add_card(s2, x, 1.48, 3.88, 0.10, fill_rgb=dcol, alpha_pct=100, border_rgb=None, rounded=False, shadow=False, name=f"ANIM_{step}_WIPE_R")
        add_text(s2, x + 0.20, 1.68, 3.45, 0.25, tag, size=9.5, color=dcol, bold=True, name=f"ANIM_{step}_FADE")
        add_text(s2, x + 0.20, 1.98, 3.45, 0.40, dname, size=18.5, color=C_WHITE, bold=True, name=f"ANIM_{step}_FADE")
        add_bullets(s2, x + 0.20, 2.55, 3.48, 2.35, pts, size=12, color=C_SLATE_SOFT, space_after=8, name=f"ANIM_{step}_FADE")
        add_arrow(s2, x + 1.72, 5.20, 0.44, 0.46, color=dcol, direction="down", name=f"ANIM_06_WIPE_D")

    add_card(s2, 0.55, 5.75, 12.23, 1.12, fill_rgb=C_DEEP_BLUE, alpha_pct=92, border_rgb=C_CYAN, border_width=1.4, name="ANIM_07_ZOOM")
    add_text(
        s2, 0.85, 5.88, 11.65, 0.38,
        "SHARED EMPLOYEE LIFECYCLE  —  Every Department Contributes to One Continuous Record",
        size=15, color=C_CYAN, bold=True, align=PP_ALIGN.CENTER, name="ANIM_07_FADE",
    )
    add_text(
        s2, 0.85, 6.28, 11.65, 0.45,
        "Onboarding readiness (HR) drives payroll activation (Finance) and laptop provisioning (IT) inside one coordinated platform.",
        size=12.5, color=C_WHITE, align=PP_ALIGN.CENTER, name="ANIM_07_FADE",
    )
    set_notes(s2, "Shows how HR, Finance, and IT operate across distinct responsibilities that converge on the same employee lifecycle.")

    # =========================================================================
    # SLIDE 3: THE PROBLEM (CINEMATIC SPLIT-SCREEN)
    # =========================================================================
    s3 = prs.slides.add_slide(blank)
    set_gradient_bg(s3, C_MIDNIGHT, C_MIDNIGHT)
    p3 = s3.shapes.add_picture(prepare_photo("photo_03.jpg", darken_alpha=90), Inches(0), Inches(0), Inches(5.35), Inches(7.5))
    p3.name = "ANIM_01_FADE"

    # Left overlay badges highlighting manual friction
    add_card(s3, 0.35, 0.55, 4.65, 0.82, fill_rgb=C_MIDNIGHT, alpha_pct=84, border_rgb=C_ROSE, border_width=1.2, name="ANIM_02_FLY_L")
    add_text(s3, 0.55, 0.68, 4.25, 0.56, "HR PAPERWORK & MANUAL FOLDERS\nPhysical binders & manual email follow-ups", size=11.5, color=C_WHITE, bold=True, name="ANIM_02_FADE")
    add_card(s3, 0.35, 3.25, 4.65, 0.82, fill_rgb=C_MIDNIGHT, alpha_pct=84, border_rgb=C_AMBER, border_width=1.2, name="ANIM_04_FLY_L")
    add_text(s3, 0.55, 3.38, 4.25, 0.56, "ISOLATED PAYROLL SPREADSHEETS\nError-prone manual tax, PF & deduction math", size=11.5, color=C_WHITE, bold=True, name="ANIM_04_FADE")
    add_card(s3, 0.35, 5.95, 4.65, 0.82, fill_rgb=C_MIDNIGHT, alpha_pct=84, border_rgb=C_ELECTRIC, border_width=1.2, name="ANIM_06_FLY_L")
    add_text(s3, 0.55, 6.08, 4.25, 0.56, "UNTRACKED IT ASSET SHEETS\nLost custody history & unrecovered exit laptops", size=11.5, color=C_WHITE, bold=True, name="ANIM_06_FADE")

    # Right pain-point breakdown
    add_card(s3, 5.65, 0.32, 2.25, 0.28, fill_rgb=C_ROSE, alpha_pct=25, border_rgb=C_ROSE, border_width=0.9, shadow=False, name="ANIM_01_FADE")
    add_text(s3, 5.75, 0.34, 2.05, 0.24, "THE OPERATIONAL GAP", size=9.5, color=C_ROSE, bold=True, name="ANIM_01_FADE")
    add_text(s3, 5.65, 0.65, 7.20, 0.45, "Disconnected Processes Create Operational Challenges", size=19, color=C_WHITE, bold=True, font_name=FONT_HEAD, name="ANIM_01_RISE")

    problems = [
        ("01", "Manual Employee Records", "Duplicate spreadsheets and inconsistent profile updates across HR & managers."),
        ("02", "Delayed Onboarding", "New hires wait days for accounts & laptops due to uncoordinated checklists."),
        ("03", "Payroll Processing Errors", "Manual formulas risk inaccurate statutory PF/PT/TDS deductions & payouts."),
        ("04", "Poor Asset Tracking", "Zero concurrency locks cause double-booking and lost offboarding hardware."),
        ("05", "Approval Delays", "Opaque email sign-offs stall onboarding clearance and salary disbursements."),
        ("06", "Scattered Information", "No single audit trail linking HR changes, payroll approvals & IT custody."),
    ]
    for idx, (num, title, desc) in enumerate(problems):
        col = idx % 2
        row = idx // 2
        px = 5.65 + col * 3.65
        py = 1.38 + row * 1.62
        st = f"{idx + 2:02d}"
        add_card(s3, px, py, 3.45, 1.44, fill_rgb=C_DEEP_BLUE, alpha_pct=78, border_rgb=C_ROSE, border_width=1.0, name=f"ANIM_{st}_FLY_R")
        add_text(s3, px + 0.16, py + 0.12, 0.45, 0.30, num, size=14, color=C_ROSE, bold=True, name=f"ANIM_{st}_FADE")
        add_text(s3, px + 0.62, py + 0.12, 2.70, 0.32, title, size=13, color=C_WHITE, bold=True, name=f"ANIM_{st}_FADE")
        add_text(s3, px + 0.16, py + 0.52, 3.12, 0.82, desc, size=10.5, color=C_SLATE_SOFT, line_spacing=1.2, name=f"ANIM_{st}_FADE")

    add_card(s3, 5.65, 6.26, 7.10, 0.68, fill_rgb=C_ROSE, alpha_pct=22, border_rgb=C_ROSE, border_width=1.1, name="ANIM_09_ZOOM")
    add_text(s3, 5.82, 6.40, 6.76, 0.38, "Disconnected Departments:  HR   X   Finance   X   IT   X   Management", size=13, color=C_WHITE, bold=True, align=PP_ALIGN.CENTER, name="ANIM_09_FADE")
    add_text(s3, 11.8, 7.15, 0.98, 0.25, "03 / 16", size=9.5, color=C_CYAN, bold=True, align=PP_ALIGN.RIGHT)
    set_notes(s3, "Highlights the six operational problems solved by unifying HR, Finance, and IT into a single database-backed platform.")

    # =========================================================================
    # SLIDE 4: OUR PROPOSED SOLUTION
    # =========================================================================
    s4 = prs.slides.add_slide(blank)
    set_gradient_bg(s4, C_MIDNIGHT, C_DEEP_BLUE, 290)
    add_header(s4, "Proposed Solution", "One Integrated HCM Platform", 4, dark=True, anim_step="01")

    # Central platform UI hub
    add_card(s4, 3.65, 1.50, 6.03, 4.18, fill_rgb=C_MIDNIGHT, alpha_pct=94, border_rgb=C_CYAN, border_width=1.8, name="ANIM_02_ZOOM")
    p_hub = s4.shapes.add_picture(f_dash, Inches(3.80), Inches(1.64), Inches(5.73), Inches(3.58))
    p_hub.name = "ANIM_02_ZOOM"
    add_text(s4, 3.80, 5.26, 5.73, 0.32, "UNIFIED SPRING BOOT + REACT ENTERPRISE CORE  (/api/v1)", size=10.5, color=C_CYAN, bold=True, align=PP_ALIGN.CENTER, name="ANIM_02_FADE")

    hubs = [
        (0.45, 1.55, 2.75, 1.75, "HR Department", "Directory, Onboarding,\nDocument Verify & Transfers", C_CYAN, "03"),
        (10.13, 1.55, 2.75, 1.75, "Finance Department", "Salary Bands, Payroll Runs,\nPDF Payslips & Variance", C_ELECTRIC, "04"),
        (0.45, 3.85, 2.75, 1.75, "IT Department", "Inventory Registry,\nLocked Custody & Health", C_VIOLET, "05"),
        (10.13, 3.85, 2.75, 1.75, "Employees", "Self-Service Profile,\nPayslips & My Assets", C_EMERALD, "06"),
        (4.15, 5.95, 5.03, 1.02, "Administration & Governance", "8-Role RBAC  •  Central Approvals  •  SHA-256 Audit Ledger", C_AMBER, "07"),
    ]
    for (hx, hy, hw, hh, htitle, hdesc, hcol, st) in hubs:
        add_card(s4, hx, hy, hw, hh, fill_rgb=C_DEEP_BLUE, alpha_pct=88, border_rgb=hcol, border_width=1.4, name=f"ANIM_{st}_FLY_B")
        add_text(s4, hx + 0.16, hy + 0.16, hw - 0.32, 0.34, htitle, size=14, color=hcol, bold=True, align=PP_ALIGN.CENTER, name=f"ANIM_{st}_FADE")
        add_text(s4, hx + 0.16, hy + 0.56, hw - 0.32, hh - 0.66, hdesc, size=11, color=C_WHITE, align=PP_ALIGN.CENTER, name=f"ANIM_{st}_FADE")

    # Bidirectional animated connectors
    add_arrow(s4, 3.24, 2.25, 0.38, 0.32, color=C_CYAN, direction="left_right", name="ANIM_08_WIPE_R")
    add_arrow(s4, 9.71, 2.25, 0.38, 0.32, color=C_ELECTRIC, direction="left_right", name="ANIM_08_WIPE_R")
    add_arrow(s4, 3.24, 4.55, 0.38, 0.32, color=C_VIOLET, direction="left_right", name="ANIM_08_WIPE_R")
    add_arrow(s4, 9.71, 4.55, 0.38, 0.32, color=C_EMERALD, direction="left_right", name="ANIM_08_WIPE_R")
    add_arrow(s4, 6.50, 5.70, 0.32, 0.23, color=C_AMBER, direction="up", name="ANIM_08_WIPE_U")

    set_notes(s4, "Visualizes the central HCM platform linking HR, Finance, IT, Employees, and Administration in real time over REST APIs and transactional MySQL persistence.")

    # =========================================================================
    # SLIDE 5: PROJECT OBJECTIVES (8 CARDS)
    # =========================================================================
    s5 = prs.slides.add_slide(blank)
    set_gradient_bg(s5, C_MIDNIGHT, C_DEEP_BLUE, 270)
    add_header(s5, "Project Goals", "What We Aim to Achieve", 5, dark=True, anim_step="01")

    objectives = [
        ("01", "Centralized Employee Records", "Single normalized repository for workforce profiles, job changes & verified documents.", C_CYAN),
        ("02", "Simplified Onboarding", "Structured 10-step departmental checklists with dependency tracking & SLA alerts.", C_ELECTRIC),
        ("03", "Efficient Payroll Processing", "Precision BigDecimal salary calculation, tax deductions, approval locks & PDFs.", C_EMERALD),
        ("04", "Accurate IT Asset Tracking", "Row-locked hardware checkout, maintenance repair logs & exit return gating.", C_VIOLET),
        ("05", "Faster Approvals", "Unified multi-department approval queue with full chronological decision history.", C_AMBER),
        ("06", "Departmental Coordination", "Event-driven notifications and real-time lifecycle visibility across HR, IT & Finance.", C_CYAN),
        ("07", "Secure Access Management", "8-role RBAC, short-lived JWT access tokens, cookie rotation & lockout protection.", C_ELECTRIC),
        ("08", "Reliable Data Integrity", "Flyway versioned schema, Hibernate validation & tamper-evident SHA-256 audits.", C_EMERALD),
    ]
    for idx, (num, otitle, odesc, ocol) in enumerate(objectives):
        c = idx % 4
        r = idx // 4
        ox = 0.55 + c * 3.12
        oy = 1.48 + r * 2.75
        st = f"{idx + 2:02d}"
        add_card(s5, ox, oy, 2.90, 2.48, fill_rgb=C_DEEP_BLUE, alpha_pct=85, border_rgb=ocol, border_width=1.2, name=f"ANIM_{st}_RISE")
        add_card(s5, ox, oy, 2.90, 0.08, fill_rgb=ocol, alpha_pct=100, border_rgb=None, rounded=False, shadow=False, name=f"ANIM_{st}_WIPE_R")
        add_text(s5, ox + 0.18, oy + 0.22, 0.70, 0.42, num, size=22, color=ocol, bold=True, name=f"ANIM_{st}_FADE")
        add_text(s5, ox + 0.18, oy + 0.72, 2.54, 0.56, otitle, size=14, color=C_WHITE, bold=True, name=f"ANIM_{st}_FADE")
        add_text(s5, ox + 0.18, oy + 1.36, 2.54, 0.96, odesc, size=11, color=C_SLATE_SOFT, line_spacing=1.22, name=f"ANIM_{st}_FADE")

    set_notes(s5, "Covers the eight core functional and non-functional objectives realized in the HCM platform.")

    # =========================================================================
    # SLIDE 6: TECHNOLOGY STACK (GENUINE PROJECT STACK ONLY)
    # =========================================================================
    s6 = prs.slides.add_slide(blank)
    set_gradient_bg(s6, C_LIGHT, RGBColor(0xF8, 0xFA, 0xFC), 270)
    add_header(s6, "Confirmed Stack", "Technology Behind the Platform", 6, dark=False, anim_step="01")

    layers = [
        ("FRONTEND LAYER", C_ELECTRIC, [
            ("react.png", "React 18.3 + Vite 6", "SPA component architecture & strict TypeScript 5.6 UI"),
            ("typescript.png", "TanStack Query & Zod", "API caching, form validation & Recharts visualizations"),
            ("tailwind.png", "Tailwind CSS 3.4", "Responsive enterprise design & Lucide icon system"),
        ]),
        ("BACKEND & SECURITY LAYER", C_EMERALD, [
            ("java.png", "Java 21 LTS", "Strongly typed enterprise services & BigDecimal math"),
            ("springboot.png", "Spring Boot 3.4.3 REST", "Modular REST controllers, JPA/Hibernate & OpenPDF"),
            ("security.png", "Spring Security + JJWT", "HS512 JWT, HttpOnly refresh cookies & 8-role RBAC"),
        ]),
        ("DATABASE & MIGRATIONS LAYER", C_AMBER, [
            ("mysql.png", "MySQL 8.0 + Flyway V1–V3", "42 normalized tables, foreign keys & schema validation"),
            ("oracle.png", "Oracle 23ai+ & Forms 14c", "Prod target DDL, 10 PL/SQL pkgs & offline-built .fmb"),
        ]),
        ("BUILD, TESTING & TOOLING", C_VIOLET, [
            ("maven.png", "Maven 3.9 + Git / GitHub", "Reproducible builds, version control & OpenAPI 3 docs"),
            ("react.png", "Vitest & Playwright", "33 Backend JUnit, 35 Vitest UI & 8 Chrome E2E tests"),
        ]),
    ]
    for li, (lname, lcol, items) in enumerate(layers):
        ly = 1.32 + li * 1.42
        st = f"{li + 2:02d}"
        add_card(s6, 0.55, ly, 12.23, 1.24, fill_rgb=C_WHITE, alpha_pct=100, border_rgb=lcol, border_width=1.4, name=f"ANIM_{st}_FLY_L")
        add_card(s6, 0.55, ly, 2.35, 1.24, fill_rgb=C_MIDNIGHT, alpha_pct=100, border_rgb=None, rounded=False, shadow=False, name=f"ANIM_{st}_WIPE_R")
        add_text(s6, 0.72, ly + 0.34, 2.05, 0.56, lname, size=11.5, color=lcol, bold=True, name=f"ANIM_{st}_FADE")

        col_w = 9.45 / len(items)
        for ii, (logo_f, ttitle, tdesc) in enumerate(items):
            ix = 3.10 + ii * col_w
            im = s6.shapes.add_picture(str(LOGO_DIR / logo_f), Inches(ix), Inches(ly + 0.28), Inches(0.58), Inches(0.58))
            im.name = f"ANIM_{st}_ZOOM"
            add_text(s6, ix + 0.68, ly + 0.18, col_w - 0.80, 0.32, ttitle, size=12.5, color=C_TEXT_DARK, bold=True, name=f"ANIM_{st}_FADE")
            add_text(s6, ix + 0.68, ly + 0.54, col_w - 0.80, 0.58, tdesc, size=10, color=C_TEXT_MUTED, line_spacing=1.15, name=f"ANIM_{st}_FADE")

    set_notes(s6, "Lists only technologies verified inside backend/pom.xml, hcm-frontend/package.json, and oracle/ tooling.")

    # =========================================================================
    # SLIDE 7: SYSTEM ARCHITECTURE (REQUEST FLOW)
    # =========================================================================
    s7 = prs.slides.add_slide(blank)
    set_gradient_bg(s7, C_MIDNIGHT, C_DEEP_BLUE, 270)
    add_header(s7, "Technical Blueprint", "How the HCM System Works", 7, dark=True, anim_step="01")

    tiers = [
        ("1. USER (Browser)", "HR / Finance / IT / Employee / Super Admin via HTTPS / Localhost:3000", C_CYAN),
        ("2. REACT 18 + TS FRONTEND", "RoleGuard + Axios Interceptor (Bearer JWT + X-Correlation-ID)", C_ELECTRIC),
        ("3. REST API LAYER (/api/v1)", "OpenAPI Controllers + @Valid DTOs + Rate Limiter", C_ELECTRIC),
        ("4. SPRING SECURITY LAYER", "RequestCorrelationFilter -> AuthRateLimitFilter -> JwtAuthenticationFilter -> @PreAuthorize", C_EMERALD),
        ("5. BUSINESS SERVICES", "Employee  •  Onboarding  •  Payroll  •  Assets  •  Approvals  •  Lifecycle  •  Intelligence  •  Audit", C_CYAN),
        ("6. MYSQL 8 / ORACLE DB (Flyway V1–V3)", "Spring Data JPA (ddl-auto: validate)  •  Pessimistic Locks  •  42 Normalized Tables", C_AMBER),
    ]
    for ti, (tname, tdesc, tcol) in enumerate(tiers):
        ty = 1.32 + ti * 0.94
        st = f"{ti + 2:02d}"
        is_sec = ti == 3
        add_card(
            s7, 0.55, ty, 7.15, 0.72,
            fill_rgb=RGBColor(0x0B, 0x3B, 0x2E) if is_sec else C_DEEP_BLUE,
            alpha_pct=92, border_rgb=tcol, border_width=2.0 if is_sec else 1.2,
            name=f"ANIM_{st}_FLY_L",
        )
        add_text(s7, 0.75, ty + 0.08, 6.75, 0.28, tname, size=12, color=tcol, bold=True, name=f"ANIM_{st}_FADE")
        add_text(s7, 0.75, ty + 0.36, 6.75, 0.28, tdesc, size=10, color=C_WHITE, name=f"ANIM_{st}_FADE")
        if ti < len(tiers) - 1:
            add_arrow(s7, 3.98, ty + 0.73, 0.28, 0.19, color=C_CYAN, direction="down", name=f"ANIM_{st}_WIPE_D")

    # Right architectural trace panel
    add_card(s7, 8.05, 1.32, 4.73, 5.42, fill_rgb=C_MIDNIGHT, alpha_pct=88, border_rgb=C_ELECTRIC, border_width=1.4, name="ANIM_08_FLY_R")
    add_text(s7, 8.28, 1.50, 4.28, 0.35, "Sample Request Lifecycle Trace", size=15, color=C_CYAN, bold=True, name="ANIM_08_FADE")
    trace_pts = [
        ("Step 1 — Auth Request", "React attaches Bearer JWT & X-Correlation-ID header."),
        ("Step 2 — Security Filter Chain", "JwtAuthenticationFilter verifies HS512 token & Role Authorities."),
        ("Step 3 — Service Transaction", "@Transactional @Service executes domain logic & BigDecimal / DB locks."),
        ("Step 4 — Audit & Outbox", "AuditService hashes SHA-256 chain link; DomainEventService writes outbox."),
        ("Step 5 — Database Response", "MySQL/Oracle commits transaction & returns standardized ApiResponse<T> JSON."),
    ]
    add_bullets(s7, 8.28, 2.02, 4.28, 3.55, trace_pts, size=11.5, color=C_SLATE_SOFT, space_after=10, name="ANIM_09_FADE")

    add_card(s7, 8.28, 5.70, 4.28, 0.84, fill_rgb=C_EMERALD, alpha_pct=20, border_rgb=C_EMERALD, border_width=1.0, shadow=False, name="ANIM_10_ZOOM")
    add_text(s7, 8.36, 5.74, 4.12, 0.76, "Upward Response Path Verified:\n33 Automated JUnit & MockMvc Integration Tests Passing", size=9.8, color=C_WHITE, bold=True, align=PP_ALIGN.CENTER, valign=MSO_ANCHOR.MIDDLE, name="ANIM_10_FADE")

    set_notes(s7, "Explains the layered architecture from browser to Spring Security filters, domain services, and relational Flyway-validated persistence.")

    # =========================================================================
    # SLIDE 8: EMPLOYEE MANAGEMENT
    # =========================================================================
    s8 = prs.slides.add_slide(blank)
    set_gradient_bg(s8, C_LIGHT, RGBColor(0xF8, 0xFA, 0xFC), 270)
    add_header(s8, "Core Module 01", "Centralized Employee Information Management", 8, dark=False, anim_step="01")

    # Left HR Photo Card
    p_hr = s8.shapes.add_picture(prepare_photo("photo_04.jpg", darken_alpha=25, target_ratio=(3, 4)), Inches(0.55), Inches(1.32), Inches(4.15), Inches(5.48))
    p_hr.name = "ANIM_02_FADE"
    add_card(s8, 0.70, 5.15, 3.85, 1.50, fill_rgb=C_MIDNIGHT, alpha_pct=88, border_rgb=C_CYAN, border_width=1.2, name="ANIM_03_RISE")
    add_text(s8, 0.88, 5.28, 3.50, 0.30, "HR Governance Controls", size=12.5, color=C_CYAN, bold=True, name="ANIM_03_FADE")
    add_bullets(s8, 0.88, 5.62, 3.50, 0.96, [
        "Masked PII (PAN/Aadhaar/Bank)",
        "Secure Document Verification (<=5MB)",
        "Department Transfers & Exit Gate",
    ], size=10.5, color=C_WHITE, space_after=3, name="ANIM_03_FADE")

    # Right Live UI Screen
    p_emp_ui = s8.shapes.add_picture(f_emp, Inches(4.92), Inches(1.30), Inches(7.92), Inches(4.32))
    p_emp_ui.name = "ANIM_04_FLY_R"

    # Editable sample record & capability strip below screenshot
    emp_cards = [
        ("Sample Record", "Ananya Iyer (EMP-10004)\nIT & Infrastructure Lead", C_ELECTRIC),
        ("Profile & PII Security", "Masked PAN: XXXXXX234F\nOwner / HR RBAC enforced", C_EMERALD),
        ("Lifecycle & Docs", "PDF/PNG Upload Verification\nAudit History & Transfers", C_VIOLET),
    ]
    for ei, (et, ed, ec) in enumerate(emp_cards):
        ex = 4.95 + ei * 2.66
        st = f"{5 + ei:02d}"
        add_card(s8, ex, 5.75, 2.52, 1.10, fill_rgb=C_WHITE, alpha_pct=100, border_rgb=ec, border_width=1.4, name=f"ANIM_{st}_RISE")
        add_text(s8, ex + 0.14, 5.84, 2.24, 0.28, et, size=11, color=ec, bold=True, name=f"ANIM_{st}_FADE")
        add_text(s8, ex + 0.14, 6.14, 2.24, 0.62, ed, size=10, color=C_TEXT_DARK, name=f"ANIM_{st}_FADE")

    set_notes(s8, "Demonstrates centralized employee directory, detail records, PII masking via MaskingUtil, and secure document verification.")

    # =========================================================================
    # SLIDE 9: EMPLOYEE ONBOARDING
    # =========================================================================
    s9 = prs.slides.add_slide(blank)
    set_gradient_bg(s9, C_MIDNIGHT, C_DEEP_BLUE, 290)
    add_header(s9, "Core Module 02", "A Smarter Employee Onboarding Journey", 9, dark=True, anim_step="01")

    # Top 6-Stage Animated Workflow
    ob_stages = [
        ("1. Employee\nRegistration", C_CYAN),
        ("2. Document\nSubmission", C_CYAN),
        ("3. Document\nVerification", C_ELECTRIC),
        ("4. HR\nApproval", C_ELECTRIC),
        ("5. Manager\nSign-Off", C_EMERALD),
        ("6. Onboarding\nCompleted", C_EMERALD),
    ]
    for si, (stitle, scol) in enumerate(ob_stages):
        sx = 0.55 + si * 2.08
        st = f"{si + 2:02d}"
        add_card(s9, sx, 1.32, 1.76, 0.88, fill_rgb=C_DEEP_BLUE, alpha_pct=92, border_rgb=scol, border_width=1.4, name=f"ANIM_{st}_ZOOM")
        add_text(s9, sx + 0.08, 1.44, 1.60, 0.64, stitle, size=11, color=C_WHITE, bold=True, align=PP_ALIGN.CENTER, name=f"ANIM_{st}_FADE")
        if si < len(ob_stages) - 1:
            add_arrow(s9, sx + 1.80, 1.63, 0.24, 0.24, color=C_CYAN, direction="right", name=f"ANIM_{st}_WIPE_R")

    # Bottom Left Onboarding Meeting Photo + Control Tower summary
    p_ob_photo = s9.shapes.add_picture(prepare_photo("photo_05.jpg", darken_alpha=20, target_ratio=(16, 10)), Inches(0.55), Inches(2.45), Inches(4.55), Inches(2.85))
    p_ob_photo.name = "ANIM_08_FADE"
    add_card(s9, 0.55, 5.45, 4.55, 1.45, fill_rgb=C_MIDNIGHT, alpha_pct=90, border_rgb=C_CYAN, border_width=1.2, name="ANIM_09_RISE")
    add_text(s9, 0.72, 5.56, 4.20, 0.28, "Lifecycle Control Tower Intelligence", size=12, color=C_CYAN, bold=True, name="ANIM_09_FADE")
    add_bullets(s9, 0.72, 5.88, 4.20, 0.92, [
        "10-step checklists across HR, Finance & IT",
        "Prerequisite dependency locks & SLA breach flags",
        "Automated 0–100 Readiness Score per candidate",
    ], size=10.5, color=C_SLATE_SOFT, space_after=3, name="ANIM_09_FADE")

    # Bottom Right Real UI Screenshots (Onboarding Detail + Control Tower)
    p_ob_ui = s9.shapes.add_picture(f_onb, Inches(5.32), Inches(2.40), Inches(7.50), Inches(2.55))
    p_ob_ui.name = "ANIM_10_FLY_R"
    p_ct_ui = s9.shapes.add_picture(f_tower, Inches(5.32), Inches(5.00), Inches(7.50), Inches(1.98))
    p_ct_ui.name = "ANIM_11_FLY_B"

    set_notes(s9, "Walks through the 6-stage onboarding flow backed by real 10-task checklists, dependency blocking, and Lifecycle Control Tower readiness metrics.")

    # =========================================================================
    # SLIDE 10: PAYROLL MANAGEMENT
    # =========================================================================
    s10 = prs.slides.add_slide(blank)
    set_gradient_bg(s10, C_LIGHT, RGBColor(0xF8, 0xFA, 0xFC), 270)
    add_header(s10, "Core Module 03", "Accurate and Organized Payroll Processing", 10, dark=False, anim_step="01")

    # Top 6-Stage Workflow
    pay_stages = [
        "1. Salary\nStructure",
        "2. Earnings\nCalculation",
        "3. PF / PT / TDS\nDeductions",
        "4. Net Salary\n(BigDecimal)",
        "5. Finance\nApproval",
        "6. OpenPDF\nPayslip",
    ]
    for pi, ptitle in enumerate(pay_stages):
        px = 0.55 + pi * 2.08
        st = f"{pi + 2:02d}"
        add_card(s10, px, 1.28, 1.76, 0.80, fill_rgb=C_MIDNIGHT, alpha_pct=100, border_rgb=C_ELECTRIC, border_width=1.2, name=f"ANIM_{st}_WIPE_R")
        add_text(s10, px + 0.08, 1.38, 1.60, 0.60, ptitle, size=10.5, color=C_WHITE, bold=True, align=PP_ALIGN.CENTER, name=f"ANIM_{st}_FADE")
        if pi < len(pay_stages) - 1:
            add_arrow(s10, px + 1.80, 1.56, 0.24, 0.24, color=C_ELECTRIC, direction="right", name=f"ANIM_{st}_WIPE_R")

    # Bottom Left: Finance photo + Editable Salary Breakdown Native Chart
    p_fin = s10.shapes.add_picture(prepare_photo("photo_06.jpg", darken_alpha=15, target_ratio=(16, 10)), Inches(0.55), Inches(2.26), Inches(4.25), Inches(2.15))
    p_fin.name = "ANIM_08_FADE"

    add_card(s10, 0.55, 4.52, 4.25, 2.46, fill_rgb=C_WHITE, alpha_pct=100, border_rgb=C_ELECTRIC, border_width=1.2, name="ANIM_09_RISE")
    chart_data = CategoryChartData()
    chart_data.categories = ["Basic", "HRA", "Allow.", "PF+Tax", "Net Pay"]
    chart_data.add_series("Illustrative Sample (INR k)", (60, 30, 30, -22, 98))
    chart_frame = s10.shapes.add_chart(XL_CHART_TYPE.COLUMN_CLUSTERED, Inches(0.66), Inches(4.82), Inches(4.02), Inches(2.08), chart_data)
    chart_frame.name = "ANIM_09_FADE"
    ch = chart_frame.chart
    ch.has_legend = False
    ch.has_title = False
    ch.plots[0].series[0].format.fill.solid()
    ch.plots[0].series[0].format.fill.fore_color.rgb = C_ELECTRIC
    add_text(s10, 0.68, 4.58, 3.98, 0.26, "Illustrative Sample Salary Composition (₹ Thousands)", size=10, color=C_TEXT_DARK, bold=True, name="ANIM_09_FADE")

    # Bottom Right: Real Live Payroll Screenshot
    p_pay_ui = s10.shapes.add_picture(f_pay, Inches(5.00), Inches(2.24), Inches(7.85), Inches(4.74))
    p_pay_ui.name = "ANIM_10_FLY_R"

    set_notes(s10, "Combines Finance workflow photo, an editable PowerPoint chart clearly labelled Illustrative Sample, and live Payroll UI showing ₹11,60,000 gross / ₹9,36,800 net runs.")

    # =========================================================================
    # SLIDE 11: IT ASSET ALLOCATION
    # =========================================================================
    s11 = prs.slides.add_slide(blank)
    set_gradient_bg(s11, C_MIDNIGHT, C_DEEP_BLUE, 270)
    add_header(s11, "Core Module 04", "Complete IT Asset Tracking and Allocation", 11, dark=True, anim_step="01")

    asset_stages = [
        "1. Asset\nRegistration",
        "2. Inventory\nPool",
        "3. Pessimistic-Lock\nAllocation",
        "4. Tracking &\nMaintenance",
        "5. Return /\nExit Recovery",
    ]
    for ai, atitle in enumerate(asset_stages):
        ax = 0.55 + ai * 2.52
        st = f"{ai + 2:02d}"
        add_card(s11, ax, 1.28, 2.15, 0.80, fill_rgb=C_DEEP_BLUE, alpha_pct=92, border_rgb=C_CYAN, border_width=1.3, name=f"ANIM_{st}_ZOOM")
        add_text(s11, ax + 0.08, 1.38, 1.99, 0.60, atitle, size=10.5, color=C_WHITE, bold=True, align=PP_ALIGN.CENTER, name=f"ANIM_{st}_FADE")
        if ai < len(asset_stages) - 1:
            add_arrow(s11, ax + 2.20, 1.56, 0.26, 0.24, color=C_CYAN, direction="right", name=f"ANIM_{st}_WIPE_R")

    # Bottom Left: IT Assets Photo + Editable Doughnut Chart (Live Seed Snapshot: 5 Available, 2 Allocated, 1 Maintenance)
    p_it = s11.shapes.add_picture(prepare_photo("photo_07.jpg", darken_alpha=20, target_ratio=(16, 10)), Inches(0.55), Inches(2.26), Inches(4.25), Inches(2.22))
    p_it.name = "ANIM_07_FADE"

    add_card(s11, 0.55, 4.58, 4.25, 2.40, fill_rgb=C_DEEP_BLUE, alpha_pct=92, border_rgb=C_VIOLET, border_width=1.2, name="ANIM_08_RISE")
    d_data = CategoryChartData()
    d_data.categories = ["Available (5)", "Allocated (2)", "Maintenance (1)"]
    d_data.add_series("Fleet", (5, 2, 1))
    d_frame = s11.shapes.add_chart(XL_CHART_TYPE.DOUGHNUT, Inches(0.65), Inches(4.88), Inches(4.05), Inches(2.02), d_data)
    d_frame.name = "ANIM_08_FADE"
    dch = d_frame.chart
    dch.has_title = False
    dch.has_legend = True
    dch.legend.position = XL_LEGEND_POSITION.RIGHT
    dch.legend.font.size = Pt(9.5)
    dch.legend.font.color.rgb = C_WHITE
    add_text(s11, 0.70, 4.64, 3.95, 0.26, "Live Seed Inventory Distribution (8 Assets)", size=10.5, color=C_CYAN, bold=True, name="ANIM_08_FADE")

    # Bottom Right: Real Live IT Assets Inventory Screenshot
    p_as_ui = s11.shapes.add_picture(f_assets, Inches(5.00), Inches(2.24), Inches(7.85), Inches(4.74))
    p_as_ui.name = "ANIM_09_FLY_R"

    set_notes(s11, "Showcases photorealistic hardware inspection, live inventory table screenshot, and native editable Doughnut chart matching the 8 seeded assets.")

    # =========================================================================
    # SLIDE 12: APPROVAL MANAGEMENT
    # =========================================================================
    s12 = prs.slides.add_slide(blank)
    set_gradient_bg(s12, C_LIGHT, RGBColor(0xF8, 0xFA, 0xFC), 270)
    add_header(s12, "Core Module 05", "Connecting HR, Finance and IT", 12, dark=False, anim_step="01")

    # Left: 3-Dept Approval Chain + 4 Status Cards
    chain = [
        ("HR Approval", "Onboarding clearance & employee records", C_CYAN),
        ("Finance Processing", "Payroll cycles & variance acknowledgment", C_ELECTRIC),
        ("IT Allocation", "Hardware custody & exit recovery clearance", C_VIOLET),
        ("Final Governance Status", "Immutable approval history & SHA-256 audit entry", C_EMERALD),
    ]
    for ci, (ct, cd, cc) in enumerate(chain):
        cy = 1.32 + ci * 0.96
        st = f"{ci + 2:02d}"
        add_card(s12, 0.55, cy, 5.45, 0.72, fill_rgb=C_WHITE, alpha_pct=100, border_rgb=cc, border_width=1.5, name=f"ANIM_{st}_FLY_L")
        add_text(s12, 0.75, cy + 0.08, 5.05, 0.28, ct, size=12.5, color=C_TEXT_DARK, bold=True, name=f"ANIM_{st}_FADE")
        add_text(s12, 0.75, cy + 0.36, 5.05, 0.26, cd, size=10, color=C_TEXT_MUTED, name=f"ANIM_{st}_FADE")
        if ci < len(chain) - 1:
            add_arrow(s12, 3.12, cy + 0.74, 0.28, 0.20, color=cc, direction="down", name=f"ANIM_{st}_WIPE_D")

    # 4 Status Cards along bottom left
    statuses = [
        ("PENDING", C_AMBER),
        ("APPROVED", C_EMERALD),
        ("REJECTED", C_ROSE),
        ("IN PROGRESS", C_ELECTRIC),
    ]
    for si, (sname, scol) in enumerate(statuses):
        sx = 0.55 + si * 1.38
        add_card(s12, sx, 5.32, 1.28, 0.62, fill_rgb=C_MIDNIGHT, alpha_pct=100, border_rgb=scol, border_width=1.4, name="ANIM_06_ZOOM")
        add_text(s12, sx + 0.04, 5.48, 1.20, 0.30, sname, size=9.5, color=scol, bold=True, align=PP_ALIGN.CENTER, name="ANIM_06_FADE")

    add_card(s12, 0.55, 6.08, 5.45, 0.80, fill_rgb=C_DEEP_BLUE, alpha_pct=100, border_rgb=C_CYAN, border_width=1.0, shadow=False, name="ANIM_07_FADE")
    add_text(s12, 0.72, 6.20, 5.10, 0.56, "Category Scoped RBAC Rule: Only HR approves Onboarding, Finance approves Payroll, and IT approves Asset requests (SUPER_ADMIN oversees all).", size=10, color=C_WHITE, name="ANIM_07_FADE")

    # Right: Collaboration photo + Real Approvals UI Screenshot
    p_col = s12.shapes.add_picture(prepare_photo("photo_08.jpg", darken_alpha=15, target_ratio=(16, 7)), Inches(6.25), Inches(1.30), Inches(6.55), Inches(2.25))
    p_col.name = "ANIM_08_FADE"
    p_app_ui = s12.shapes.add_picture(f_approvals, Inches(6.25), Inches(3.68), Inches(6.55), Inches(3.25))
    p_app_ui.name = "ANIM_09_FLY_R"

    set_notes(s12, "Shows unified cross-department approvals combining corporate team collaboration photography with the live Approvals & Governance Audit queue.")

    # =========================================================================
    # SLIDE 13: ROLE-BASED ACCESS AND SECURITY
    # =========================================================================
    s13 = prs.slides.add_slide(blank)
    set_gradient_bg(s13, C_MIDNIGHT, C_DEEP_BLUE)
    bg13 = s13.shapes.add_picture(prepare_photo("photo_09.jpg", darken_alpha=172), Inches(0), Inches(0), Inches(13.333), Inches(7.5))
    bg13.name = "ANIM_01_FADE"
    add_header(s13, "Enterprise Security", "Security at Every Level", 13, dark=True, anim_step="02")

    # Left: Shield & Layered Security Controls
    add_card(s13, 0.55, 1.32, 6.10, 5.58, fill_rgb=C_MIDNIGHT, alpha_pct=88, border_rgb=C_CYAN, border_width=1.5, name="ANIM_03_ZOOM")
    sec_badge = s13.shapes.add_picture(str(LOGO_DIR / "security.png"), Inches(0.80), Inches(1.48), Inches(0.56), Inches(0.56))
    sec_badge.name = "ANIM_03_ZOOM"
    add_text(s13, 1.48, 1.54, 4.95, 0.42, "Layered Defense-in-Depth Architecture", size=16, color=C_CYAN, bold=True, name="ANIM_03_FADE")

    sec_layers = [
        ("JWT + Cookie Rotation", "15m HS512 access token + HttpOnly SameSite=Lax cookie with reuse family revocation."),
        ("Brute-Force & Rate Defense", "5-attempt account lockout (HTTP 423) & sliding-window IP throttling (60 req/min)."),
        ("RBAC & Method Authorization", "@PreAuthorize guards across every REST endpoint + self-service isolation."),
        ("Validation, Masking & CSV Safety", "Bean Validation DTOs, PII masking, 5MB upload whitelist & CSV formula escaping."),
        ("Database Integrity & Locks", "Flyway schema validation, BigDecimal financial math & PESSIMISTIC_WRITE locks."),
        ("Tamper-Evident SHA-256 Ledger", "Chained audit checksums + X-Correlation-ID tracing across all workflows."),
    ]
    for si, (stitle, sdesc) in enumerate(sec_layers):
        sy = 2.18 + si * 0.76
        st = f"{4 + si // 2:02d}"
        add_card(s13, 0.78, sy, 5.64, 0.66, fill_rgb=C_DEEP_BLUE, alpha_pct=84, border_rgb=C_EMERALD if si == 5 else C_ELECTRIC, border_width=1.0, shadow=False, name=f"ANIM_{st}_WIPE_R")
        add_text(s13, 0.94, sy + 0.06, 5.32, 0.24, stitle, size=11, color=C_CYAN, bold=True, name=f"ANIM_{st}_FADE")
        add_text(s13, 0.94, sy + 0.31, 5.32, 0.30, sdesc, size=9.5, color=C_WHITE, name=f"ANIM_{st}_FADE")

    # Right: 5 Primary Role Cards + Live Compliance Verification Snapshot
    roles = [
        ("SUPER_ADMIN", "Full platform governance, user/role provisioning & SHA-256 audit verification", C_VIOLET),
        ("HR_ADMIN / HR_MANAGER", "Employee onboarding, document verification, transfers & exit clearances", C_CYAN),
        ("FINANCE_ADMIN / MANAGER", "Salary structures, payroll processing, variance review & PDF disbursements", C_EMERALD),
        ("IT_ADMIN / IT_SUPPORT", "Asset registry, hardware allocation/return & exit recovery validation", C_AMBER),
        ("EMPLOYEE", "Isolated self-service profile, personal payslips, assigned assets & skills", C_SLATE_SOFT),
    ]
    for ri, (rname, rdesc, rcol) in enumerate(roles):
        ry = 1.32 + ri * 0.72
        add_card(s13, 6.88, ry, 5.90, 0.62, fill_rgb=C_MIDNIGHT, alpha_pct=88, border_rgb=rcol, border_width=1.2, name="ANIM_07_FLY_R")
        add_text(s13, 7.04, ry + 0.06, 2.55, 0.24, rname, size=10.5, color=rcol, bold=True, name="ANIM_07_FADE")
        add_text(s13, 7.04, ry + 0.31, 5.58, 0.26, rdesc, size=9.5, color=C_WHITE, name="ANIM_07_FADE")

    p_comp = s13.shapes.add_picture(f_comp, Inches(6.88), Inches(4.96), Inches(5.90), Inches(1.94))
    p_comp.name = "ANIM_08_RISE"

    set_notes(s13, "Details actual Spring Security controls, 8-role RBAC structure, and shows live Compliance Center verification of the SHA-256 audit chain.")

    # =========================================================================
    # SLIDE 14: DATABASE DESIGN (EDITABLE ER DIAGRAM)
    # =========================================================================
    s14 = prs.slides.add_slide(blank)
    set_gradient_bg(s14, C_LIGHT, RGBColor(0xF8, 0xFA, 0xFC), 270)
    add_header(s14, "Normalized Persistence", "Organized Data. Reliable Operations.", 14, dark=False, anim_step="01")

    add_card(s14, 6.65, 0.30, 6.12, 0.46, fill_rgb=C_MIDNIGHT, alpha_pct=100, border_rgb=C_ELECTRIC, border_width=1.0, shadow=False, name="ANIM_02_FADE")
    add_text(s14, 6.72, 0.32, 5.98, 0.42, "Actual Flyway Schema: 42 Normalized Tables (V1–V3 | MySQL 8 & Oracle Target)", size=9.5, color=C_CYAN, bold=True, align=PP_ALIGN.CENTER, valign=MSO_ANCHOR.MIDDLE, name="ANIM_02_FADE")

    def add_er_box(left, top, w, h, tname, fields, hdr_col, anim_st):
        add_card(s14, left, top, w, h, fill_rgb=C_WHITE, alpha_pct=100, border_rgb=hdr_col, border_width=1.4, name=f"ANIM_{anim_st}_ZOOM")
        add_card(s14, left, top, w, 0.32, fill_rgb=hdr_col, alpha_pct=100, border_rgb=None, rounded=False, shadow=False, name=f"ANIM_{anim_st}_WIPE_R")
        add_text(s14, left + 0.08, top + 0.04, w - 0.16, 0.24, tname, size=10.5, color=C_WHITE, bold=True, name=f"ANIM_{anim_st}_FADE")
        add_text(s14, left + 0.08, top + 0.36, w - 0.16, h - 0.40, fields, size=9, color=C_TEXT_DARK, line_spacing=1.15, name=f"ANIM_{anim_st}_FADE")

    # Core column
    add_er_box(0.55, 1.32, 2.75, 1.25, "users  &  roles", "PK id (VARCHAR 36)\nemail (UK), password_hash\nFK user_id -> user_roles -> role_id", C_MIDNIGHT, "03")
    add_er_box(0.55, 2.78, 2.75, 1.22, "departments & designations", "PK id (VARCHAR 36)\ncode (UK), name / title\nFK department_id", C_MIDNIGHT, "03")
    add_er_box(0.55, 4.22, 2.75, 1.22, "approval_requests", "PK id (VARCHAR 36)\nrequest_type, status\ntarget_entity_id, actor", C_MIDNIGHT, "03")
    add_er_box(0.55, 5.65, 2.75, 1.25, "audit_logs & outbox", "PK id (VARCHAR 36)\nchecksum_sha256, corr_id\nidempotency_key (UK)", C_MIDNIGHT, "03")

    # Center anchor entity: employees
    add_er_box(4.15, 2.22, 3.30, 1.95, "employees  (CORE ENTITY)", "PK id (VARCHAR 36)\nemployee_code (UK), email (UK)\nFK user_id -> users(id)\nFK department_id -> departments(id)\nFK designation_id -> designations(id)\nstatus, joining_date, pan / bank", C_ELECTRIC, "02")
    add_er_box(4.15, 4.45, 3.30, 1.15, "employee_documents & transfers", "PK id (VARCHAR 36)\nFK employee_id -> employees(id)\nverification_status / change_type", C_ELECTRIC, "04")
    add_er_box(4.15, 5.80, 3.30, 1.10, "employee_exits & asset_recoveries", "PK id, FK employee_id -> employees(id)\nFK exit_id, FK asset_id -> assets(id)\nasset_clearance_status (BLOCKED/CLEARED)", C_ROSE, "04")

    # Right functional domains
    add_er_box(8.35, 1.32, 4.42, 1.65, "onboarding_records  ->  onboarding_tasks", "PK id (VARCHAR 36), status, progress_percent\nFK onboarding_id -> onboarding_records(id)\nsla_due_at, is_blocked  |  lifecycle_task_dependencies (FK task_id)", C_CYAN, "05")
    add_er_box(8.35, 3.18, 4.42, 1.78, "salary_structures  ->  payroll_runs  ->  payslips", "PK id (VARCHAR 36), BigDecimal(19,2) gross/ded/net\nFK payroll_run_id -> payroll_runs(id)\nFK employee_id -> employees(id), period (YYYY-MM)\npayroll_variance_alerts & payroll_simulations", C_EMERALD, "06")
    add_er_box(8.35, 5.16, 4.42, 1.74, "assets  ->  asset_allocations  &  depreciation", "PK id, asset_tag (UK), serial_number (UK), version\nFK allocated_employee_id -> employees(id)\nFK asset_id -> assets(id), asset_depreciation_ledger", C_VIOLET, "07")

    # Relationship connectors
    add_arrow(s14, 3.34, 2.55, 0.76, 0.22, color=C_ELECTRIC, direction="right", name="ANIM_08_WIPE_R")
    add_arrow(s14, 3.34, 3.25, 0.76, 0.22, color=C_ELECTRIC, direction="right", name="ANIM_08_WIPE_R")
    add_arrow(s14, 7.50, 2.15, 0.80, 0.22, color=C_CYAN, direction="right", name="ANIM_08_WIPE_R")
    add_arrow(s14, 7.50, 3.55, 0.80, 0.22, color=C_EMERALD, direction="right", name="ANIM_08_WIPE_R")
    add_arrow(s14, 7.50, 5.85, 0.80, 0.22, color=C_VIOLET, direction="right", name="ANIM_08_WIPE_R")

    set_notes(s14, "Clean relational ER diagram derived directly from V1–V3 Flyway SQL migrations, highlighting exact Primary Keys and Foreign Keys.")

    # =========================================================================
    # SLIDE 15: COMPLETE SYSTEM DEMONSTRATION (5-SCENE STORYBOARD)
    # =========================================================================
    s15 = prs.slides.add_slide(blank)
    set_gradient_bg(s15, C_MIDNIGHT, C_DEEP_BLUE, 290)
    add_header(s15, "End-to-End Walkthrough", "From Employee Registration to Complete Management", 15, dark=True, anim_step="01")

    scenes = [
        ("SCENE 1", "HR Registers Employee", f_emp, "Creates personnel profile, department, designation & masked PII.", C_CYAN, "02"),
        ("SCENE 2", "Onboarding & Docs", f_onb, "Candidate submits docs; HR verifies & completes 10-step checklist.", C_ELECTRIC, "03"),
        ("SCENE 3", "HR & Finance Payroll", f_pay, "Assigns salary band, simulates impact & processes BigDecimal payroll.", C_EMERALD, "04"),
        ("SCENE 4", "IT Allocates Laptop", f_assets, "IT executes row-locked MacBook checkout & tracks depreciation.", C_VIOLET, "05"),
        ("SCENE 5", "Unified Governance", f_comp, "Self-service, Control Tower readiness & verified SHA-256 audit trail.", C_AMBER, "06"),
    ]
    for sci, (stag, stitle, simg, sdesc, scol, st) in enumerate(scenes):
        sx = 0.48 + sci * 2.52
        add_card(s15, sx, 1.32, 2.26, 4.48, fill_rgb=C_DEEP_BLUE, alpha_pct=90, border_rgb=scol, border_width=1.4, name=f"ANIM_{st}_RISE")
        add_card(s15, sx + 0.14, 1.46, 1.15, 0.26, fill_rgb=scol, alpha_pct=25, border_rgb=scol, border_width=0.9, shadow=False, name=f"ANIM_{st}_FADE")
        add_text(s15, sx + 0.18, 1.48, 1.08, 0.22, stag, size=9.5, color=scol, bold=True, align=PP_ALIGN.CENTER, name=f"ANIM_{st}_FADE")
        add_text(s15, sx + 0.14, 1.80, 1.98, 0.56, stitle, size=13, color=C_WHITE, bold=True, name=f"ANIM_{st}_FADE")
        p_sc = s15.shapes.add_picture(simg, Inches(sx + 0.12), Inches(2.44), Inches(2.02), Inches(1.48))
        p_sc.name = f"ANIM_{st}_ZOOM"
        add_text(s15, sx + 0.14, 4.06, 1.98, 1.56, sdesc, size=10.5, color=C_SLATE_SOFT, line_spacing=1.22, name=f"ANIM_{st}_FADE")
        if sci < len(scenes) - 1:
            add_arrow(s15, sx + 2.28, 3.12, 0.22, 0.24, color=scol, direction="right", name=f"ANIM_{st}_WIPE_R")

    # Bottom Animated Timeline Progression Bar
    add_card(s15, 0.48, 6.08, 12.37, 0.78, fill_rgb=C_MIDNIGHT, alpha_pct=92, border_rgb=C_CYAN, border_width=1.2, name="ANIM_07_FADE")
    for bi in range(5):
        bx = 0.68 + bi * 2.42
        st_b = f"{bi + 2:02d}"
        add_card(s15, bx, 6.26, 2.25, 0.18, fill_rgb=C_CYAN if bi < 4 else C_EMERALD, alpha_pct=100, border_rgb=None, shadow=False, name=f"ANIM_{st_b}_WIPE_R")
        add_text(s15, bx, 6.48, 2.25, 0.28, f"Stage {bi + 1}: {(bi + 1) * 20}% Complete", size=9.5, color=C_WHITE, bold=True, align=PP_ALIGN.CENTER, name=f"ANIM_{st_b}_FADE")

    set_notes(s15, "Flagship end-to-end 5-scene demonstration showing actual captured screens stitched into one progressive lifecycle journey.")

    # =========================================================================
    # SLIDE 16: CONCLUSION AND FUTURE SCOPE
    # =========================================================================
    s16 = prs.slides.add_slide(blank)
    set_gradient_bg(s16, C_MIDNIGHT, C_DEEP_BLUE)
    bg16 = s16.shapes.add_picture(prepare_photo("photo_10.jpg", darken_alpha=158), Inches(0), Inches(0), Inches(13.333), Inches(7.5))
    bg16.name = "ANIM_01_FADE"
    add_header(s16, "Outcomes & Roadmap", "The Future of Connected Employee Management", 16, dark=True, anim_step="02")

    # Left: Actual Project Outcomes + Verified Checks
    add_card(s16, 0.55, 1.32, 5.95, 3.92, fill_rgb=C_MIDNIGHT, alpha_pct=88, border_rgb=C_EMERALD, border_width=1.4, name="ANIM_03_FLY_L")
    add_text(s16, 0.78, 1.48, 5.45, 0.36, "Verified Project Outcomes", size=16.5, color=C_EMERALD, bold=True, name="ANIM_03_FADE")
    add_bullets(s16, 0.78, 1.94, 5.45, 2.55, [
        ("Centralized Workforce Management", "Employees, documents, transfers & asset-gated exits."),
        ("Organized Onboarding & Control Tower", "10-step workflows, dependencies & readiness scoring."),
        ("Efficient Decimal-Safe Payroll", "Structures, runs, variance alerts & OpenPDF payslips."),
        ("Row-Locked IT Asset Governance", "Allocation, maintenance & depreciation book value."),
        ("Approval Coordination & Security", "8-role RBAC, JWT cookies & SHA-256 chained audits."),
    ], size=11, color=C_WHITE, space_after=5, name="ANIM_03_FADE")
    add_card(s16, 0.78, 4.58, 5.45, 0.48, fill_rgb=C_EMERALD, alpha_pct=22, border_rgb=C_EMERALD, border_width=0.9, shadow=False, name="ANIM_04_ZOOM")
    add_text(s16, 0.88, 4.68, 5.25, 0.28, "Automated Tests Passing: 33 Backend JUnit  •  35 Vitest UI  •  8 Chrome E2E", size=10, color=C_WHITE, bold=True, align=PP_ALIGN.CENTER, name="ANIM_04_FADE")

    # Right: Future Scope (Clearly Labelled Proposed / Conceptual)
    add_card(s16, 6.82, 1.32, 5.96, 3.92, fill_rgb=C_MIDNIGHT, alpha_pct=88, border_rgb=C_CYAN, border_width=1.4, name="ANIM_05_FLY_R")
    add_text(s16, 7.05, 1.48, 5.50, 0.36, "Future Scope  (Planned Enhancements)", size=16.5, color=C_CYAN, bold=True, name="ANIM_05_FADE")
    add_bullets(s16, 7.05, 1.94, 5.50, 2.55, [
        ("Executive BI Analytics", "Predictive attrition & department budget forecasting."),
        ("Mobile Companion App", "iOS/Android push approvals & payslip quick view."),
        ("Real-Time Event Streaming", "WebSocket alerts & SMTP/Slack notification connectors."),
        ("Managed Cloud Deployment", "Production Oracle Cloud (OCI) Kubernetes & CI/CD rollout."),
        ("Live Oracle Forms Runtime", "Compile .fmb/.mmb to .fmx on provisioned Oracle DB + WebLogic."),
    ], size=11, color=C_SLATE_SOFT, space_after=5, name="ANIM_05_FADE")
    add_card(s16, 7.05, 4.58, 5.50, 0.48, fill_rgb=C_CYAN, alpha_pct=18, border_rgb=C_CYAN, border_width=0.9, shadow=False, name="ANIM_06_ZOOM")
    add_text(s16, 7.15, 4.68, 5.30, 0.28, "Oracle 14c Binary .olb/.mmb/.fmb Artifacts Ready (Live DB Runtime Pending)", size=10, color=C_CYAN, bold=True, align=PP_ALIGN.CENTER, name="ANIM_06_FADE")

    # Bottom Hero Finale Banner
    add_card(s16, 0.55, 5.48, 12.23, 1.44, fill_rgb=C_DEEP_BLUE, alpha_pct=94, border_rgb=C_CYAN, border_width=1.8, name="ANIM_07_ZOOM")
    add_text(s16, 0.80, 5.64, 11.73, 0.50, "EMPLOYEE ONBOARDING, PAYROLL & IT ASSET ALLOCATION SYSTEM (HCM)", size=20, color=C_WHITE, bold=True, align=PP_ALIGN.CENTER, font_name=FONT_HEAD, name="ANIM_08_FADE")
    add_text(s16, 0.80, 6.18, 11.73, 0.42, "One Platform. Connected Departments. Smarter Employee Management.", size=15.5, color=C_CYAN, bold=True, italic=True, align=PP_ALIGN.CENTER, name="ANIM_09_RISE")

    set_notes(s16, "Summarizes implemented capabilities with exact verified test counts and clearly distinguishes proposed future enhancements.")

    prs.save(OUT_PPTX)
    print(f"SAVED_BASE_PPTX={OUT_PPTX} Slides={len(prs.slides)}")


if __name__ == "__main__":
    build_deck()
