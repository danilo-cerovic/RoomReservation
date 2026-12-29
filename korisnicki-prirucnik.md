# RoomReservation korisnički priručnik

## Prijava i početak rada

Za razgovor sa asistentom prijavite se svojim nalogom. Chat preuzima identitet iz prijave. U poruci je dovoljno opisati salu ili sastanak koji vam je potreban.

## Podaci potrebni za pretragu slobodnih sala

Za pretragu navedite datum, vreme početka, vreme završetka i broj učesnika. Na primer, „Koja je sala slobodna sutra od 10 do 11 za osam ljudi?“

Rezultat pretrage zavisi od rasporeda u izabranom terminu. Ako možete da pomerite sastanak, zadajte drugi vremenski interval i ponovite pretragu.

## Kapacitet i zauzetost sale

Sala mora da ima bar onoliko mesta koliko ste naveli u pretrazi. Sala sa 12 mesta može da primi grupu od osam ljudi ako je slobodna u traženom intervalu.

Rezervacija zauzima salu čim dobije status `PENDING`. Kada je administrator odobri (`APPROVED`), isti termin ostaje zauzet.

Odbijanje zahteva za salu ne garantuje da je termin sada slobodan. Odbijeni zahtev (`DECLINED`) više ne blokira termin, ali drugi korisnik je možda već rezervisao salu za deo ili ceo termin. Pre nego što se oslonite na taj termin, proverite da li je sala slobodna tokom celog traženog intervala.

## Preklapanje termina

Ako se jedna rezervacija završava tačno kada sledeća počinje, prethodna rezervacija ne blokira novi termin. Ipak, druga rezervacija može da zauzme deo ili ceo novi termin.

Na primer, ako se sastanak završava u 10:15, sledeći može da počne u 10:15 bez pauze jer se termini ne preklapaju. Minimum od 15 minuta odnosi se na trajanje jedne rezervacije. Ako sledeći sastanak traje do 10:45, proverite da li je sala slobodna tokom celog intervala od 10:15 do 10:45.

## Početak, kraj i trajanje rezervacije

Početak i kraj rezervacije proveravaju se zasebno. I za početak i za kraj dozvoljene su vrednosti minuta `00`, `15`, `30` ili `45`. Jedna rezervacija mora da traje najmanje 15 minuta.

Na primer, termin 09:45–10:00 ispunjava oba pravila. Početak je na `45` minuta, kraj na `00` minuta, a rezervacija traje tačno 15 minuta.

## Vrste rezervacija

| Vrsta | Podaci specifični za vrstu |
| --- | --- |
| Nastava | Predmet, semestar i tip nastave |
| Ispit | Predmet, semestar i tip ispita |
| Sastanak | Naziv i opis sastanka |
| Događaj | Naziv i opis događaja |

U aplikaciji izaberite vrstu rezervacije, salu i termin. Zatim unesite podatke za izabranu vrstu rezervacije.

## Šta znače statusi rezervacije

| Status | Značenje |
| --- | --- |
| `PENDING` | Rezervacija je upisana i čeka odluku. |
| `APPROVED` | Rezervacija je odobrena. |
| `DECLINED` | Rezervacija je odbijena. |

Nova rezervacija dobija status `PENDING` i već zauzima salu za taj termin. Dok je rezervacija na čekanju, administrator odlučuje o zahtevu.

- Ako je odobri, status prelazi iz `PENDING` u `APPROVED` i termin ostaje zauzet.
- Ako je odbije, status prelazi iz `PENDING` u `DECLINED` i ta rezervacija više ne blokira termin. Druge rezervacije mogu da zauzmu deo ili ceo termin.

Status možete proveriti u podacima rezervacije.

## Pregled rezervacija

U aplikaciji otvorite pregled rezervacija. Da biste videli rezervacije određene sale, filtrirajte ih po nazivu sale. Za detalje pojedinačne rezervacije otvorite tu rezervaciju.

Rezervacije možete da filtrirate i po vremenu, statusu i nameni. Ako želite da proverite dostupnost sale za novi termin, koristite pretragu slobodnih sala.
