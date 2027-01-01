package com.librarymas.agents;
import com.librarymas.Db; import jade.lang.acl.ACLMessage;

public class BookAgent extends ServiceAgent {
    public BookAgent(Db db) { super(db); }
    @Override protected void serve(ACLMessage m, String action, String[] a) throws Exception {
        switch (action) {
            case "list" -> done(m, db.query("SELECT id,isbn,title,author,category,publisher,year,total,available,CASE WHEN available>0 THEN 'Available' ELSE 'Unavailable' END FROM books WHERE title||' '||author||' '||isbn||' '||ifnull(category,'') LIKE ? ORDER BY id", "%" + a[1] + "%"));
            case "add" -> { check(a, 1);
                db.update("INSERT INTO books(isbn,title,author,category,publisher,year,total,available) VALUES(?,?,?,?,?,?,?,?)", a[1],a[2],a[3],a[4],a[5],Integer.parseInt(a[6]),Integer.parseInt(a[7]),Integer.parseInt(a[7]));
                done(m, "Book added"); }
            case "update" -> { check(a, 2); int total = Integer.parseInt(a[8]);
                db.update("UPDATE books SET isbn=?,title=?,author=?,category=?,publisher=?,year=?,available=available+(?-total),total=? WHERE id=?", a[2],a[3],a[4],a[5],a[6],Integer.parseInt(a[7]),total,total,a[1]);
                done(m, "Book updated"); }
            case "delete" -> {
                if (db.number("SELECT (SELECT count(*) FROM loans WHERE book_id=?)+(SELECT count(*) FROM reservations WHERE book_id=?)", a[1], a[1]) > 0) refuse(m, "Book has loan or reservation history");
                else { db.update("DELETE FROM books WHERE id=?", a[1]); done(m, "Book deleted"); } }
            case "available" -> {
                if (db.number("SELECT available FROM books WHERE id=?", a[1]) > 0) done(m, "yes");
                else refuse(m, "No copy available"); }
            default -> super.serve(m, action, a);
        }
    }
    private void check(String[] a, int i) {
        if (a[i].isBlank() || a[i+1].isBlank() || a[i+2].isBlank()) throw new IllegalArgumentException("ISBN, title and author are required");
    }
}
