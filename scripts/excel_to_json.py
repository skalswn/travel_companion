"""
Convert the trip Excel into the bundled assets/itinerary.json.

The app is offline-first: this JSON ships inside the APK so the timeline works
with no network and no setup. Re-run this whenever the source Excel changes, or
use the in-app "엑셀 가져오기" button to re-import on-device.

Usage:
    python scripts/excel_to_json.py
"""
import json
import os
import openpyxl

HERE = os.path.dirname(os.path.abspath(__file__))
EXCEL = os.path.join(
    HERE, "..", "..", "docs", "01.TravelApp",
    "다카마쓰_여행_대중교통확정_가독성개선.xlsx",
)
OUT = os.path.join(HERE, "..", "app", "src", "main", "assets", "itinerary.json")


def s(v):
    return "" if v is None else str(v).strip()


def to_int(v):
    if v is None or s(v) == "":
        return None
    try:
        return int(float(v))
    except (TypeError, ValueError):
        return None


def main():
    wb = openpyxl.load_workbook(EXCEL, data_only=True)
    sheet = wb.active

    items = []
    current_date = ""
    # Row 1 is a title banner, row 2 is the header; data starts at row 3.
    for r in range(3, sheet.max_row + 1):
        row = [sheet.cell(row=r, column=c).value for c in range(1, 9)]
        date, start, end, title, amount, cat, memo, remark = (
            s(row[0]), s(row[1]), s(row[2]), s(row[3]),
            row[4], s(row[5]), s(row[6]), s(row[7]),
        )
        if date:
            current_date = date
        if not title and not start:
            continue
        items.append({
            "id": len(items) + 1,
            "date": current_date,
            "startTime": start,
            "endTime": end,
            "title": title,
            "amountJpy": to_int(amount),
            "category": cat,
            "memo": memo,
            "remark": remark,
        })

    doc = {
        "title": "다카마쓰 여행",
        "generatedFrom": os.path.basename(EXCEL),
        "items": items,
    }
    with open(OUT, "w", encoding="utf-8") as f:
        json.dump(doc, f, ensure_ascii=False, indent=2)
    print(f"Wrote {len(items)} items to {os.path.relpath(OUT)}")


if __name__ == "__main__":
    main()
