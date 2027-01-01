package com.librarymas.agents;
import com.librarymas.Db; import jade.lang.acl.ACLMessage;

public class MemberAgent extends ServiceAgent {
    public MemberAgent(Db db) { super(db); }
    @Override protected void serve(ACLMessage m, String action, String[] a) throws Exception {
        switch (action) {
            case "list" -> done(m, db.query("SELECT id,name,email,phone,registered,CASE active WHEN 1 THEN 'Active' ELSE 'Inactive' END FROM members WHERE name||' '||email LIKE ? ORDER BY id", "%" + a[1] + "%"));
            case "add" -> { check(a[1], a[2]); db.update("INSERT INTO members(name,email,phone) VALUES(?,?,?)", a[1], a[2], a[3]); done(m, "Member registered"); }
            case "update" -> { check(a[2], a[3]); db.update("UPDATE members SET name=?,email=?,phone=? WHERE id=?", a[2], a[3], a[4], a[1]); done(m, "Member updated"); }
            case "toggle" -> { db.update("UPDATE members SET active=1-active WHERE id=?", a[1]); done(m, "Status changed"); }
            case "eligible" -> {
                if (db.number("SELECT active FROM members WHERE id=?", a[1]) != 1) refuse(m, "Member is missing or inactive");
                else if (db.number("SELECT count(*) FROM loans WHERE member_id=? AND returned IS NULL", a[1]) >= db.number("SELECT value FROM settings WHERE key='max_loans'")) refuse(m, "Loan limit reached");
                else if (db.number("SELECT count(*) FROM loans WHERE member_id=? AND returned IS NULL AND due<date('now','localtime')", a[1]) > 0) refuse(m, "Member has overdue books");
                else done(m, "yes"); }
            default -> super.serve(m, action, a);
        }
    }
    private void check(String name, String email) {
        if (name.isBlank() || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) throw new IllegalArgumentException("A name and a valid email are required");
    }
}
