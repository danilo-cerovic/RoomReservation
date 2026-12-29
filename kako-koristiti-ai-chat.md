# Kako koristiti AI chat u RoomReservation

## Šta možete da zatražite u chatu

Asistent može da pronađe i preporuči slobodnu salu za sastanak, ispit, nastavu ili događaj. Predloge rezervacija priprema samo za sastanke.

Rezervaciju sastanka kreirate kada potvrdite predlog u aplikaciji. Preko chata ne možete da menjate ni otkazujete već upisane rezervacije.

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

Svaka ispravka stvara novi predlog. U aplikaciji pregledajte i potvrdite poslednji predlog koji ste dobili nakon izmene.

## Potvrda i odobrenje

Predlog sastanka možete da izmenite u razgovoru u kojem je nastao. Potvrđujete ga u aplikaciji.

1. **Pregled predloga.** Dok ne potvrdite predlog, on nema status `PENDING` i ne zauzima salu. Drugi korisnik može da zauzme termin dok pregledate predlog.
2. **Vaša potvrda u aplikaciji.** Proverite salu, termin i podatke o sastanku. Ako ste menjali predlog, potvrdite samo poslednju verziju.
3. **Čekanje odluke administratora (`PENDING`).** Čim aplikacija uspešno upiše rezervaciju, ona dobija status `PENDING` i zauzima salu za taj termin.
4. **Odluka administratora.** Odobrenjem se status menja iz `PENDING` u `APPROVED`, a termin ostaje zauzet. Ako administrator odbije rezervaciju (`DECLINED`), ona prestaje da blokira termin. Pre nove rezervacije proverite dostupnost sale za ceo termin jer ga druga rezervacija može zauzeti.

## Nastavak postojećeg razgovora

Da biste nastavili razgovor, prijavite se istim nalogom i otvorite taj razgovor. Ako želite da počnete iznova, pokrenite novi razgovor.

Aplikacija čuva poruke i predloge. I posle ponovnog pokretanja aplikacije možete da pregledate i potvrdite poslednji predlog dok je važeći.
