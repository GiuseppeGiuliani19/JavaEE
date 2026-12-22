# JavaEE: schermi e monitoraggio

Servlet Jakarta EE che mostrano i palinsesti sugli schermi, registrano i segnali e disegnano la mappa degli impianti.
Gli impianti si gestiscono da [Dynamic-Display-System](https://github.com/GiuseppeGiuliani19/Dynamic-Display-System).

## Avvio

1. Avvia almeno una volta Dynamic-Display-System: crea le tabelle nel database `db_web`.
2. Crea un utente MySQL che possa solo leggere gli impianti e aggiungere segnali, poi imposta `DB_URL` (predefinito `jdbc:mysql://localhost:3306/db_web`), `DB_USER` e `DB_PASSWORD` nell'ambiente di Tomcat:

```sql
CREATE USER 'schermi'@'localhost' IDENTIFIED BY 'scegli-una-password';
GRANT SELECT ON db_web.impianti TO 'schermi'@'localhost';
GRANT SELECT, INSERT ON db_web.segnalazioni TO 'schermi'@'localhost';
```

3. Compila con Java 17 o successivo (per l'esecuzione serve Tomcat 10.1):

```bash
.\mvnw.cmd package        # Windows
sh ./mvnw package         # Linux e macOS
```

4. Copia `target/JavaEE-1.0-SNAPSHOT.war` in `webapps/JavaEE.war` dentro la cartella di Tomcat e avvia Tomcat.

La pagina iniziale è <http://localhost:8080/JavaEE/>. Dynamic-Display-System usa la stessa porta: per tenerli accesi insieme avvialo con `SERVER_PORT=8081`.

Un impianto è attivo se ha trasmesso negli ultimi due minuti.

| Percorso | Funzione |
|---|---|
| `DataLoggingServlet` | Registra un segnale (POST): solo impianti esistenti, al massimo uno ogni 5 secondi |
| `MonitoringServlet` | Impianti con posizione e stato (JSON) |
| `Statoimpianti` | Ultimo segnale di ogni impianto (JSON) |
