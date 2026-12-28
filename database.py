# database.py
import sqlite3
import datetime

DB_NAME = "alitickets.db"

def get_conn():
    conn = sqlite3.connect(DB_NAME)
    conn.row_factory = sqlite3.Row
    return conn

def init_db():
    conn = get_conn()
    c = conn.cursor()

    # Reviews
    c.execute("""
        CREATE TABLE IF NOT EXISTS reviews (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL,
            text TEXT NOT NULL,
            rating INTEGER DEFAULT 5,
            created_at TEXT DEFAULT CURRENT_TIMESTAMP
        )
    """)

    # Admins (max 5 enforced in code)
    c.execute("""
        CREATE TABLE IF NOT EXISTS admins (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT NOT NULL UNIQUE,
            created_at TEXT DEFAULT CURRENT_TIMESTAMP
        )
    """)

    # Bookings
    c.execute("""
        CREATE TABLE IF NOT EXISTS bookings (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            full_name TEXT NOT NULL,
            email TEXT NOT NULL,
            event_name TEXT NOT NULL,
            ticket_count INTEGER NOT NULL,
            phone TEXT NOT NULL,
            total_amount REAL NOT NULL,
            discount_amount REAL NOT NULL,
            final_amount REAL NOT NULL,
            status TEXT DEFAULT 'pending',
            mpesa_receipt TEXT,
            created_at TEXT DEFAULT CURRENT_TIMESTAMP
        )
    """)

    # Settings (till, paybill, contacts — editable by admin)
    c.execute("""
        CREATE TABLE IF NOT EXISTS settings (
            key TEXT PRIMARY KEY,
            value TEXT NOT NULL
        )
    """)

    # Seed default settings
    defaults = {
        "till_number": "328413",
        "paybill": "522522",
        "account_number": "ALI-TICKETS",
        "account_name": "Ali Tickets Ltd",
        "mpesa_prompt_number": "+254 726 053 404",
        "discount_credit_number": "+254 717 656 627",
        "discount_percent": "20",
        "site_name": "Ali Tickets",
        "contact_phone": "+254 726 053 404",
        "contact_email": "info@alitickets.com",
    }
    for k, v in defaults.items():
        c.execute("INSERT OR IGNORE INTO settings (key, value) VALUES (?, ?)", (k, v))

    conn.commit()
    conn.close()
    print("✅ Database initialized:", DB_NAME)


# ---------- REVIEWS ----------
def add_review(name, text, rating=5):
    conn = get_conn()
    conn.execute(
        "INSERT INTO reviews (name, text, rating) VALUES (?, ?, ?)",
        (name, text, rating)
    )
    conn.commit()
    conn.close()

def get_reviews(limit=50):
    conn = get_conn()
    rows = conn.execute(
        "SELECT name, text, rating, created_at FROM reviews ORDER BY id DESC LIMIT ?",
        (limit,)
    ).fetchall()
    conn.close()
    return [dict(r) for r in rows]


# ---------- ADMINS (max 5) ----------
MAX_ADMINS = 5

def add_admin(name):
    conn = get_conn()
    count = conn.execute("SELECT COUNT(*) FROM admins").fetchone()[0]
    if count >= MAX_ADMINS:
        conn.close()
        return False, "Maximum 5 admins allowed"
    try:
        conn.execute("INSERT INTO admins (name) VALUES (?)", (name,))
        conn.commit()
        conn.close()
        return True, "Admin added"
    except sqlite3.IntegrityError:
        conn.close()
        return False, "Admin already exists"

def get_admins():
    conn = get_conn()
    rows = conn.execute("SELECT name, created_at FROM admins ORDER BY id").fetchall()
    conn.close()
    return [dict(r) for r in rows]

def delete_admin(name):
    conn = get_conn()
    conn.execute("DELETE FROM admins WHERE name = ?", (name,))
    conn.commit()
    conn.close()


# ---------- BOOKINGS ----------
def create_booking(full_name, email, event_name, ticket_count, phone,
                   total_amount, discount_amount, final_amount):
    conn = get_conn()
    cur = conn.execute("""
        INSERT INTO bookings
        (full_name, email, event_name, ticket_count, phone,
         total_amount, discount_amount, final_amount)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?)
    """, (full_name, email, event_name, ticket_count, phone,
          total_amount, discount_amount, final_amount))
    booking_id = cur.lastrowid
    conn.commit()
    conn.close()
    return booking_id

def update_booking_status(booking_id, status, receipt=None):
    conn = get_conn()
    conn.execute(
        "UPDATE bookings SET status = ?, mpesa_receipt = ? WHERE id = ?",
        (status, receipt, booking_id)
    )
    conn.commit()
    conn.close()

def get_bookings():
    conn = get_conn()
    rows = conn.execute("SELECT * FROM bookings ORDER BY id DESC").fetchall()
    conn.close()
    return [dict(r) for r in rows]


# ---------- SETTINGS ----------
def get_setting(key):
    conn = get_conn()
    row = conn.execute("SELECT value FROM settings WHERE key = ?", (key,)).fetchone()
    conn.close()
    return row["value"] if row else None

def get_all_settings():
    conn = get_conn()
    rows = conn.execute("SELECT key, value FROM settings").fetchall()
    conn.close()
    return {r["key"]: r["value"] for r in rows}

def update_setting(key, value):
    conn = get_conn()
    conn.execute(
        "INSERT INTO settings (key, value) VALUES (?, ?) "
        "ON CONFLICT(key) DO UPDATE SET value = excluded.value",
        (key, value)
    )
    conn.commit()
    conn.close()


if __name__ == "__main__":
    init_db()
    # Quick test
    add_review("Test User", "Great service!", 5)
    print("Reviews:", get_reviews())
    print("Admins:", get_admins())
    ok, msg = add_admin("Admin One")
    print("Add admin:", ok, msg)
    print("Settings:", get_all_settings())