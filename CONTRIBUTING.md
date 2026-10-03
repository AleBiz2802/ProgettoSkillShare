# Regole di contribuzione al progetto
Le regole vengono redatte e modificate seguendo l'approvazione con PR.

Le regole di contribuzione sono relative solo alla forma, non al processo.
I dettagli sul processo sono descritti in [scrum_setup](scrum_setup.md)
## 1. Issue
Le issue seguono una numerazione automatica. <br>
Prima di _crearne una nuova_, **verificare** che non esista già una issue con titololo solo il numero.
Questo indica che quella è stata creata e annullata e quindi dovrebbe essere riutilizzata. ![img.pmg](artefatti/img/IssueAnnullata.png)
### Tipologie (label)
| Label   | Significato |
|---------|-----|
| `story` | Caratteristica o comportamento relativo all'utente |
| `ready` | Issue del Product Backlog sufficientemente chiara per lo sprint planning |
| `chore` | Work tecnico o manutentivo |
| `bug`   | Difetto rilevato |
| `task`  | Lavoro eseguito nello sprint |
### Story
`Titolo` 

In quanto `ruolo` voglio `obiettivo` per `prestazione`.

#### Scenario corretto:
`Passi che conducono all'obiettivo`

#### Controlli di accettazione
|SCENARIO|GIVEN|WHEN|THEN|
|----|---|---|---|
|Scenario 1|Condizione iniziale|Azione|Risultato atteso|
|Scenario 2|Condizione iniziale|Azione|Risultato atteso|
+ eventuale *Fuori dal perimetro*.
+ `ready` solo se ogni criterio è verificabile (niente "ad esempio").

### Task
`Titolo`

Riferimenti: `NomeStoryIssue` `#NOStoryIssue`

`Didascalia (descrizione dei compiti da assolvere)`

Dipende da: `NTaskIssue`

**Done When:**

- [ ] `Criteri di accettazione`
- [ ] PR revisionata e unita a `main`

Una volta redatta una **Task**, recarsi nella prima **Story** da cui dipende. 
In fondo al corpo principale, prima dei commenti, premere la **freccia** a destra di `Create sub-issue` 
e selezionare `Add existing issue`.
![img.png](artefatti/img/AllegaTaskAllaStory.png) <br>
Cercare la **Task** appena creata e selezionarla.

## 2. Branch
Una volta autoassegnata una task, creare il branch relativo seguendo le regole:
### Aggiornare il `main` branch
- **Checkout** nel `main` branch:    `git switch main`
- **Update Project**: `git pull`
### Creare il branch relativo 
Il **nome** è scritto solo in minuscole nella forma:
<br> task-`NumeroTask`-`TitoloTask`. 
<br> es: `task-11-utente-repository`

Per bug / chore la forma è `chore-9-chore-di-esempio`.
## 3. Commit
Le commit sono relative alla task indicata dal branch.
Non serve indicare il numero già presente nel branch.

Commit dirette sul branch `main` dovrebbero essere vietate. 
Piuttosto aprire una _chore_ issue e fare commit sul branch relativo, da unire successivamente con una PR.
## 4. Pull request - PR

La **PR** viene aperta _quando la task è pronta per la review_ e le sono state effettuate le commit relative:
una task è considerata pronta per la review quando i test relativi sono passati integralmente.

Il **titolo** della PR è lo stesso del branch (che verrà poi unito a `main`), ad esempio:
<br> `task-11-utente-repository`

Inoltre:
- Assegnare un **reviewer**
- Assegnare la **label** rispetto al tipo di issue (chore, bug, task)

Nella **descrizione** indicare
- le **componenti** che implementano gli obiettivi definiti nella issue
- Al termine della descrizione inserire `Closes #NumeroIssue` per _chiudere automaticamente_ la issue quando la PR viene unita. <br>

Ad esempio: <br> 
`MapDBUserRepository` implementa il salvataggio di un nuovo utente, la ricerca per email, la normalizzazione della email; garantisce il `commit`.
<br> `Closes #11` 

### Merge dela PR
La PR viene unita a `main` solo dopo l'approvazione del **reviewer**.
Per farlo premere sul pulsante **Create a merge commit**, evitare lo Squash.