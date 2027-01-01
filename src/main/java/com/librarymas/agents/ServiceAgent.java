package com.librarymas.agents;
import com.librarymas.Db;
import jade.core.*; import jade.core.behaviours.*;
import jade.lang.acl.*; import jade.proto.AchieveREInitiator;
import jade.domain.FIPANames;
import java.io.Serializable; import java.util.*; import java.util.function.Consumer;

/** Base agent: serves FIPA-Request messages and sends them without blocking the agent thread. */
public abstract class ServiceAgent extends Agent {
    /** Recent ACL traffic, shown on the Agents page. */
    public static final java.util.concurrent.ConcurrentLinkedDeque<Object[]> TRAFFIC = new java.util.concurrent.ConcurrentLinkedDeque<>();
    private static void trace(String from, String to, String type, String text) {
        TRAFFIC.addFirst(new Object[]{java.time.LocalTime.now().withNano(0).toString(), from, to, type, text});
        while (TRAFFIC.size() > 200) TRAFFIC.pollLast();
    }
    protected final Db db;
    protected ServiceAgent(Db db) { this.db = db; }

    @Override protected void setup() {
        addBehaviour(new CyclicBehaviour(this) {
            public void action() {
                ACLMessage m = receive(MessageTemplate.MatchPerformative(ACLMessage.REQUEST));
                if (m == null) { block(); return; }
                try { String[] a = (String[]) m.getContentObject(); serve(m, a[0], a); }
                catch (Exception e) { fail(m, e.getMessage(), ACLMessage.FAILURE); }
            }
        });
    }
    /** a[0] is the action; arguments start at a[1]. Must answer with done() or fail(). */
    protected void serve(ACLMessage req, String action, String[] a) throws Exception {
        throw new IllegalArgumentException("Unknown action " + action);
    }
    protected void done(ACLMessage req, Serializable result) {
        ACLMessage r = req.createReply();
        r.setPerformative(ACLMessage.INFORM);
        try { r.setContentObject(result); send(r); trace(getLocalName(), req.getSender().getLocalName(), "INFORM", "reply"); }
        catch (Exception e) { fail(req, e.getMessage(), ACLMessage.FAILURE); }
    }
    protected void refuse(ACLMessage req, String why) { fail(req, why, ACLMessage.REFUSE); }
    private void fail(ACLMessage req, String why, int performative) {
        ACLMessage r = req.createReply();
        r.setPerformative(performative); r.setContent(why); send(r);
        trace(getLocalName(), req.getSender().getLocalName(), ACLMessage.getPerformative(performative), why);
    }
    protected void ask(String agent, Consumer<Serializable> ok, Consumer<String> error, String... a) {
        ACLMessage m = new ACLMessage(ACLMessage.REQUEST);
        m.addReceiver(new AID(agent, AID.ISLOCALNAME));
        m.setProtocol(FIPANames.InteractionProtocol.FIPA_REQUEST);
        m.setReplyByDate(new Date(System.currentTimeMillis() + 5000));
        try { m.setContentObject(a); } catch (Exception e) { error.accept(e.getMessage()); return; }
        trace(getLocalName(), agent, "REQUEST", a[0]);
        addBehaviour(new AchieveREInitiator(this, m) {
            @Override protected void handleInform(ACLMessage r) {
                try { ok.accept(r.getContentObject()); } catch (Exception e) { error.accept(e.getMessage()); }
            }
            @Override protected void handleRefuse(ACLMessage r) { error.accept(r.getContent()); }
            @Override protected void handleFailure(ACLMessage r) { error.accept(r.getContent()); }
            @Override protected void handleAllResultNotifications(Vector v) {
                if (v.isEmpty()) error.accept("No reply from " + agent + " (timeout)");
            }
        });
    }
}
