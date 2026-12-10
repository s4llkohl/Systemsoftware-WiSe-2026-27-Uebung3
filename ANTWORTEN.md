# Übung 3 – Lösungen

Implementierung in Python 3 (ZeroMQ über `pyzmq`: `pip install pyzmq`).

| Aufgabe | Dateien | Start |
|---|---|---|
| 1b/c | `aufgabe1/node.py`, `aufgabe1/process_ring.py` | `python aufgabe1/process_ring.py 4 5 0.5` |
| 2a | `aufgabe2/push_pull_node.py`, `aufgabe2/push_pull_ring.py` | `python aufgabe2/push_pull_ring.py 4 5 0.5` |
| 2b | `aufgabe2/pub_sub_node.py`, `aufgabe2/pub_sub_ring.py` | `python aufgabe2/pub_sub_ring.py 4 5 0.5` |

Parameter: `[Anzahl Nodes] [Durchläufe pro Node] [Sleep in s pro Weitergabe]`. Mit den Standardwerten
(4 Nodes, 5 Durchläufe, 0,5 s) läuft der Ring ca. 10 s, sodass im Task Manager fünf Python-Prozesse
(1 Ring + 4 Nodes) zu sehen sind.

## Aufgabe 1a) Pipes zur nachrichtenbasierten IPC

Eine Pipe ist ein vom Betriebssystem verwalteter, unidirektionaler Byte-Puffer (FIFO) mit einem
Schreib- und einem Leseende. Ein Prozess schreibt mit `write()` Daten in das Schreibende, der andere
liest sie mit `read()` in derselben Reihenfolge aus dem Leseende. Das Betriebssystem synchronisiert
dabei: `read()` blockiert, solange die Pipe leer ist, `write()` blockiert, wenn der Puffer voll ist.
Für bidirektionale Kommunikation braucht man zwei Pipes.

Voraussetzungen:

- **Gemeinsamer Zugriff auf die Pipe:** Bei anonymen Pipes müssen die Prozesse verwandt sein. Der
  Elternprozess erzeugt die Pipe (`pipe()`) und vererbt die Dateideskriptoren/Handles beim Erzeugen der
  Kindprozesse (`fork()`/`exec()` bzw. `CreateProcess` mit vererbbaren Handles). Nicht verwandte
  Prozesse brauchen eine benannte Pipe (FIFO bzw. Named Pipe), die über einen Namen im Dateisystem
  geöffnet wird.
- **Nicht benötigte Enden schließen:** Jeder Prozess schließt die Enden, die er nicht nutzt. Nur so
  sieht der Leser ein EOF, wenn alle Schreiber fertig sind, und nur so bekommt ein Schreiber einen
  Fehler (SIGPIPE/EPIPE), wenn es keinen Leser mehr gibt.
- **Gemeinsames Nachrichtenformat:** Eine Pipe überträgt nur einen Bytestrom ohne
  Nachrichtengrenzen. Sender und Empfänger müssen sich deshalb auf ein Framing einigen, z. B. ein
  Trennzeichen (hier: eine Zeile pro Token, `"<token>\n"`) oder ein Längenpräfix.
- **Puffer leeren:** Der Sender muss nach dem Schreiben `flush()` aufrufen, sonst bleibt die
  Nachricht im Puffer der Laufzeitumgebung hängen.

## Aufgabe 1b/c) Umsetzung

- `node.py` liest den Token zeilenweise aus `stdin`, gibt `Node <id>: Token <t>` auf `stderr` aus,
  erhöht den Token und schreibt ihn auf `stdout`. Nach der festgelegten Anzahl Durchläufe beendet sich
  der Node.
- `process_ring.py` erzeugt n anonyme Pipes mit `os.pipe()`. Node i bekommt `pipes[i]` als `stdin` und
  `pipes[(i+1) % n]` als `stdout`. Der letzte Node schreibt also in die Pipe des ersten. Danach schließt
  der Ring alle Enden, die er nicht braucht, speist Token `0` in `pipes[0]` ein und wartet auf alle
  Nodes. Den letzten Token, den kein Node mehr liest, liest der Ring selbst aus und gibt ihn aus
  (`End-Token = Nodes × Durchläufe`).
- Weil die Pipes als `stdin`/`stdout` übergeben werden, funktioniert das unter Linux und Windows.

## Aufgabe 2a) PUSH/PULL

Jede Node bindet einen PULL-Socket auf `tcp://127.0.0.1:<basis+id>` und verbindet ihren PUSH-Socket
mit dem PULL-Socket des Nachfolgers (`basis + (id+1) % n`). Der Ring startet die Nodes, verbindet
selbst einen PUSH-Socket mit Node 0 und sendet den Start-Token. ZeroMQ puffert die Nachricht, bis
Node 0 bereit ist. Die Startreihenfolge ist deshalb egal.

