package it.unibo.exchange;

import it.unibo.adv.AdvRepository;
import it.unibo.chat.ChatEvents;
import it.unibo.chat.ChatMessageRepository;
import it.unibo.database.DatabaseTransactionRunner;
import it.unibo.profile.UserRepository;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Invalida ogni minuto le richieste in attesa la cui lezione è iniziata, con
 * {@link ExchangeRequestManager#invalidateStartedLessons()}.
 * <p>Si avvia con l'applicazione web e si ferma con essa.</p>
 */
public class StartedLessonsListener implements ServletContextListener {
    private static final long PERIOD_MINUTES = 1;
    private ScheduledExecutorService scheduler;

    /**
     * Avvia un {@link ScheduledExecutorService} a un thread che invalida le richieste con la lezione iniziata, subito e
     * poi ogni minuto.
     * @implNote Il manager è costruito come in {@link ExchangeRequestServiceImpl}. Le eccezioni di ogni esecuzione
     * vanno nel log del {@link ServletContext}: se uscissero, lo scheduler non pianificherebbe più le esecuzioni.
     */
    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();
        AdvRepository adverts = new AdvRepository();
        ExchangeRequestManager manager = new ExchangeRequestManager(new ExchangeRequestRepository(), adverts, adverts, new UserRepository(), new ChatMessageRepository(), new DatabaseTransactionRunner(), ChatEvents.INSTANCE);

        scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.scheduleAtFixedRate(() -> {
            try {
                manager.invalidateStartedLessons();
            } catch (Exception e) {
                context.log("Invalidazione delle richieste con la lezione iniziata non riuscita", e);
            }
        }, 0, PERIOD_MINUTES, TimeUnit.MINUTES);
    }

    /** Ferma lo scheduler con {@link ScheduledExecutorService#shutdownNow()}. */
    @Override
    public void contextDestroyed(ServletContextEvent event) {
        scheduler.shutdownNow();
    }
}
