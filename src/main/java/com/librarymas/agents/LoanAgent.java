package com.librarymas.agents;
import com.librarymas.Db; import jade.lang.acl.ACLMessage; import java.time.LocalDate;

public class LoanAgent extends ServiceAgent {
    public LoanAgent(Db db) { super(db); }
    @Override protected void serve(ACLMessage m, String action, String[] a) throws Exception {
        switch (action) {
            case "list" -> done(m, db.query("""
                SELECT l.id,m.name,b.title,borrowed,due,returned,
                 max(0,cast(julianday(ifnull(returned,date('now','localtime')))-julianday(due) AS INTEGER)) AS late,
                 CASE WHEN returned IS NULL THEN max(0,julianday(date('now','localtime'))-julianday(due))*(SELECT value FROM settings WHERE key='fine_per_day') ELSE fine END,CASE WHEN returned IS NOT NULL THEN 'Returned' WHEN due<date('now','localtime') THEN 'Overdue' ELSE 'Active' END
                FROM loans l JOIN members m ON m.id=member_id JOIN books b ON b.id=book_id
                WHERE m.name||' '||b.title LIKE ? ORDER BY returned IS NOT NULL,l.id DESC""", "%" + a[1] + "%"));
            // LoanAgent -> MemberAgent -> BookAgent -> NotificationAgent
            case "borrow" -> ask("member", x -> ask("book", y -> borrow(m, a[1], a[2]), e -> refuse(m, e), "available", a[2]), e -> refuse(m, e), "eligible", a[1]);
            case "return" -> giveBack(m, a[1]);
            case "history" -> done(m, db.query("SELECT b.title,borrowed,due,ifnull(returned,'-'),fine FROM loans l JOIN books b ON b.id=book_id WHERE member_id=? ORDER BY l.id DESC", a[1]));
            case "top" -> done(m, db.query("SELECT b.title,count(*) FROM loans l JOIN books b ON b.id=book_id GROUP BY b.id ORDER BY 2 DESC LIMIT 5"));
            case "renew" -> {
                // One renewal only, never when overdue or when others are waiting.
                int n = db.update("""
                  UPDATE loans SET due=date(due,'+'||(SELECT cast(value AS INTEGER) FROM settings WHERE key='loan_days')||' days')
                  WHERE id=? AND returned IS NULL AND due>=date('now','localtime')
                  AND julianday(due)-julianday(borrowed)<=(SELECT value FROM settings WHERE key='loan_days')
                  AND NOT EXISTS(SELECT 1 FROM reservations r WHERE r.book_id=loans.book_id AND status='WAITING')""", a[1]);
                if (n == 1) done(m, "Loan renewed"); else refuse(m, "Cannot renew: returned, overdue, already renewed or reserved by others"); }
            case "stats" -> done(m, db.query("""
                SELECT (SELECT count(*) FROM books),(SELECT ifnull(sum(available),0) FROM books),(SELECT ifnull(sum(total-available),0) FROM books),
                (SELECT count(*) FROM members),(SELECT count(*) FROM loans WHERE returned IS NULL),
                (SELECT count(*) FROM loans WHERE returned IS NULL AND due<date('now','localtime'))"""));
            case "settings" -> done(m, db.query("SELECT key,value FROM settings"));
            case "set" -> {
                double v = Double.parseDouble(a[2]);
                if (v < 0 || (!a[1].equals("fine_per_day") && (v < 1 || v != Math.floor(v)))) throw new IllegalArgumentException("Invalid value");
                db.update("UPDATE settings SET value=? WHERE key=?", v, a[1]); done(m, "Saved"); }
            default -> super.serve(m, action, a);
        }
    }
    private void borrow(ACLMessage m, String member, String book) {
        try {
            db.tx(() -> {
                // Waiting members have priority over anyone behind them in the queue.
                double ahead = db.number("SELECT count(*) FROM reservations WHERE book_id=? AND status='WAITING' AND id<ifnull((SELECT id FROM reservations WHERE book_id=? AND member_id=? AND status='WAITING'),9e18)", book, book, member);
                if (db.number("SELECT available FROM books WHERE id=?", book) <= ahead) throw new Exception("No copy free: held for the reservation queue");
                if (db.number("SELECT active FROM members WHERE id=?", member) != 1
                    || db.number("SELECT count(*) FROM loans WHERE member_id=? AND returned IS NULL", member) >= db.number("SELECT value FROM settings WHERE key='max_loans'")) throw new Exception("Member not eligible");
                int days = (int) db.number("SELECT value FROM settings WHERE key='loan_days'");
                db.update("INSERT INTO loans(member_id,book_id,borrowed,due) VALUES(?,?,?,?)", member, book, LocalDate.now().toString(), LocalDate.now().plusDays(days).toString());
                db.update("UPDATE books SET available=available-1 WHERE id=?", book);
                db.update("UPDATE reservations SET status='FULFILLED' WHERE member_id=? AND book_id=? AND status='WAITING'", member, book);
                return null;
            });
            ask("notification", x -> done(m, "Book borrowed"), e -> done(m, "Book borrowed (notification failed)"), "send", member, "Borrowing confirmed for book #" + book);
        } catch (Exception e) { refuse(m, e.getMessage()); }
    }
    private void giveBack(ACLMessage m, String loan) throws Exception {
        String book = db.tx(() -> {
            var r = db.query("SELECT book_id FROM loans WHERE id=? AND returned IS NULL", loan);
            if (r.isEmpty()) throw new Exception("Loan not found or already returned");
            db.update("UPDATE loans SET returned=date('now','localtime'),fine=max(0,julianday(date('now','localtime'))-julianday(due))*(SELECT value FROM settings WHERE key='fine_per_day') WHERE id=?", loan);
            db.update("UPDATE books SET available=available+1 WHERE id=?", r.get(0)[0]);
            return r.get(0)[0].toString();
        });
        ask("reservation", x -> done(m, "Book returned"), e -> done(m, "Book returned (queue not notified)"), "available", book);
    }
}
