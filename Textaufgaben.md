Aufgabe 1a

Eine Pipe wird durch einen Prozess erstellt. In die Pipe werden Nachrichten geschrieben, die ein andere Prozess daraus lesen kann, nach dem FIFO-Prinzip. Dies funktioniert, in dem die Daten in einen Puffer, einem temporären Speicherbereich, geschrieben werden und dann vom empfangenden Prozess ausgelesen werden. Der lesende Prozess wartet gegebenenfalls, bis Daten verfügbar sind.
Voraussetzungen:
- Die Prozesse müssen Zugriff auf dieselbe Pipe haben.
- Für bidirektionale Kommunikation werden zwei Pipes benötigt, da eine Pipe nur eine Übertragungsrichtung unterstützt.
- Beide Prozesse müssen sich auf ein Nachrichtenformat einigen.


Aufgabe 2c

Eine reguläre Pipe verbindet genau einen Sender mit einem Leser, nur in eine Richtung, nur auf demselben Rechner und als Bytestrom ohne Nachrichtengrenzen. Sie ist einfach und schnell, aber unflexibel. 
PUSH/PULL erlaubt dagegen mehrere Sender und Leser. Jede Nachricht geht an genau einen von mehreren Empfängern. Es gibt aber keinen Rückkanal, und die Verteilung achtet nicht darauf, wie ausgelastet ein Worker ist.
PUB/SUB schickt jede Nachricht an alle Abonnenten, die zusätzlich nach Themen filtern können. Der Sender muss die Empfänger dabei nicht kennen. Dafür ist die Zustellung nicht garantiert und es kann dazu kommen, dass Nachrichten verpasst werden. Diese Konzepte sind deutlich flexibler als Pipes, aber such aufwendiger und benötigen eine Zusatzbibliothek.

