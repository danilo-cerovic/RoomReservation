# Kako RoomReservation preporučuje sale

## Dostupnost prethodi preporuci

Asistent prvo traži sale koje su slobodne tokom celog traženog intervala i imaju dovoljno mesta. Nakon toga servis primenjuje kriterijume kao što su vrsta sale i broj računara, pa rangira preostale sale.

Recimo da tražite salu za osam ljudi i da postoje dve slobodne sale sa 10 i 24 mesta. Ako obe ispunjavaju ostale uslove, konačan redosled zavisi od toga da li želite najmanju odgovarajuću ili prostraniju salu.

## Najmanja odgovarajuća sala

Podrazumevano, od sala koje ispunjavaju uslove preporučuje se ona koja ima najmanje neiskorišćenih mesta. Isto važi kada izričito tražite „najmanju odgovarajuću salu“.

U primeru sa osam učesnika i slobodnim salama sa 10 i 24 mesta, sala sa 10 mesta ostavlja dva slobodna mesta i ima prednost.

## Prostranija sala

Kada tražite „prostraniju“ ili „komforniju“ salu, prednost ima najveća po kapacitetu među opcijama koje ispunjavaju kriterijume.

U primeru sa salama za 10 i 24 osobe, prostranija opcija je sala sa 24 mesta. Ako je zauzeta u traženom terminu, poređenje se vrši među preostalim slobodnim opcijama.

## Vrsta sale i računari

Aplikacija razlikuje učionicu, računarsku salu i amfiteatar. U poruci možete izričito navesti željenu vrstu.

Ako vam je potreban bar jedan računar, navedite to u zahtevu. Za scenario „računar za svakog učesnika“, sala za osam ljudi mora imati najmanje osam računara i najmanje osam mesta. Sala sa 12 mesta i šest računara ispunjava uslov kapaciteta, ali ne i uslov po jednog računara.

## Kada prethodne rezervacije utiču na izbor

Ako u trenutnom zahtevu nije naveden tip sale, aplikacija može da ga izvede iz najviše pet odobrenih rezervacija prijavljenog korisnika. Tip se koristi kada se pojavljuje u strogoj većini posmatranih rezervacija i najmanje dva puta.

Na primer, tri računarske sale među pet odobrenih rezervacija čine većinu. Dve računarske sale i dve učionice među četiri odobrene rezervacije ne daju većinu. Izričit zahtev za učionicom ima prednost nad prethodnom sklonošću ka računarskim salama.

## Razlog preporuke i alternative

Preporuka može da sadrži razlog vezan za kapacitet, traženu vrstu sale ili broj računara. Ostale opcije koje ispunjavaju kriterijume mogu se prikazati kao alternative.

Ako je ponuđena samo jedna odgovarajuća sala, nema drugih opcija koje zadovoljavaju iste uslove u tom terminu. Za širi izbor možete promeniti termin ili ublažiti kriterijum koji vam je fleksibilan.
