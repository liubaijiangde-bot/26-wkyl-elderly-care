# -*- coding: utf-8 -*-
from reportlab.lib.pagesizes import A4
from reportlab.lib.units import mm, cm
from reportlab.platypus import SimpleDocTemplate, Paragraph, Table, TableStyle, Spacer
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.lib import colors
from reportlab.lib.enums import TA_CENTER
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
import os

# Register Chinese font
font_path = None
for fp in [
    'C:/Windows/Fonts/simhei.ttf',
    'C:/Windows/Fonts/simsun.ttc',
    'C:/Windows/Fonts/msyh.ttc',
]:
    if os.path.exists(fp):
        font_path = fp
        break

FONT = 'Helvetica'
if font_path:
    pdfmetrics.registerFont(TTFont('CN', font_path))
    FONT = 'CN'

output_path = r"D:\cs exam\hmzz\zzyl\26-zhongzhou-elderly-care\backend\zzyl-cp423\test_health_report.pdf"
doc = SimpleDocTemplate(output_path, pagesize=A4, topMargin=2*cm, bottomMargin=2*cm)

styles = getSampleStyleSheet()
TS = lambda n, p=styles['Normal'], **kw: ParagraphStyle(n, parent=p, fontName=FONT, **kw)

title_s = TS('T', styles['Title'], fontSize=18, alignment=TA_CENTER, spaceAfter=6)
sub_s = TS('Sub', fontSize=12, alignment=TA_CENTER, textColor=colors.grey, spaceAfter=20)
h2_s = TS('H2', styles['Heading2'], fontSize=14, spaceBefore=15, spaceAfter=8,
           textColor=colors.HexColor('#1a5276'))
n_s = TS('N', fontSize=10, leading=16, spaceAfter=4)
end_s = TS('End', fontSize=10, alignment=TA_CENTER, textColor=colors.grey, spaceBefore=20)

def make_table(data, col_widths, highlight=None):
    """Create a styled table. highlight = [(row, col, color), ...]"""
    t = Table(data, colWidths=col_widths)
    style_cmds = [
        ('FONTNAME', (0,0), (-1,-1), FONT),
        ('FONTSIZE', (0,0), (-1,-1), 9),
        ('VALIGN', (0,0), (-1,-1), 'MIDDLE'),
        ('ALIGN', (1,0), (-1,-1), 'CENTER'),
        ('GRID', (0,0), (-1,-1), 0.5, colors.HexColor('#bdc3c7')),
        ('BACKGROUND', (0,0), (-1,0), colors.HexColor('#2c3e50')),
        ('TEXTCOLOR', (0,0), (-1,0), colors.white),
        ('TOPPADDING', (0,0), (-1,-1), 3),
        ('BOTTOMPADDING', (0,0), (-1,-1), 3),
        ('LEFTPADDING', (0,0), (-1,-1), 4),
        ('RIGHTPADDING', (0,0), (-1,-1), 4),
    ]
    # Alternate row colors for body
    for r in range(1, len(data)):
        if r % 2 == 0:
            style_cmds.append(('BACKGROUND', (0,r), (-1,r), colors.HexColor('#f9f9f9')))
    # Highlight cells
    if highlight:
        for row, col, color in highlight:
            style_cmds.append(('BACKGROUND', (col,row), (col,row), color))
            style_cmds.append(('TEXTCOLOR', (col,row), (col,row), colors.HexColor('#e74c3c')))
    t.setStyle(TableStyle(style_cmds))
    return t

elements = []

# Title
elements.append(Paragraph("万科养老健康管理中心", title_s))
elements.append(Paragraph("老年人体检报告", sub_s))
elements.append(Spacer(1, 8*mm))

# 1. Basic Info
elements.append(Paragraph("一、基本信息", h2_s))
basic = [
    ["姓    名", "张建国", "性    别", "男"],
    ["年    龄", "78岁", "出生日期", "1948-03-15"],
    ["身份证号", "110101194803151234", "联系电话", "13800138000"],
    ["体检日期", "2026-06-15", "体检机构", "万科第一人民医院"],
]
elements.append(make_table(basic, [3*cm, 5*cm, 3*cm, 5*cm]))
elements.append(Spacer(1, 6*mm))

# 2. Physical Exam
elements.append(Paragraph("二、体格检查", h2_s))
phys = [
    ["检查项目", "检查结果", "正常范围", "结论"],
    ["身高", "168 cm", "-", "-"],
    ["体重", "65 kg", "-", "-"],
    ["BMI", "23.0", "18.5-24.9", "正常"],
    ["体温", "36.5 ℃", "36.0-37.0", "正常"],
    ["呼吸", "18 次/分", "16-20", "正常"],
    ["脉搏", "78 次/分", "60-100", "正常"],
    ["收缩压", "152 mmHg", "90-140", "偏高"],
    ["舒张压", "95 mmHg", "60-90", "偏高"],
]
elements.append(make_table(phys, [4.5*cm, 4*cm, 4.5*cm, 3.5*cm], highlight=[(7,1,'#fadbd8'),(8,1,'#fadbd8')]))
elements.append(Spacer(1, 6*mm))

