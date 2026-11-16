from collections.abc import Generator

from psycopg import connect
from psycopg.rows import dict_row

from app.core.config import settings


def normalize_database_url(url: str) -> str:
    return url.replace("postgresql+psycopg://", "postgresql://", 1)


def get_db() -> Generator:
    connection = connect(normalize_database_url(settings.database_url), row_factory=dict_row)
    try:
        yield connection
    finally:
        connection.close()
