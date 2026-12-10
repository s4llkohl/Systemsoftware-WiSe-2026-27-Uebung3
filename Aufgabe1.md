a)
Pipes sind ein nachrichtenbasiertes Werkzeug der Interprozesskommunikation. Sie stellen einen Kommunikationskanal zwischen zwei Prozessen bereit.  
Ein Prozess kann in diesem Kanal Nachrichten schreiben, der andere empfangen. Für eine beidseitige Kommunikation würde man eine zweite Pipe in die Gegenrichtung ergänzen.
Beide Prozesse müssen dafür auf die gleiche Pipe zugreifen. Diese speichert die Informationen in einem Buffer vom Betriebssystem.  
Der Sender kann an diesen Informationen senden, der empfänger kann diese mit einem read Befehl auslesen.
b) und c) in Aufgabe1.py