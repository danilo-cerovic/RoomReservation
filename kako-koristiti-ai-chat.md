# Kako koristiti AI chat u RoomReservation

## Šta možete da zatražite u chatu

Asistent može da pretraži slobodne sale, izdvoji preporuku i vodi vas kroz pripremu rezervacije sastanka. Pretragu možete koristiti samostalno, na primer kada tek proveravate da li postoje slobodne sale.

Za kreiranje rezervacija nastave, ispita i događaja koristite `POST /api/reservations`. Za ispit navedite `"reservationPurpose": "EXAM"`. Naknadne izmene i otkazivanje upisanih rezervacija nisu funkcije AI chata.

## Pretraga u jednoj poruci

Primer poruke je „Nađi mi slobodnu salu sutra od 10:15 do 11:00 za osam ljudi.“ Poruka daje datum, početak, kraj i kapacitet. Asistent relativne datume poput „sutra“ tumači prema vremenskoj zoni aplikacije, `Europe/Belgrade`.

Ako znate tačan datum, možete ga navesti umesto relativnog izraza. Imena i kapaciteti ponuđenih sala dolaze iz rezultata pretrage.

## Dopuna podataka u sledećoj poruci

Kada započnete sa „Treba mi sala sutra“, asistent još treba da dobije vremenski interval i broj ljudi. U istom razgovoru dopunite zahtev odgovorom poput „Od 10 do 11 za osmoro“.

Datum možete ispraviti i pre nego što izaberete salu. Ako se promeni traženi interval, pretraga treba da koristi novi termin i važeći broj učesnika.

## Izbor sale i priprema sastanka

Kada dobijete rezultate, izaberite salu po nazivu iz liste. U istom odgovoru možete dodati „Naziv sastanka je Planiranje sprinta, a opis je dogovor oko zadataka za naredne dve nedelje.“

Asistent zatim prikazuje pripremljenu rezervaciju za pregled. Proverite salu, datum, početak i kraj, naziv i opis. U ovoj fazi detalji čekaju potvrdu i rezervacija još nije upisana.

## Ispravka pre potvrde

Ako je prikazan pogrešan naziv, možete odgovoriti „Promeni naziv sastanka u Pregled sprinta“. Ispravkom naziva zadržavaju se ostali podaci koji su već dogovoreni.

Pročitajte novi pregled pre nego što potvrdite. Ovaj korak služi za promene pripremljenog zahteva u istom razgovoru.

## Potvrda i odobrenje

Kada pregled prikazuje ono što želite, pošaljite „Potvrdi rezervaciju“. Posle uspešnog upisa asistent saopštava da je rezervacija kreirana i prikazuje njene detalje.

Pripremljeni predlog koji još čeka vašu potvrdu ne zauzima salu. Kad potvrdite predlog i rezervacija se uspešno upiše, ona dobija status `PENDING` i čeka odluku administratora. Od trenutka upisa drugi korisnici ne vide salu kao slobodnu za isti termin, čak i dok rezervacija čeka odobrenje. Administrativno odobrenje predstavlja status `APPROVED`.

## Nastavak postojećeg razgovora

U API-ju koristite isti `conversationId` za poruke koje pripadaju istom razgovoru. Za novi razgovor koristite novi identifikator. Razgovor može da nastavi nalog kome je dodeljen.

Poruke razgovora se čuvaju u bazi. Pripremljena rezervacija koja čeka potvrdu čuva se u memoriji aplikacije. Ako se aplikacija restartuje između pripreme i potvrde, ponovite pripremu pre potvrđivanja.
