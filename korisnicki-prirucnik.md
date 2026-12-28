# RoomReservation korisnički priručnik

## Prijava i početak rada

Za razgovor sa asistentom prijavite se svojim nalogom. Chat preuzima identitet iz prijave. U poruci je dovoljno opisati salu ili sastanak koji vam je potreban.

Ako koristite API, prijava se šalje na `POST /api/auth/login`. Dobijeni token se prosleđuje u zaglavlju `Authorization: Bearer <token>` pri pozivu chata.

## Podaci potrebni za pretragu slobodnih sala

Za pretragu navedite datum, vreme početka, vreme završetka i broj učesnika. Na primer, „Koja je sala slobodna sutra od 10 do 11 za osam ljudi?“

Rezultat pretrage zavisi od rasporeda u izabranom terminu. Ako možete da pomerite sastanak, zadajte drugi vremenski interval i ponovite pretragu.

## Kapacitet i zauzetost sale

Sala mora da ima bar onoliko mesta koliko ste naveli u pretrazi. Sala sa 12 mesta može da primi grupu od osam ljudi ako je slobodna u traženom intervalu.

Rezervacije koje čekaju odluku (`PENDING`) i odobrene rezervacije (`APPROVED`) zauzimaju salu tokom svog termina. Odbijene rezervacije (`DECLINED`) se pri pretrazi ne računaju kao zauzeće.

## Preklapanje termina

Dve rezervacije iste sale mogu da se nadovežu bez pauze. Ako se prvi sastanak završava u 10:15, drugi može da počne tačno u 10:15. Ta dva termina se ne preklapaju.

Za sastanak od 10:15 do 10:45 posebno proverite da li je sala slobodna tokom celog tog intervala. Neka druga rezervacija može da zauzme deo termina.

## Početak, kraj i trajanje rezervacije

Svaka rezervacija mora da traje najmanje 15 minuta, računajući od njenog početka do njenog kraja. Početak i kraj moraju biti na četvrt sata, npr. 10:00, 10:15, 10:30 ili 10:45.

Termin od 10:15 do 10:45 ispunjava pravilo o trajanju i granicama termina. Interval od 10:10 do 10:40 traje dovoljno dugo, ali oba vremena treba uskladiti sa četvrt sata.

## Vrste rezervacija

| Vrsta | Podaci specifični za vrstu |
| --- | --- |
| Nastava | Predmet, semestar i tip nastave |
| Ispit | Predmet, semestar i tip ispita |
| Sastanak | Naziv i opis sastanka |
| Događaj | Naziv i opis događaja |

Pored podataka za izabranu vrstu, pri kreiranju se navode sala i termin.

Rezervaciju kreirate preko `POST /api/reservations` uz odgovarajuću namenu u polju `reservationPurpose`.

## Šta znače statusi rezervacije

| Status | Značenje |
| --- | --- |
| `PENDING` | Rezervacija je upisana i čeka odluku. |
| `APPROVED` | Rezervacija je odobrena. |
| `DECLINED` | Rezervacija je odbijena. |

Nova rezervacija dobija status `PENDING`. Administrator može da je odobri ili odbije. Status se može proveriti u podacima rezervacije.

## Pregled rezervacija

Ako koristite API, za pojedinačnu rezervaciju koristite `GET /api/reservations/{id}`. Za pregled rezervacija vezanih za jednu salu koristite `GET /api/reservations/rooms/{id}`, uz ID sale.

Opšti pregled na `GET /api/reservations` podržava filtere prema nazivu sale, vremenu, statusu i nameni rezervacije. Pretraga slobodnih sala dostupna je na `GET /api/rooms/available`.
