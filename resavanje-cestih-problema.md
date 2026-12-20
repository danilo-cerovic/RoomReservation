# Rešavanje čestih problema u RoomReservation

## Asistent traži još informacija

Za pretragu su mu potrebni datum, početak, kraj i broj učesnika. Ako ste rekli samo „Rezerviši mi salu za sutra“, odgovorite u istom razgovoru sa intervalom i kapacitetom, na primer „Od 10 do 12 za deset ljudi“.

Naziv i opis sastanka potrebni su kada želite da spremite rezervaciju za potvrdu. Samu pretragu možete obaviti i pre nego što smislite naziv sastanka.

## Pretraga ne prikazuje nijednu salu

Proverite da li je datum ispravan, da li kraj dolazi posle početka i da li je broj učesnika realan. Sala može izostati zato što je zauzeta tokom dela traženog intervala ili ima premalo mesta.

Ako ste dodali uslov kao što je računar za svakog učesnika, moguće je da slobodne sale postoje, ali nijedna nema i kapacitet i dovoljno računara. Ako je neki uslov fleksibilan, zadajte novi termin ili ga precizirajte u sledećoj poruci.

## Termin nije prihvaćen pri kreiranju rezervacije

Početak i kraj treba da budu na pun sat ili na 15, 30 ili 45 minuta posle punog sata. Potrebno je najmanje 15 minuta između njih. Na primer, umesto 10:10–10:40 izaberite odgovarajući interval poput 10:15–10:45.

Kada koristite izraz „sutra“ ili „sledeći ponedeljak“, pogledajte datum koji asistent navede u pregledu. Ako ste mislili na drugi datum, navedite ga izričito i zatražite ispravku.

## Asistent ne može da potvrdi rezervaciju

Otvorite razgovor u kome ste izabrali salu i dobili pregled pripremljene rezervacije. Ako pregleda nema, prvo dovršite izbor sale i podatke o sastanku. Poruka „Potvrdi“ sama po sebi ne daje podatke na osnovu kojih bi rezervacija mogla da se kreira.

Ako je između pripreme i potvrde aplikacija restartovana, pripremljeni zahtev treba ponovo sastaviti. Ako se potvrda završi greškom, pročitajte poruku i ispravite podatke na koje se odnosi pre sledećeg pokušaja.

## Rezervacija je kreirana, ali ima status PENDING

Status `PENDING` posle uspešne potvrde u chatu znači da je zahtev upisan i da čeka odluku. Trenutni status proverite preko detalja rezervacije. Status `APPROVED` predstavlja odobrenje, a `DECLINED` odbijanje.

Dok rezervacija čeka odluku, taj vremenski interval se računa kao zauzet pri pretrazi iste sale.

## Potrebna vam je rezervacija ispita, nastave ili događaja

AI chat može da proveri koja je sala slobodna prema kriterijumima kao što su tip sale i broj računara. Kada izaberete salu za ispit, pošaljite zahtev na `POST /api/reservations` sa `"reservationPurpose": "EXAM"`. U zahtevu navedite salu, termin, predmet, semestar i tip ispita.

Na primer, za ispit na računarima prvo možete pitati koja sala ima dovoljno mesta i računara, pa zatim uneti predmet, semestar i tip ispita pri kreiranju rezervacije.
