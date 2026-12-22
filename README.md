# JavaEE: schermi e monitoraggio

Servlet Jakarta EE che mostrano i palinsesti sugli schermi, registrano i segnali e disegnano la mappa degli impianti.
Gli impianti si gestiscono da [Dynamic-Display-System](https://github.com/GiuseppeGiuliani19/Dynamic-Display-System).

## Avvio

1. Avvia almeno una volta Dynamic-Display-System: crea le tabelle nel database `db_web`.
2. Imposta `DB_URL`, `DB_USER` e `DB_PASSWORD` nell'ambiente di Tomcat (predefiniti: `jdbc:mysql://localhost:3306/db_web`, `root`, vuota).
3. Compila con Java 17 o successivo e copia il file in Tomcat 10.1:

```bash
sh mvnw package
cp target/JavaEE-1.0-SNAPSHOT.war <tomcat>/webapps/JavaEE.war
```

La pagina iniziale è <http://localhost:8080/JavaEE/>. Un impianto è attivo se ha trasmesso negli ultimi due minuti.

| Percorso | Funzione |
|---|---|
| `DataLoggingServlet` | Registra un segnale (POST) |
| `MonitoringServlet` | Impianti con posizione e stato (JSON) |
| `Statoimpianti` | Ultimo segnale di ogni impianto (JSON) |
