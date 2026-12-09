# Diario di progetto
 
**A.A. 2025/2026 – Progetto di Ingegneria del Software**
 
Di:
 
- Enrico Miccoli
- Ozan Saka
- Lorenzo Rabitti
- Alessio Bizzarri
 
L'obiettivo di questo documento è raccontare l'organizzazione, gli obiettivi raggiunti e mancati di ogni sprint.
 
## Indice
 
- [Regole generali](#regole-generali)
- [Attività pre-sprint](#attività-pre-sprint)
- [Primo sprint](#primo-sprint)
- [Secondo sprint](#secondo-sprint)
- [Terzo sprint](#terzo-sprint)
- [Quarto sprint](#quarto-sprint)
- [Quinto sprint](#quinto-sprint)
- [Sesto sprint](#sesto-sprint)
- [Settimo sprint](#settimo-sprint)
- [Ottavo sprint](#ottavo-sprint)
- [Nono sprint](#nono-sprint)
 
---
 
## Regole generali
 
All'inizio di ogni sprint i membri del gruppo cambiavano ruolo ruotando, ad esempio:
 
| Ruolo | Primo sprint (fittizio) | Secondo sprint (fittizio) | Terzo sprint (fittizio) | Quarto sprint (fittizio) |
|-------|-------------------------|---------------------------|-------------------------|--------------------------|
| P.O.  | Bizzarri | Saka     | Miccoli  | Rabitti  |
| S.M.  | Saka     | Miccoli  | Rabitti  | Bizzarri |
| Dev1  | Miccoli  | Rabitti  | Bizzarri | Saka     |
| Dev2  | Rabitti  | Bizzarri | Saka     | Miccoli  |
 
Il quinto sprint corrisponde al primo.
 
### Ruoli
 
- **Product Owner (P.O.):** si è occupato di stendere le user stories.
- **Scrum Master (S.M.):** assisteva i developer nelle task più complesse; in momenti concitati diventava un terzo developer, oppure si è occupato di risolvere alcuni problemi legati a GWT.
- **Developer:** durante tutta la durata dello sprint si sono occupati di sviluppare le task relative alle user stories.
 
---
 
## Attività pre-sprint
 
Alessio Bizzarri si è occupato di impostare la repository seguendo le indicazioni sui lucidi, mentre Lorenzo Rabitti ha definito le regole di contribuzione.
 
---
 
## Primo sprint
 
### Ruoli
 
| P.O. | S.M. | Dev1 | Dev2 |
|------|------|------|------|
| Bizzarri | Saka | Miccoli | Rabitti |
 
Il product owner ha definito le prime cinque user stories, ovvero:
 
- Registrazione
- Accesso
- Pubblicazione annunci
- Gestione annunci
- Personalizzazione profilo
 
### Attività svolte
 
Il team di sviluppo, dopo aver elaborato le user stories, ha definito le chores e i task riguardanti le prime due user stories.
 
La user story **Registrazione** è stata suddivisa in:
 
- Contratto di `AuthService` e DTO Utente
- Validatore condiviso delle credenziali
- Hash sicuro delle password
- `UtenteRepository` su MapDB
- Logica di registrazione
- Servizio RPC di registrazione
- UI di registrazione
 
La user story **Accesso** è stata suddivisa in:
 
- Logica di login
- Sessione utente
- UI Login
- Adeguamento email
- Repository e verifica dell'utente
 
### Problematiche
 
Le problematiche maggiori non hanno riguardato la stesura del codice, ma la comprensione e la risoluzione di alcune incongruenze di GWT e Jetty. Inoltre, la definizione delle task ha richiesto una buona parte del tempo a disposizione.
 
### Fine sprint
 
Alla fine dello sprint, di dodici task definite, cinque erano state completate, mentre le restanti sono state portate allo sprint successivo. Durante questo sprint nessuna user story è stata completata. Lo sprint è servito al gruppo per allinearsi col progetto.
 
---
 
## Secondo sprint
 
### Ruoli
 
| P.O. | S.M. | Dev1 | Dev2 |
|------|------|------|------|
| Saka | Miccoli | Rabitti | Bizzarri |
 
### Obiettivo dello sprint
 
Portare a termine il lavoro iniziato e non concluso durante il primo sprint.
 
### Stato iniziale della project board
 
A inizio sprint la project board presentava ancora il lavoro rimasto dal primo.
 
### Attività svolte
 
Durante questo sprint si è completata la prima user story, ci si è concentrati sulla logica del login e per ultimo si è integrato il concetto di Sessione. Nello specifico, la logica prevede che l'utente inserisca le credenziali, il sistema le verifica e consente l'accesso o meno. La sessione permette di mantenere le informazioni dell'utente che ha effettuato l'accesso durante tutta la durata dell'utilizzo dell'applicazione.
 
Sono state svolte alcune chores, come:
 
- Adeguamento dei Javadoc
- Creazione degli artefatti
- Introduzione dei pacchetti
 
### Problematiche
 
Data la suddivisione del codice effettuata nello sprint precedente, e dopo aver notato alcune sovrapposizioni di funzionalità e alcuni errori concettuali, si è preferito fare del refactoring per rispettare i principi ISP e SRP.
 
### Fine sprint
 
Alla fine dello sprint tutte le task sono state portate a termine. Sono state definite le nuove user stories, ovvero:
 
- Pagina degli annunci
- Ordinamento degli annunci
- Ricerca e filtri
 
---
 
## Terzo sprint
 
### Ruoli
 
| P.O. | S.M. | Dev1 | Dev2 |
|------|------|------|------|
| Miccoli | Rabitti | Bizzarri | Saka |
 
### Obiettivo dello sprint
 
Definire e completare le task per due delle tre user stories rimanenti introdotte nel primo sprint.
 
### Stato iniziale della project board
 
Non è rimasto niente dallo sprint precedente.
 
### Attività svolte
 
Il team di sviluppo ha definito le task per completare le user stories Pubblicazione annunci e Personalizzazione profilo.
 
Task di **Pubblicazione annunci**:
 
- Definizione classe `Annuncio`
- Creazione del contratto di `AdvService`
- Servizio RPC di inserimento annunci
- UI pubblicazione annunci
 
Task di **Personalizzazione profilo**:
 
- UI Personalizzazione profilo
- Logica di primo accesso
- Logica di salvataggio della personalizzazione
- Adeguamento classe `Utente`
 
Tutte le task definite sono state portate a termine.
 
### Problematiche
 
Non ci sono state problematiche di rilievo.
 
---
 
## Quarto sprint
 
### Ruoli
 
Durante il quarto sprint, a causa di alcune necessità, non si è potuta rispettare la rotazione.
 
| P.O. | S.M. | Dev1 | Dev2 |
|------|------|------|------|
| Miccoli | Bizzarri | Saka | Rabitti |
 
### Obiettivo
 
Completare l'ultima user story del quintetto iniziale, definire e sviluppare le task per altre due user stories.
 
### Attività svolte
 
Il team di sviluppo, dopo una discussione, si è accorto che era necessario effettuare delle modifiche causate da un errore della user story "Annunci". Di conseguenza, la maggior parte del tempo è stata dedicata a risolvere questo imprevisto. Sono anche state prodotte delle task riguardanti la user story "Tag di competenza".
 
Task svolte:
 
- Catalogo dei tag
- Username alla registrazione
- Vista profilo utente
- Introduzione del package `adv`
- Adeguamento servizio RPC
 
### Problematiche
 
Non c'è stata nessuna problematica rilevante, tranne la scoperta dell'errore, che è poi stato risolto senza intoppi.
 
---
 
## Quinto sprint
 
### Ruoli
 
A causa di alcune necessità, anche per questo sprint non è stato possibile seguire la regola della rotazione.
 
| P.O. | S.M. | Dev1 | Dev2 |
|------|------|------|------|
| Miccoli | Bizzarri | Saka | Rabitti |
 
### Attività svolte
 
Il team di sviluppo ha lavorato sui task delle user stories "Tag di competenza" e "Accesso":
 
- **Gestione degli errori** → introduce un sistema per gestire gli errori comune a tutti i componenti.
- **Username non salvato alla registrazione** → risoluzione di un bug per cui lo username non veniva impostato dal `RegistrationManager`.
- **Adeguamento email sessione** → permette alla sessione corrente di mantenere in memoria l'identificativo dell'utente che ha effettuato l'accesso.
- **Servizio di suggerimento Tag** → espone all'utente i tag possibili.
- **Sezione di inserimento Tag** → introduce la sezione che permette all'utente di inserire i suoi tag personali, che poi verranno resi disponibili dal servizio di suggerimento.
 
### Problematiche
 
Non ci sono state problematiche rilevanti; la maggior parte del tempo è stata dedicata allo sviluppo del software.
 
---
 
## Sesto sprint
 
### Ruoli
 
| P.O. | S.M. | Dev1 | Dev2 |
|------|------|------|------|
| Saka | Bizzarri | Rabitti | Miccoli |
 
### Attività svolte
 
Durante questo sprint ci si è concentrati sulle user stories "Personalizzazione profilo" e "Pubblicazione annunci". Queste user stories, come molte altre, hanno subito un processo di adattamento che ne ha aumentato il numero di task durante la fase di sviluppo.
 
Le task sviluppate sono:
 
- Servizio RPC di modifica profilo
- Conferma di abbandono dei moduli
- Modello annuncio e validazione
- Logica di persistenza della pubblicazione
 
### Problematiche
 
In questo sprint non sono state rilevate problematiche, ogni cosa è proceduta nei tempi.
 
---
 
## Settimo sprint
 
### Ruoli
 
| P.O. | S.M. | Dev1 | Dev2 |
|------|------|------|------|
| Bizzarri | Rabitti | Miccoli | Saka |
 
### Attività svolte
 
Durante questo sprint il P.O. ha concluso le user stories ricavabili dalle specifiche del progetto. Il team di sviluppo era in ritardo con le consegne, di conseguenza lo scrum master ha iniziato a programmare per aiutare nello sviluppo.
 
Sono state effettuate le seguenti task:
 
- Schermata modifica profilo
- Profilo senza tag
- Pagina annunci dell'utente
- Componenti comuni dei moduli
- Modulo di pubblicazione
- Separazione stilistica
- Refactoring dei componenti di navigazione
- Servizio RPC degli annunci
- Calendario settimanale
- Immagine del profilo
- Vista profilo personale
 
### Problematiche
 
Nessuna problematica implementativa; il fattore di stress principale è stato quello di essere in ritardo con lo sviluppo delle task.
 
---
 
## Ottavo sprint
 
### Ruoli
 
Di comune accordo, dato che le user stories da aggiungere al backlog erano terminate e rimaneva molto lavoro da fare, ogni membro del gruppo è diventato uno sviluppatore.
 
### Attività svolte
 
Le attività sono state incentrate sulla produzione e sullo sviluppo di task, ma la modalità di lavoro è cambiata. Se prima venivano prodotte le task e ognuno se ne assegnava qualcuna, ora il singolo si occupa di produrre e sviluppare interamente le task di una user story. Si ha una user story a testa da produrre.
 
**User stories completate:**
 
- Modifica annuncio
- Rimozione annuncio
- Rimozione Tag dal profilo
- Vista profilo utente
- Richiesta di scambio
 
**Chores:**
 
- Repository e verifica dell'utente
- Rinomina del codice in inglese
 
### Problematiche
 
Nessuna problematica a livello di sviluppo. L'unica contingenza da gestire è stata il tempo rimanente: alla fine dell'ottavo sprint il lavoro da eseguire era infatti consistente.
 
---
 
## Nono sprint
 
### Ruoli
 
La decisione presa all'ottavo sprint è stata mantenuta, per questo ogni membro ha sviluppato.
 
### Attività svolte
 
Si è seguito lo stesso metodo dello sprint precedente, di conseguenza ogni membro si è assegnato una user story da completare. Questo sprint è segnato da un elevato numero di user stories e task svolte.
 
**User stories concluse:**
 
- Ordinamento degli annunci
- Menu di navigazione
- Pagina degli annunci
- Vista profilo utente
 
**Task svolte:**
 
- Implementazione e visualizzazione delle statistiche e recensioni
- Pagina delle chat
- Lettura delle chat
- UI della compilazione delle recensioni
- Implementazione dell'interfaccia di modifica delle richieste di scambio
- Persistenza dello storico delle modifiche delle richieste di scambio
- Gestione lato server della modifica delle richieste di scambio
- Implementazione delle recensioni e delle loro validazioni
- Accesso dalla registrazione
- Integrazione della richiesta di scambio nella pagina degli annunci
- Modulo di richiesta di scambio
 
**Bug risolti:**
 
- **Annuncio rimosso cancellato dal DB** → un annuncio rimosso non deve essere eliminato, ma nascosto a tutti, perché dall'annuncio si ricavano delle statistiche.
 
### Problematiche
 
Nessuna problematica di rilievo.

## DECIMO SPRINT
Durante il decimo sprint, dato che il lavoro era prossimo alla conclusione, un componente del gruppo si è dedicato a redigere la documentazione i restanti invece si sono occupati di terminare il lavoro.

Sia la documentazione che le task rimanenti sono state concluse in questo sprint.


## Problematiche
Nessuna problematica rilevante 

