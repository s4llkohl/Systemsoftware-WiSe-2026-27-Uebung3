Reguläre Pipes:
- Ermöglichen die direkte Kommunikation zwischen Prozessen über einen Betriebssystempuffer.
- Vorteil: Einfach und effizient.
- Nachteil: Meist lokal und auf eine Punkt-zu-Punkt-Verbindung beschränkt.
- *verbindet Prozesse direkt*

PUSH/PULL:
- Verteilt Nachrichten auf mehrere Empfänger. Jede Nachricht wird nur von einem Empfänger verarbeitet.
- Vorteil: Gute Lastverteilung und parallele Verarbeitung.
- Nachteil: Keine gezielte Empfängerwahl oder automatische Rückmeldung.
- *Verteilt Arbeit an Prozesse*

PUB/SUB:
- Ein Sender veröffentlicht Nachrichten, die alle passenden Abonnenten erhalten.
- Vorteil: Gut für Rundnachrichten und ereignisbasierte Kommunikation.
- Nachteil: Keine Empfangsbestätigung; Nachrichten können beispielsweise beim Verbindungsaufbau verloren gehen.
- *Verteilt Nachrichten an alle interessierten Empfänger*
