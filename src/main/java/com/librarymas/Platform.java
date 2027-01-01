package com.librarymas;
import com.librarymas.agents.*;
import jade.core.*; import jade.core.Runtime; import jade.wrapper.*;
import java.io.Serializable; import java.nio.file.Path; import java.util.concurrent.CompletableFuture;

/** Owns the single JADE runtime, main container and six agents. */
public class Platform implements AutoCloseable {
    private final ContainerController container;
    private final AgentController coordinator;

    public Platform(Path dbFile) throws Exception {
        Db db = new Db(dbFile);
        Profile p = new ProfileImpl();
        p.setParameter(Profile.LOCAL_HOST, "127.0.0.1");
        p.setParameter(Profile.LOCAL_PORT, "12099");
        p.setParameter("nomtp", "true");
        Runtime.instance().setCloseVM(false);
        container = Runtime.instance().createMainContainer(p);
        if (container == null) throw new IllegalStateException("JADE could not start. Is port 12099 in use?");
        start("book", new BookAgent(db));
        start("member", new MemberAgent(db));
        start("notification", new NotificationAgent(db));
        start("reservation", new ReservationAgent(db));
        start("loan", new LoanAgent(db));
        var hub = new CoordinatorAgent(db);
        coordinator = start("coordinator", hub);
        if (!hub.ready.await(10, java.util.concurrent.TimeUnit.SECONDS)) throw new IllegalStateException("Agents did not start");
    }
    private AgentController start(String name, ServiceAgent a) throws Exception {
        AgentController c = container.acceptNewAgent(name, a); c.start(); return c;
    }
    public CompletableFuture<Serializable> call(String agent, String... args) {
        var f = new CompletableFuture<Serializable>();
        try { coordinator.putO2AObject(new CoordinatorAgent.Call(agent, args, f), AgentController.ASYNC); }
        catch (Exception e) { f.completeExceptionally(e); }
        return f;
    }
    @Override public void close() {
        try { container.kill(); } catch (Exception e) { e.printStackTrace(); }
        Runtime.instance().shutDown();
    }
}