## Aufgabe 2b) PUB/SUB

Jede Node bindet einen PUB-Socket auf `basis + id` und sendet `"<id> <token>"`, d. h. mit der eigenen
ID als Topic. Ihr SUB-Socket verbindet sich mit dem PUB-Socket des Vorgängers und abonniert nur das
Topic `"<vorgänger-id> "`. Das Leerzeichen verhindert, dass z. B. das Abo `1` auch Topic `10` erfasst.
Für den Start bindet der Ring einen eigenen PUB-Socket, mit dem sich Node 0 zusätzlich verbindet. Der
Ring veröffentlicht den Start-Token unter dem Topic des Vorgängers von Node 0 (`n-1`). Weil PUB
Nachrichten ohne Abonnenten verwirft („Slow Joiner“), wartet der Ring vor dem Senden 2 s, bis alle
Nodes verbunden sind.

## Aufgabe 2c) Vergleich Pipes – PUSH/PULL – PUB/SUB

**Reguläre (anonyme) Pipes**

- \+ Sehr einfach, keine Bibliothek nötig, vom Betriebssystem bereitgestellt, sehr schnell (Kernel-Puffer).
- \+ Blockierendes Lesen/Schreiben liefert Synchronisation und Flusskontrolle.
- − Nur 1:1, unidirektional, nur auf einem Rechner, bei anonymen Pipes nur zwischen verwandten Prozessen.
- − Reiner Bytestrom: Nachrichtengrenzen muss man selbst festlegen.
- − Die Topologie steht beim Start fest. Fällt ein Prozess aus, ist die Pipe kaputt (EOF/EPIPE), es
  gibt kein automatisches Wiederverbinden.

**ZeroMQ allgemein (gegenüber Pipes)**

- Nachrichtenbasiert: Jede Nachricht kommt vollständig oder gar nicht an, kein eigenes Framing nötig.
- Transportunabhängig: Derselbe Code läuft über `inproc`, `ipc` und `tcp`, also auch über
  Rechnergrenzen und zwischen nicht verwandten Prozessen.
- Asynchrone Warteschlangen, automatisches (Wieder-)Verbinden, beliebige Startreihenfolge
  (`connect` vor `bind` ist erlaubt).
- Ein Socket kann mit vielen Gegenstellen verbunden sein (N:M).
- − Zusätzliche Bibliothek, Ports/Adressen müssen verwaltet werden, etwas mehr Overhead.

**PUSH/PULL (Pipeline)**

- Unidirektionale Pipeline wie bei einer Pipe, aber verteilt: Ein PUSH mit mehreren PULL-Gegenstellen
  verteilt Nachrichten per Round-Robin (Lastverteilung, „Ventilator“). Ein PULL mit mehreren
  PUSH-Gegenstellen sammelt fair ein („Sink“).
- \+ Keine Nachricht wird verworfen: Ist kein Empfänger da, puffert PUSH bzw. blockiert bei vollem
  Puffer (High-Water-Mark). Gut für Aufgabenverteilung und Worker-Pools.
- − Jede Nachricht erreicht genau einen Empfänger, kein Broadcast. Keine Antwort/Bestätigung.
  Nachrichten in der Queue eines abgestürzten Workers gehen verloren.

**PUB/SUB (Publish/Subscribe)**

- 1:N-Verteilung: Jede Nachricht geht an alle Abonnenten. Die Empfänger filtern per Topic (Präfix des
  Nachrichtenanfangs). Sender und Empfänger sind entkoppelt: Der Publisher kennt die Abonnenten nicht,
  Abonnenten können jederzeit dazukommen oder gehen.
- \+ Ideal für Events, Broadcasts, Statusmeldungen, Marktdaten. Skaliert gut auf viele Empfänger.
- − Keine Zustellgarantie: Nachrichten ohne passenden Abonnenten oder an noch nicht verbundene
  Abonnenten werden verworfen („Slow Joiner“), deshalb braucht der Ring eine Wartezeit vor dem Start.
  Langsame Abonnenten verlieren bei Überlauf Nachrichten.
- − Keine Flusskontrolle zum Sender, keine Rückrichtung. Topic-Filter sind nur Präfixvergleiche
  (Vorsicht bei `1` vs. `10`).

**Fazit:** Pipes reichen für einfache, lokale 1:1-Kommunikation zwischen verwandten Prozessen.
PUSH/PULL ersetzt Pipes, wenn Nachrichten zuverlässig über das Netz verteilt oder Lasten aufgeteilt
werden sollen. PUB/SUB eignet sich, wenn eine Nachricht viele Empfänger erreichen soll und
gelegentliche Verluste akzeptabel sind. Für den Token-Ring ist PUB/SUB eigentlich ungeeignet, weil ein
verlorener Token den Ring stoppt.
