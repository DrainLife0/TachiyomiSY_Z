# SY-specific file
"""Adds the library described in test_data.json to an app database: seed_library.py <database> <test_data.json>"""
import json
import sqlite3
import sys

FIRST_UPLOAD = 1_735_689_600_000  # Same dates as TestSource.kt
ONE_DAY = 86_400_000

database_path, data_path = sys.argv[1:]
with open(data_path) as file:
    data = json.load(file)
sources = {source["id"]: source for source in data["sources"]}

database = sqlite3.connect(database_path)


def insert(table, **values):
    columns = ", ".join(values)
    marks = ", ".join("?" * len(values))
    return database.execute(f"INSERT INTO {table}({columns}) VALUES ({marks})", list(values.values())).lastrowid


for position, name in enumerate(data.get("categories", []), start=1):
    insert("category", id=position, name=name, **{"`order`": position}, flags=0)

for entry in data["library"]:
    source = sources[entry["source"]]
    index = entry["manga"]
    manga = source["manga"][index]
    manga_url = f"/manga/{index}"
    manga_id = insert(
        "manga",
        source_id=source["id"],
        remote_url=manga_url,
        remote_title=manga["title"],
        remote_author="Test Author",
        remote_description=f"From {source['name']}",
        remote_genre="Test",
        remote_status=1,
        remote_cover=f"https://{source['id']}.test.invalid{manga_url}/cover.png",
        remote_update_strategy=0,
        remote_memo=b"{}",
        user_favorite_at=FIRST_UPLOAD if entry.get("favorite", True) else None,
        user_notes="",
        user_reader_flags=0,
        user_chapter_flags=0,
        state_chapter_fetch_interval=0,
        state_initialized=1,
    )
    if "category" in entry:
        insert("manga_category", manga_id=manga_id, category_id=entry["category"])
    chapters = manga["chapters"]
    for number in range(1, chapters + 1):
        insert(
            "chapter",
            manga_id=manga_id,
            remote_url=f"{manga_url}/{number}",
            remote_name=f"Chapter {number}",
            remote_chapter_number=number,
            remote_date_upload=FIRST_UPLOAD + number * ONE_DAY,
            remote_order=chapters - number,
            remote_memo=b"{}",
            user_read=int(number <= entry["read"]),
            user_bookmark=0,
            user_last_page_read=0,
            state_date_fetch=FIRST_UPLOAD + number * ONE_DAY,
        )
database.commit()
database.execute("PRAGMA wal_checkpoint(TRUNCATE)")
database.close()
