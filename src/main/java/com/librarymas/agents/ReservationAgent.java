package com.librarymas.agents;
import com.librarymas.Db; import jade.lang.acl.ACLMessage;

public class ReservationAgent extends ServiceAgent {
    public ReservationAgent(Db db) { super(db); }
    @Override protected void serve(ACLMessage m, String action, String[] a) throws Exception {
        switch (action) {
            case "list" -> done(m, db.query("SELECT r.id,m.name,b.title,r.created,status FROM reservations r JOIN members m ON m.id=member_id JOIN books b ON b.id=book_id WHERE m.name||' '||b.title LIKE ? ORDER BY r.id", "%" + a[1] + "%"));
            case "byMember" -> done(m, db.query("SELECT b.title,status FROM reservations r JOIN books b ON b.id=book_id WHERE member_id=? ORDER BY r.id DESC", a[1]));
            case "add" -> {
                if (db.number("SELECT active FROM members WHERE id=?", a[1]) != 1) refuse(m, "Member is missing or inactive");
                else if (db.number("SELECT count(*) FROM books WHERE id=?", a[2]) == 0) refuse(m, "Book not found");
                else if (db.number("SELECT available-(SELECT count(*) FROM reservations WHERE book_id=books.id AND status='WAITING') FROM books WHERE id=?", a[2]) > 0) refuse(m, "A copy is free: borrow it instead");
                else if (db.number("SELECT count(*) FROM loans WHERE member_id=? AND book_id=? AND returned IS NULL", a[1], a[2]) > 0) refuse(m, "Member already has this book");
                else { db.update("INSERT INTO reservations(member_id,book_id) VALUES(?,?)", a[1], a[2]); done(m, "Reserved"); } }
            case "cancel" -> {
                var r = db.query("SELECT book_id FROM reservations WHERE id=? AND status='WAITING'", a[1]);
                if (r.isEmpty()) { refuse(m, "No waiting reservation with that ID"); return; }
                db.update("UPDATE reservations SET status='CANCELLED' WHERE id=?", a[1]);
                notifyQueue(m, r.get(0)[0].toString(), "Reservation cancelled"); }
            case "available" -> notifyQueue(m, a[1], "Queue checked");
            default -> super.serve(m, action, a);
        }
    }
    private void notifyQueue(ACLMessage m, String book, String result) throws Exception {
        var next = db.query("SELECT member_id FROM reservations WHERE book_id=? AND status='WAITING' ORDER BY id LIMIT (SELECT available FROM books WHERE id=?)", book, book);
        for (var row : next) ask("notification", x -> {}, e -> System.err.println(e), "send", row[0].toString(), "Reserved book #" + book + " is now available");
        done(m, result);
    }
}
