"""SQLite Database Engine and Session Management with WAL mode."""

from contextlib import contextmanager
from typing import Generator
import logging
from sqlalchemy import create_engine, event
from sqlalchemy.engine import Engine
from sqlalchemy.orm import declarative_base, sessionmaker, Session
from app.config import settings

logger = logging.getLogger(__name__)

Base = declarative_base()


@event.listens_for(Engine, "connect")
def set_sqlite_pragma(dbapi_connection, connection_record):
    """Enable WAL mode, foreign key enforcement, and busy timeout on every connection."""
    cursor = dbapi_connection.cursor()
    try:
        cursor.execute("PRAGMA journal_mode=WAL")
        cursor.execute("PRAGMA foreign_keys=ON")
        cursor.execute("PRAGMA busy_timeout=5000")
        cursor.execute("PRAGMA synchronous=NORMAL")
    finally:
        cursor.close()


class DatabaseManager:
    """Manages SQLite engine lifecycle and scoped database sessions."""

    def __init__(self, db_url: str | None = None):
        if db_url is None:
            settings.data_dir.mkdir(parents=True, exist_ok=True)
            db_url = f"sqlite:///{settings.db_path}"
        self.db_url = db_url
        self.engine = create_engine(
            self.db_url,
            connect_args={"check_same_thread": False},
            echo=False,
        )
        self.SessionFactory = sessionmaker(
            autocommit=False,
            autoflush=False,
            expire_on_commit=False,
            bind=self.engine,
        )

    def create_all_tables(self) -> None:
        """Creates all registered database tables."""
        Base.metadata.create_all(bind=self.engine)
        logger.info("Database tables initialized successfully.")

    @contextmanager
    def get_session(self) -> Generator[Session, None, None]:
        """Provides a transactional database session scope."""
        session = self.SessionFactory()
        try:
            yield session
            session.commit()
        except Exception as e:
            session.rollback()
            logger.error("Database transaction rolled back: %s", e)
            raise
        finally:
            session.close()


db_manager = DatabaseManager()
