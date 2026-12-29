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

Predlog sastanka potvrdite u aplikaciji. Ako asistent još nije pripremio predlog, prvo izaberite salu i navedite naziv i opis sastanka.

Ako ste menjali podatke, pregledajte i potvrdite poslednji predlog. Ako je neko u međuvremenu zauzeo termin, izaberite drugi termin ili drugu salu i pripremite novi predlog.

## Rezervacija je kreirana, ali ima status PENDING

Čim aplikacija uspešno upiše rezervaciju, ona dobija status `PENDING`. Drugi korisnici tada vide salu kao zauzetu za taj termin. Ako administrator odobri rezervaciju (`APPROVED`), termin ostaje zauzet.

Ako administrator odbije rezervaciju (`DECLINED`), samo ta rezervacija prestaje da blokira termin. Druge rezervacije mogu da zauzmu deo ili ceo termin, pa proverite dostupnost sale za ceo interval. Odluku administratora možete pratiti u detaljima rezervacije.

## Potrebna vam je rezervacija ispita, nastave ili događaja

Za ispit, nastavu ili događaj asistent može da pronađe slobodnu salu prema kapacitetu, vrsti sale i broju računara. Kada izaberete salu, rezervaciju kreirajte u aplikaciji. Asistent priprema predloge rezervacija samo za sastanke.

Ako sala treba da obezbedi po jedan računar za svakog studenta, tražite salu sa najmanje onoliko mesta i računara koliko ima studenata. Rezervaciju ispita kreirate u aplikaciji. Izaberite „Ispit“ kao vrstu rezervacije i navedite salu, termin, predmet, semestar i tip ispita.
