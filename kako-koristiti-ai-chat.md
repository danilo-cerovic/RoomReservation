# Kako koristiti AI chat u RoomReservation

## Šta možete da zatražite u chatu

Asistent može da pretraži slobodne sale, izdvoji preporuku i vodi vas kroz pripremu rezervacije sastanka. Pretragu možete koristiti samostalno, na primer kada tek proveravate da li postoje slobodne sale.

Chat priprema predloge za sastanke. Sastanak se upisuje kada potvrdite predlog preko API-ja. Za kreiranje rezervacija nastave, ispita i događaja koristite `POST /api/reservations`. Za ispit navedite `"reservationPurpose": "EXAM"`. Naknadne izmene i otkazivanje upisanih rezervacija nisu funkcije AI chata.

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

Ako želite da promenite samo naslov sastanka, u istom razgovoru napišite „Promeni naziv sastanka u Pregled sprinta“. Ostali dogovoreni podaci ostaju sačuvani i ne morate ponovo da ih unosite.

Svaka ispravka pre potvrde stvara novi predlog sa novim identifikatorom. Pregledajte ispravljeni predlog i za potvrdu koristite poslednji `draft.id` koji je chat vratio nakon izmene. ID iz prvog odgovora odnosi se na prvobitni predlog.

## Potvrda i odobrenje

**Upisana rezervacija zauzima salu za svoj termin i dok čeka odobrenje (`PENDING`) i nakon odobrenja (`APPROVED`).** U oba slučaja drugi korisnici ne vide salu kao slobodnu za taj termin.

1. **Priprema.** Asistent prikazuje predlog za pregled. Dok čeka vašu potvrdu, predlog nema status rezervacije i ne zauzima salu.
2. **Potvrda preko API-ja.** Kada chat sačuva predlog, odgovor sadrži njegov identifikator u polju `draft.id`. Pregledajte predlog preko `GET /api/ai/drafts/{draftId}`, pa pošaljite `POST /api/ai/drafts/{draftId}/confirm` bez tela zahteva. Ako upis uspe, API vraća rezervaciju sa statusom `PENDING`. Rezervacija zauzima salu i čeka odluku administratora.
3. **Odobrenje administratora.** Status se menja iz `PENDING` u `APPROVED`. Sala ostaje zauzeta za isti termin.

## Nastavak postojećeg razgovora

U API-ju koristite isti `conversationId` za poruke koje pripadaju istom razgovoru. Za novi razgovor koristite novi identifikator. Razgovor može da nastavi nalog kome je dodeljen.

Poruke i predlozi čuvaju se u bazi. Posle restarta isti predlog može da se pregleda i potvrdi dok je važeći. Ispravka stvara novi predlog, pa pri potvrdi koristite poslednji `draft.id` koji je chat vratio.
