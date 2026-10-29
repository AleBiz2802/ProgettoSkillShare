# Diario del Progetto

## Introduzione

Questo documento riporta in modo sintetico l'avanzamento del progetto SkillShare e l'organizzazione del gruppo durante gli sprint.

## Sprint 1

### Periodo

- Inizio: 
- Fine:

### Obiettivo dello sprint

Descrivere brevemente l'obiettivo principale dello sprint.

### Ruoli del gruppo
Project owner : Alessio Bizzarri
Scrum master: Alì Ozan Saka
Sviluppatore 1 : Enrico Miccoli
Sviluppatore 2 : Lorenzo Rabitti Tancredi
### Stato iniziale della Project Board
La project board inizialmente conteneva le 5 user stories preparate dal PO :
- Registrazione
- Accesso
- Pubblicazione annunci
- Gestione annunci
- Personalizzione profilo
### Attività svolte
Il team di sviluppo all'inizio dello sprint dopo aver elaborato le user stories ha definito le chores e i task riguardanti le prime due user stories.
Sono stati definiti gli standart per la scrittura del codice e per la documentazione e le regole di contribuzione.
E' stato impelmentato l'hasher delle password, l'AuthService, il DTO Utente, la validazione delle credenziali sul repository, la logica e il servizio 
RPC di registrazione e la UI lato client.
### Problemi incontrati
Le principali difficoltà non implementative hanno riguardato la comprensione e la risoluzione di alcune incongruenze di GWT e Jetty,
quelle implementative si rifanno alla gestione delle eccezioni e il collegamento fra client server e db.
### Stato finale della Project Board
Alla fine dello sprint mancava  da completare la prima user story. Di 7 sub-issue 5 erano state portate a termine.
### Considerazioni finali
Durante questo sprint non si è riusciti a completare nessuna user story in quanto una buona parte del tempo è stata dedicata all'impostazione del lavoro tenendo conto degli sprint successivi.
E' stata rimandata la conclusione delle prime due user stories al secondo sprint.
Questo sprint è servito al gruppo per allinearsi col progetto, capirne la struttura e sperimentare la modalità di lavoro SCRUM

## Sprint 2

### Intervallo del Sprint
- Inizio: 7 Ottobre
- Fine: 14 Ottobre 

### Obiettivo Del Sprint: 
Finire i task mancanti del primo sprint e implementare la funzionalità accesso al sistema.

### Ruoli Del Gruppo

- Product Owner: Ali Ozan Saka
- Scrum Master: Enrico Miccoli
- Producer: Alessio Bizzarri e Lorenzo Tancredi 

### Stato Iniziale Della Project board
 All’inizio, il project board presentava due task rimasti dal primo sprint e i task creati per la US2.
Tutti altri task e chore che riguardavano il primo sprint  erano completati.

### Attività Svolte
Duranre questo sprint, abbiamo  completato i pezzi mancanti della User Story relativa alla registrazione (il servizio RPC e UI), ci siamo concentrati sulla logica e l’interfaccia della funzionalità login e ultimamente abbiamo integrato il concetto della sessione. 
Nello specifico, la logica prevede l’utente che inserisce i credenziali, sistema che li verifica e consente di accedersi o meno. 
La sessione, invece, permette a mantenere le informazioni dell’utente attraverso varie richieste HTTP e permette di conoscere l’utente dal lato server.

Oltre ai task, abbiamo creato e svolto qualche chore per rendere il progetto più comprensibile e professionale come Adeguamento del JavaDoc, Creazione degli artefatti, Introduzione dei pacchetti.


### Problemi Incontrati
Il team ha avuto delle discussioni riguardo all'utilizzo del Javadoc ma alla fine è stata decisa l’adozione.

Durante la creazione dei classi che implementavano la logica del log in, si è notato che per rendere le classi più separati dal punto di vista delle responsabilità serviva una refactoring. Come soluzione, abbiamo creati e modificati alcuni classi in tal modo da tenere la separazione della responsabilità.

### Stato Finale Della Project board
Alla fine del sprint, tutti i task e chore relativi al secondo sprint si sono finiti. In più, si sono creati altri tre US (Pagina degli annunci, Ricerca e Filtri dei Annunci e Ordinamento degli annunci) e alcuni chore. 

### Considerazioni Finali:
In questa sprint nonostante la presenza dei task dal sprint precedente, siamo riusciti a concludere la US1 e US2 aggiungendo anche vari miglioramenti alla struttura del progetto.
Per il prossimo sprint, non si e’ lasciato niente indietro.
