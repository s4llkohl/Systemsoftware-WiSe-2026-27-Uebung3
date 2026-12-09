Aufgabe 1
a)
Voraussetzung für die Kommunikation über Pipes sind das Einrichten des Kanals (bei FIFOs ein Dateipfad, auf den beide Prozesse zugreifen können), gültige Deskriptoren für beide Prozesse und ein gemeinsames Nachrichtenformat (Pipes liefern nur einen Bytestrom, die Prozesse müssen sich also auf eine gemeinsame Struktur, etc. einigen). Die Kommunikation funktioniert dann unidirektional: Ein Prozess schreibt Daten in den Puffer der Pipe, der andere Prozess kann die Daten lesen. Dabei werden Leser/Schreiber blockiert, wenn die Pipe leer/voll ist. Pipes funktionieren nach First-in-First-out, also werden Daten in der Reihenfolge gelesen, wie sie geschrieben wurden.

Aufgabe 3
c)
Der Hauptunterschied zwischen Pipes und ZeroMQ (und ein Vorteil von ZeroMQ) ist, dass Pipes nur Byteströme übertragen, ZeroMQ hingegen Nachrichten. ZeroMQ (Push/Pull) setzt dabei grundlegende Funktionen der Pipe um, wie Flusskontrolle und Transport von Information zwischen zwei Sockets. Ein weiterer Vorteil von ZeroMQ ist, dass man das Muster auch über Interprozesskommunikation hinaus verwenden kann, beispielsweise für Netzwerkverbindungen. Allerdings hat Push/Pull wie eine Pipe keine Broadcastfunktion. Dafür benötigt man Pub/Sub, wo ein Publisher mehrere Subscriber gleichzeitig beliefern kann. Dabei erlauben Topics eine gezielte Auswahl von Themen. Nachteile dieser Kommunikationsmuster sind, dass sie unidirektional sind, keine automatische Empfangsbestätigung mitliefern und damit prinzipiell verlustbehaftet sind.



Aufgabe 1: Betriebssystem-Pipes

java -cp out/production/uebung3Syssoft Main 17 3

java -cp out/production/uebung3Syssoft ProcessRing 4 17 10 1000


Aufgabe 2: ZeroMQ PUSH/PULL

java -cp "PushPull/target/classes:PushPull/target/dependency/*" PushPullRing 4 17 10 1000


Aufgabe 3: ZeroMQ PUB/SUB

java -cp "PubSub/target/classes:PubSub/target/dependency/*" PubSubRing 4 17 10 1000


Bei den Ringprogrammen stehen die Argumente für Prozessanzahl, Start-Token,
Rundenzahl und optionale Pause in Millisekunden. 

