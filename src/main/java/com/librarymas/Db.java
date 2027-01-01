package com.librarymas;
import java.sql.*; import java.nio.file.*; import java.util.*;

public class Db {
    private final Connection c;
    public interface Work<T> { T run() throws Exception; }

    public Db(Path file) throws Exception {
        Files.createDirectories(file.toAbsolutePath().getParent());
        c = DriverManager.getConnection("jdbc:sqlite:" + file);
        update("PRAGMA foreign_keys=ON");
        boolean first = query("SELECT name FROM sqlite_master WHERE name='books'").isEmpty();
        tx(() -> {
            for (String s : """
              CREATE TABLE IF NOT EXISTS books(id INTEGER PRIMARY KEY,isbn TEXT NOT NULL UNIQUE,title TEXT NOT NULL,author TEXT NOT NULL,category TEXT,publisher TEXT,year INTEGER,total INTEGER NOT NULL CHECK(total>=0),available INTEGER NOT NULL CHECK(available>=0 AND available<=total));
              CREATE TABLE IF NOT EXISTS members(id INTEGER PRIMARY KEY,name TEXT NOT NULL,email TEXT NOT NULL UNIQUE,phone TEXT,registered TEXT DEFAULT (date('now','localtime')),active INTEGER NOT NULL DEFAULT 1);
              CREATE TABLE IF NOT EXISTS loans(id INTEGER PRIMARY KEY,member_id INTEGER NOT NULL REFERENCES members,book_id INTEGER NOT NULL REFERENCES books,borrowed TEXT NOT NULL,due TEXT NOT NULL,returned TEXT,fine REAL DEFAULT 0);
              CREATE UNIQUE INDEX IF NOT EXISTS one_loan ON loans(member_id,book_id) WHERE returned IS NULL;
              CREATE TABLE IF NOT EXISTS reservations(id INTEGER PRIMARY KEY,member_id INTEGER NOT NULL REFERENCES members,book_id INTEGER NOT NULL REFERENCES books,created TEXT DEFAULT (datetime('now','localtime')),status TEXT NOT NULL DEFAULT 'WAITING');
              CREATE UNIQUE INDEX IF NOT EXISTS one_res ON reservations(member_id,book_id) WHERE status='WAITING';
              CREATE TABLE IF NOT EXISTS notifications(id INTEGER PRIMARY KEY,member_id INTEGER NOT NULL REFERENCES members,message TEXT NOT NULL,created TEXT DEFAULT (datetime('now','localtime')));
              CREATE TABLE IF NOT EXISTS settings(key TEXT PRIMARY KEY,value REAL NOT NULL);
              INSERT OR IGNORE INTO settings VALUES('loan_days',14),('fine_per_day',0.5),('max_loans',3)
              """.split(";")) update(s);
            if (first) {
                update("INSERT INTO books(isbn,title,author,category,publisher,year,total,available) VALUES('9780132350884','Clean Code','Robert C. Martin','Software','Prentice Hall',2008,3,3),('9780201633610','Design Patterns','Gamma et al.','Software','Addison-Wesley',1994,1,1)");
                update("INSERT INTO members(name,email,phone) VALUES('Amina Example','amina@example.com','0550000001'),('Karim Example','karim@example.com','0550000002')");
            }
            return null;
        });
    }
    private PreparedStatement prep(String sql, Object... p) throws SQLException {
        PreparedStatement s = c.prepareStatement(sql);
        for (int i = 0; i < p.length; i++) s.setObject(i + 1, p[i]);
        return s;
    }
    public synchronized int update(String sql, Object... p) throws SQLException {
        try (var s = prep(sql, p)) { s.execute(); return s.getUpdateCount(); }
    }
    public synchronized ArrayList<Object[]> query(String sql, Object... p) throws SQLException {
        try (var s = prep(sql, p); var r = s.executeQuery()) {
            var out = new ArrayList<Object[]>();
            int n = r.getMetaData().getColumnCount();
            while (r.next()) { var row = new Object[n]; for (int i = 0; i < n; i++) row[i] = r.getObject(i + 1); out.add(row); }
            return out;
        }
    }
    public double number(String sql, Object... p) throws SQLException {
        var r = query(sql, p); return r.isEmpty() ? 0 : ((Number) r.get(0)[0]).doubleValue();
    }
    public synchronized <T> T tx(Work<T> w) throws Exception {
        c.setAutoCommit(false);
        try { T t = w.run(); c.commit(); return t; }
        catch (Exception e) { c.rollback(); throw e; }
        finally { c.setAutoCommit(true); }
    }
}
