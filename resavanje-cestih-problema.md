# Rešavanje čestih problema u RoomReservation

## Asistent traži još informacija

Za pretragu su mu potrebni datum, početak, kraj i broj učesnika. Ako ste rekli samo „Rezerviši mi salu za sutra“, odgovorite u istom razgovoru sa intervalom i kapacitetom, na primer „Od 10 do 12 za deset ljudi“.

Naziv i opis sastanka potrebni su kada želite da spremite rezervaciju za potvrdu. Samu pretragu možete obaviti i pre nego što smislite naziv sastanka.

## Pretraga ne prikazuje nijednu salu

Proverite da li je datum ispravan, da li kraj dolazi posle početka i da li je broj učesnika realan. Sala može izostati zato što je zauzeta tokom dela traženog intervala ili ima premalo mesta.

Ako ste dodali uslov kao što je računar za svakog učesnika, moguće je da slobodne sale postoje, ali nijedna nema i kapacitet i dovoljno računara. Ako je neki uslov fleksibilan, zadajte novi termin ili ga precizirajte u sledećoj poruci.

## Termin nije prihvaćen pri kreiranju rezervacije

Proverite minute početka i kraja zasebno. Za oba vremena dozvoljeni minuti su `00`, `15`, `30` ili `45`. Zatim proverite da li sama rezervacija traje najmanje 15 minuta.

Na primer, termin 10:10–10:40 traje dovoljno dugo (30 minuta), ali minuti početka (`10`) i kraja (`40`) nisu dozvoljeni. Pomeranjem na 10:15–10:45 zadržavate isto trajanje i dobijate dozvoljene minute početka (`15`) i kraja (`45`).

Kada koristite izraz „sutra“ ili „sledeći ponedeljak“, pogledajte datum koji asistent navede u pregledu. Ako ste mislili na drugi datum, navedite ga izričito i zatražite ispravku.

## Asistent ne može da potvrdi rezervaciju

Iz chat odgovora uzmite `draft.id` koji je vraćen kada je predlog pripremljen. Ako predloga nema, prvo dovršite izbor sale i podatke o sastanku. Pregledajte predlog preko `GET /api/ai/drafts/{draftId}`, pa pošaljite `POST /api/ai/drafts/{draftId}/confirm`.

Ako ste promenili detalje, koristite identifikator poslednjeg predloga. Ako se termin u međuvremenu zauzeo, izaberite drugi termin ili salu i pripremite novi predlog.

## Rezervacija je kreirana, ali ima status PENDING

Status `PENDING` posle uspešne potvrde preko API-ja znači da je zahtev upisan i da čeka odluku. Trenutni status proverite preko detalja rezervacije. Status `APPROVED` predstavlja odobrenje, a `DECLINED` odbijanje.

Dok rezervacija čeka odluku, taj vremenski interval se računa kao zauzet pri pretrazi iste sale.

## Potrebna vam je rezervacija ispita, nastave ili događaja

**AI chat priprema predloge samo za sastanke.** Za ispit, nastavu ili događaj može da proveri koje su sale slobodne prema kriterijumima kao što su kapacitet, tip sale i broj računara. Te rezervacije kreiraju se preko `POST /api/reservations`.

Za ispit na računarima možete u chatu da tražite salu sa najmanje onoliko mesta i računara koliko ima studenata. Kada izaberete salu, u zahtevu za rezervaciju navedite `"reservationPurpose": "EXAM"`, salu, termin, predmet, semestar i tip ispita.
