## Aufgabe 1a

Über eine Pipe können zwei Prozesse miteinander kommunizieren, ohne
dabei auf einen gemeinsamen Speicherbereich zugreifen zu müssen.
Ein Prozess schreibt Daten in die Pipe und der andere liest sie aus.
Die Daten werden vom Betriebssystem zwischengespeichert, bis sie
gelesen werden. Dabei werden sie in der Reihenfolge gelesen, in der
sie geschrieben wurden (FIFO).

Damit die Kommunikation funktioniert, muss zunächst eine Pipe
erstellt werden. Beide Prozesse müssen Zugriff auf das entsprechende
Lese- bzw. Schreibende der Pipe haben. Bei anonymen Pipes geschieht
dies üblicherweise beim Starten eines Kindprozesses.

Außerdem müssen die Prozesse wissen, wie die übertragenen Daten
zu interpretieren sind und woran sie das Ende einer Nachricht
erkennen können (z. B. durch einen Zeilenumbruch).

Da eine Pipe Daten nur in eine Richtung überträgt, werden zwei
Pipes benötigt, wenn beide Prozesse Nachrichten senden und
empfangen sollen.

## Aufgabe 2c

### Pipes

Pipes ermöglichen den Datenaustausch zwischen lokalen Prozessen
über einen vom Betriebssystem bereitgestellten Kanal.

Vorteile:
- Einfach und ohne zusätzliche Bibliotheken nutzbar.
- Geringer Ressourcenverbrauch.

Nachteile:
- Nur lokale Kommunikation möglich.
- Keine festen Nachrichtengrenzen.
- Verbindungen müssen manuell eingerichtet werden.

### PUSH/PULL

Bei PUSH/PULL werden Nachrichten an einen Empfänger gesendet.
Sind mehrere Empfänger verbunden, werden die Nachrichten
nach dem Round-Robin-Prinzip auf diese verteilt.

Vorteile:
- Automatische Lastverteilung auf mehrere Empfänger.
- Kommunikation über das Netzwerk möglich.
- Einfach um weitere Empfänger erweiterbar.

Nachteile:
- Jede Nachricht erreicht nur einen Empfänger.
- Sender kann bei fehlenden Empfängern oder vollen
  Warteschlangen blockieren.

### PUB/SUB

Bei PUB/SUB veröffentlicht ein Prozess Nachrichten, die von
mehreren Empfängern anhand von Topics abonniert werden können.

Vorteile:
- Mehrere Empfänger können dieselbe Nachricht erhalten.
- Filterung der Nachrichten anhand von Topics.
- Kommunikation über das Netzwerk möglich.

Nachteile:
- Nachrichten können verloren gehen.
- Keine Bestätigung, dass eine Nachricht angekommen ist.
- Verpasste Nachrichten werden nicht erneut übertragen.