# 3. Lab Tests
elements.append(Paragraph("三、实验室检查", h2_s))
lab = [
    ["检查项目", "检查结果", "正常范围", "结论"],
    ["血常规", "", "", ""],
    ["  红细胞计数", "4.8x10^12/L", "4.0-5.5", "正常"],
    ["  血红蛋白", "135 g/L", "120-160", "正常"],
    ["  白细胞计数", "6.5x10^9/L", "4.0-10.0", "正常"],
    ["  血小板计数", "220x10^9/L", "100-300", "正常"],
    ["血脂四项", "", "", ""],
    ["  总胆固醇", "6.8 mmol/L", "3.1-5.7", "偏高"],
    ["  甘油三酯", "2.8 mmol/L", "0.56-1.7", "偏高"],
    ["  HDL-C", "0.9 mmol/L", "1.0-1.5", "偏低"],
    ["  LDL-C", "4.2 mmol/L", "0-3.4", "偏高"],
    ["血糖", "", "", ""],
    ["  空腹血糖", "7.8 mmol/L", "3.9-6.1", "偏高"],
    ["  糖化血红蛋白", "7.5%", "4.0-6.0", "偏高"],
    ["肝功能", "", "", ""],
    ["  ALT", "35 U/L", "10-40", "正常"],
    ["  AST", "42 U/L", "10-40", "略高"],
    ["肾功能", "", "", ""],
    ["  肌酐", "85 umol/L", "44-133", "正常"],
    ["  尿素氮", "6.8 mmol/L", "2.9-8.2", "正常"],
    ["  尿酸", "480 umol/L", "208-428", "偏高"],
]
# Span markers for section headers
section_rows = [1, 6, 11, 14, 17]
tl = make_table(lab, [4.5*cm, 4*cm, 4.5*cm, 3.5*cm])
# Add spans and section header backgrounds
span_style = []
for r in section_rows:
    span_style.append(('SPAN', (0,r), (-1,r)))
    span_style.append(('BACKGROUND', (0,r), (-1,r), colors.HexColor('#f0f0f0')))
# Highlight abnormal
for r in [7,8,9,10,12,13,20]:
    span_style.append(('BACKGROUND', (1,r), (1,r), colors.HexColor('#fadbd8')))
    span_style.append(('TEXTCOLOR', (1,r), (1,r), colors.HexColor('#e74c3c')))
tl.setStyle(TableStyle(span_style))
elements.append(tl)
elements.append(Spacer(1, 6*mm))

# 4. Ancillary Tests
elements.append(Paragraph("四、辅助检查", h2_s))
aux = [
    ["检查项目", "结果", "结论"],
    ["心电图", "窦性心律，偶发室性早搏", "建议定期复查"],
    ["胸部X光", "双肺纹理增多，主动脉结钙化", "建议随访"],
    ["腹部B超", "轻度脂肪肝，胆囊壁毛糙", "建议低脂饮食"],
    ["骨密度", "T值: -2.5 (骨质疏松)", "建议补充钙剂"],
    ["颈动脉超声", "内膜增厚，右侧斑块形成", "建议控制血脂"],
]
elements.append(make_table(aux, [4*cm, 6*cm, 6.5*cm]))
elements.append(Spacer(1, 6*mm))

# 5. History
elements.append(Paragraph("五、既往病史", h2_s))
hist = [
    ["疾病名称", "确诊时间", "治疗情况"],
    ["高血压", "2018年", "硝苯地平控释片 30mg/日"],
    ["2型糖尿病", "2020年", "二甲双胍 0.5g/次 每日2次"],
    ["高脂血症", "2020年", "阿托伐他汀 10mg/晚"],
    ["膝关节炎", "2019年", "疼痛时服用布洛芬"],
]
elements.append(make_table(hist, [4*cm, 3*cm, 9.5*cm]))
elements.append(Spacer(1, 6*mm))

# 6. Summary
elements.append(Paragraph("六、综合评估与建议", h2_s))
advice = """<b>主要问题：</b>高血压（控制欠佳）、2型糖尿病、高脂血症、骨质疏松<br/><br/>
<b>风险等级：</b>中高风险。合并多种慢性病，血压血糖不达标<br/><br/>
<b>治疗建议：</b><br/>
&nbsp;&nbsp;1. 心内科调整降压方案<br/>
&nbsp;&nbsp;2. 内分泌科调整降糖方案<br/>
&nbsp;&nbsp;3. 继续降脂治疗<br/>
&nbsp;&nbsp;4. 补充钙剂+维生素D<br/><br/>
<b>护理建议：</b><br/>
&nbsp;&nbsp;1. 介护型养老床位，定期监测血压血糖<br/>
&nbsp;&nbsp;2. 低盐低脂低糖饮食（每日食盐&lt;5g）<br/>
&nbsp;&nbsp;3. 每日散步30分钟<br/>
&nbsp;&nbsp;4. 每季度复查"""
elements.append(Paragraph(advice, n_s))
elements.append(Spacer(1, 6*mm))
elements.append(Paragraph("报告结束", end_s))

doc.build(elements)
print("OK:", output_path)
print("Size:", os.path.getsize(output_path) // 1024, "KB")
