# app.py
from flask import Flask, request, jsonify, send_from_directory
from flask_cors import CORS
import database as db

app = Flask(__name__, static_folder=".", static_url_path="")
CORS(app)

db.init_db()   # runs on startup


# ---------- SERVE FRONTEND ----------
@app.route("/")
def index():
    return send_from_directory(".", "index.html")


# ---------- REVIEWS ----------
@app.route("/api/reviews", methods=["GET", "POST"])
def api_reviews():
    if request.method == "POST":
        d = request.json
        if not d.get("name") or not d.get("text"):
            return jsonify({"error": "Name and text required"}), 400
        db.add_review(d["name"], d["text"], int(d.get("rating", 5)))
        return jsonify({"ok": True})
    return jsonify(db.get_reviews())


# ---------- ADMINS ----------
@app.route("/api/admins", methods=["GET", "POST", "DELETE"])
def api_admins():
    if request.method == "POST":
        name = (request.json or {}).get("name", "").strip()
        if not name:
            return jsonify({"error": "Name required"}), 400
        ok, msg = db.add_admin(name)
        return jsonify({"ok": ok, "message": msg}), (200 if ok else 400)

    if request.method == "DELETE":
        name = (request.json or {}).get("name", "").strip()
        db.delete_admin(name)
        return jsonify({"ok": True})

    return jsonify(db.get_admins())


# ---------- BOOKINGS ----------
@app.route("/api/bookings", methods=["GET", "POST"])
def api_bookings():
    if request.method == "POST":
        d = request.json
        required = ["full_name", "email", "event_name", "ticket_count", "phone"]
        if not all(d.get(f) for f in required):
            return jsonify({"error": "Missing fields"}), 400

        discount_pct = float(db.get_setting("discount_percent") or 20)
        # price comes from frontend (in real app, look up event price server-side)
        total = float(d["total_amount"])
        discount = total * (discount_pct / 100)
        final = total - discount

        booking_id = db.create_booking(
            d["full_name"], d["email"], d["event_name"],
            int(d["ticket_count"]), d["phone"],
            total, discount, final
        )
        return jsonify({
            "ok": True,
            "booking_id": booking_id,
            "discount": discount,
            "final_amount": final,
            "discount_credit_number": db.get_setting("discount_credit_number")
        })

    return jsonify(db.get_bookings())


# ---------- SETTINGS (contact updates) ----------
@app.route("/api/settings", methods=["GET", "POST"])
def api_settings():
    if request.method == "POST":
        d = request.json or {}
        for k, v in d.items():
            db.update_setting(k, str(v))
        return jsonify({"ok": True})
    return jsonify(db.get_all_settings())


if __name__ == "__main__":
    app.run(debug=True, port=5000)