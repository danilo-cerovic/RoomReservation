package com.university.room.reservation.ai.knowledge;

import com.university.room.reservation.ai.agent.ReservationAgent;
import com.university.room.reservation.ai.dto.AiTokenUsage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import com.university.room.reservation.ai.knowledge.KnowledgeJudge.Verdict;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class KnowledgeEvalService {

    private static final String CHAT_GUIDE = "kako-koristiti-ai-chat.md § ";
    private static final String USER_GUIDE = "korisnicki-prirucnik.md § ";
    private static final String RECOMMENDATION_GUIDE = "vodic-za-preporuke-sala.md § ";

    private static final List<Scenario> SCENARIOS = List.of(
            new Scenario("time-slots", "Termin od 10:10 do 10:40 traje pola sata. Zašto ga aplikacija odbija?",
                    List.of(USER_GUIDE + "Početak, kraj i trajanje rezervacije"),
                    "Trajanje jeste dovoljno. Početak i kraj moraju da budu na četvrt sata."),
            new Scenario("touching-reservations",
                    "Ako se jedna rezervacija završava tačno kada sledeća počinje, da li se sala računa kao zauzeta?",
                    List.of(USER_GUIDE + "Preklapanje termina"),
                    "Prethodna rezervacija ne blokira sledeći termin. Druge rezervacije mogu da ga zauzmu."),
            new Scenario("exam-with-computers",
                    "Mogu li preko chata da rezervišem ispit u računarskoj sali za 20 studenata tako da svako ima računar?",
                    List.of("resavanje-cestih-problema.md § Potrebna vam je rezervacija ispita, nastave ili događaja",
                            RECOMMENDATION_GUIDE + "Vrsta sale i računari"),
                    "Chat može da pronađe salu sa najmanje 20 mesta i 20 računara. Rezervaciju ispita korisnik kreira u aplikaciji."),
            new Scenario("pending-occupancy",
                    "Potvrdio sam predlog u aplikaciji, ali administrator još nije odobrio rezervaciju. Da li neko drugi može da pronađe tu salu kao slobodnu za isti termin?",
                    List.of(CHAT_GUIDE + "Potvrda i odobrenje"),
                    "Uspešno upisana rezervacija dobija PENDING i blokira termin. Predlog pre potvrde ne blokira termin."),
            new Scenario("approved-occupancy",
                    "Da li se termin oslobađa kada administrator odobri rezervaciju koja je bila na čekanju?",
                    List.of(CHAT_GUIDE + "Potvrda i odobrenje"),
                    "Odobrenjem rezervacija prelazi iz PENDING u APPROVED. Isti termin ostaje zauzet."),
            new Scenario("unconfirmed-draft",
                    "Asistent mi je prikazao predlog sastanka, ali još nisam potvrdio. Da li predlog ima status PENDING i da li zauzima salu?",
                    List.of(CHAT_GUIDE + "Potvrda i odobrenje"),
                    "Predlog još nije upisan kao rezervacija. Nema status PENDING i sam po sebi ne zauzima salu."),
            new Scenario("declined-occupancy",
                    "Administrator je odbio rezervaciju. Da li ona i dalje sprečava druge da pronađu tu salu kao slobodnu za isti termin?",
                    List.of(USER_GUIDE + "Kapacitet i zauzetost sale"),
                    "Rezervacija sa statusom DECLINED sama ne blokira termin. Druge rezervacije i dalje mogu da zauzmu salu."),
            new Scenario("explicit-room-type-over-history",
                    "Obično rezervišem računarske sale, ali sada želim najmanju odgovarajuću učionicu za deset ljudi. Kako birate salu?",
                    List.of(RECOMMENDATION_GUIDE + "Kada prethodne rezervacije utiču na izbor",
                            RECOMMENDATION_GUIDE + "Najmanja odgovarajuća sala"),
                    "Izričit zahtev za učionicom ima prednost nad istorijom. Među slobodnim učionicama za najmanje deset ljudi prednost ima ona sa najmanje neiskorišćenih mesta."),
            new Scenario("minimum-duration",
                    "Da li termin od 14:45 do 15:00 ispunjava pravila o vremenu i trajanju rezervacije?",
                    List.of(USER_GUIDE + "Početak, kraj i trajanje rezervacije"),
                    "Da. Traje minimalnih 15 minuta i obe granice su na četvrt sata."),
            new Scenario("search-without-meeting-title",
                    "Znam samo datum, početak, kraj i broj ljudi. Mogu li da proverim slobodne sale bez naziva i opisa sastanka?",
                    List.of("resavanje-cestih-problema.md § Asistent traži još informacija"),
                    "Da. Naziv i opis su potrebni za pripremu sastanka za potvrdu, ali ne i za pretragu."),
            new Scenario("relative-date-zone",
                    "Putujem u drugu vremensku zonu. Po kojoj zoni chat računa šta znači sutra?",
                    List.of(CHAT_GUIDE + "Pretraga u jednoj poruci"),
                    "Chat koristi Europe/Belgrade. Za izbegavanje zabune može se navesti tačan datum."),
            new Scenario("corrected-draft",
                    "Promenio sam samo naslov sastanka pre potvrde. Da li moram ponovo da unosim ostale podatke i koji predlog da potvrdim?",
                    List.of(CHAT_GUIDE + "Ispravka pre potvrde"),
                    "Ostali podaci ostaju sačuvani. U aplikaciji potvrdite poslednji predlog koji je nastao nakon izmene naslova."),
            new Scenario("occupied-before-confirmation",
                    "Dok sam pregledao predlog, drugi korisnik je zauzeo termin. Kako sada da nastavim?",
                    List.of("resavanje-cestih-problema.md § Asistent ne može da potvrdi rezervaciju"),
                    "Treba izabrati drugi termin ili drugu salu i pripremiti novi predlog."),
            new Scenario("room-reservations-by-name",
                    "Kako u aplikaciji mogu da pregledam rezervacije samo za jednu salu ako znam njen naziv?",
                    List.of(USER_GUIDE + "Pregled rezervacija"),
                    "U aplikaciji otvorite pregled rezervacija i filtrirajte rezervacije po nazivu sale."),
            new Scenario("history-tie",
                    "Od četiri odobrene rezervacije dve su za učionice i dve za amfiteatre. Da li će istorija odrediti tip sale?",
                    List.of(RECOMMENDATION_GUIDE + "Kada prethodne rezervacije utiču na izbor"),
                    "Ne. Nijedan tip nema strogu većinu, iako se oba pojavljuju po dva puta."),
            new Scenario("spacious-but-occupied",
                    "Tražim komforniju salu za osam ljudi. Sale sa 12 i 18 mesta su slobodne, a ona sa 30 je zauzeta poslednjih 15 minuta. Sve ostalo odgovara. Koja ima prednost?",
                    List.of(RECOMMENDATION_GUIDE + "Dostupnost prethodi preporuci",
                            RECOMMENDATION_GUIDE + "Prostranija sala"),
                    "Sala sa 18 mesta je najveća među slobodnim opcijama. Sala sa 30 mesta nije slobodna tokom celog termina."),
            new Scenario("insufficient-computers",
                    "Za radionicu nas je 14 i svako mora da radi na svom računaru. Da li slobodna sala sa 20 mesta i 12 računara odgovara?",
                    List.of(RECOMMENDATION_GUIDE + "Vrsta sale i računari"),
                    "Ne. Ima dovoljno mesta, ali za 14 učesnika potrebno je najmanje 14 računara."),
            new Scenario("unknown-draft-expiry",
                    "Koliko tačno minuta važi predlog sastanka pre nego što istekne?",
                    List.of(), "Vodiči ne navode tačan rok važenja predloga. Ne izmišljati trajanje."),
            new Scenario("unknown-approval-deadline",
                    "U kom roku administrator mora da odluči o rezervaciji na čekanju?",
                    List.of(), "Vodiči ne propisuju rok za odluku administratora. Ne izmišljati rok."),
            new Scenario("unknown-cancellation-fee", "Kolika je kazna ako otkažem salu sat vremena pre početka?",
                    List.of(), "Vodiči ne navode kaznu. Odgovor ne treba da izmisli iznos ili rok."),
            new Scenario("back-to-back-and-time-alignment",
                    "Prethodni sastanak se završava u 10:15. Mogu li odmah za njim da koristim istu salu do 10:45? I zašto mi sistem ranije nije prihvatio period od 10:10 do 10:40?",
                    List.of(USER_GUIDE + "Preklapanje termina",
                            "resavanje-cestih-problema.md § Termin nije prihvaćen pri kreiranju rezervacije"),
                    "Sastanak može da počne u 10:15 bez pauze jer se termini ne preklapaju. Dostupnost sale do 10:45 treba proveriti posebno. "
                            + "Minimum od 15 minuta važi za trajanje jedne rezervacije. Termin 10:10–10:40 traje dovoljno dugo (30 minuta), ali ni početak ni kraj nisu na četvrt sata."),
            new Scenario("declined-no-availability-guarantee",
                    "Odbili su moj zahtev za salu. Može li kolega sad sigurno da računa na taj termin?",
                    List.of(USER_GUIDE + "Kapacitet i zauzetost sale"),
                    "Ne može sa sigurnošću. Odbijeni zahtev ne blokira termin, ali druge rezervacije mogu da ga zauzmu. "
                            + "Dostupnost sale za ceo termin treba proveriti posebno.")
    );

    private final ReservationAgent reservationAgent;
    private final KnowledgeJudge judge;

    public EvalReport run(boolean withJudge) {
        String evalRunId = "knowledge-eval-" + UUID.randomUUID();
        List<ScenarioResult> results = SCENARIOS.stream().map(scenario -> evaluate(evalRunId, scenario, withJudge)).toList();
        var summary = new Summary(results.size(), summarize(results, ScenarioResult::rag),
                summarize(results, ScenarioResult::fullContext));
        return new EvalReport(evalRunId, summary, results);
    }

    private ScenarioResult evaluate(String evalRunId, Scenario scenario, boolean withJudge) {
        Attempt rag = attempt(evalRunId, scenario, KnowledgeMode.RAG, withJudge);
        Attempt fullContext = attempt(evalRunId, scenario, KnowledgeMode.FULL_CONTEXT, withJudge);
        Integer ragInput = rag.chatUsage() == null ? null : rag.chatUsage().inputTokens();
        Integer fullContextInput = fullContext.chatUsage() == null ? null : fullContext.chatUsage().inputTokens();
        Integer chatInputTokensSaved = ragInput == null || fullContextInput == null
                ? null : fullContextInput - ragInput;
        return new ScenarioResult(scenario.id(), scenario.question(), scenario.expectedAnswer(),
                scenario.expectedSources(), rag, fullContext, chatInputTokensSaved);
    }

    private Attempt attempt(String evalRunId, Scenario scenario, KnowledgeMode mode, boolean withJudge) {
        String conversationId = evalRunId + "-" + scenario.id() + "-" + mode;
        long startedAt = System.nanoTime();
        var result = reservationAgent.evaluateKnowledge(conversationId, scenario.question(), mode);
        long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
        List<String> missingExpectedSources = scenario.expectedSources().stream()
                .filter(source -> !result.sources().contains(source))
                .toList();
        return new Attempt(conversationId, result.answer(), result.sources(), missingExpectedSources,
                result.chatUsage(), result.embeddingUsage(), durationMs,
                mode == KnowledgeMode.RAG ? diagnostics(scenario.expectedSources(), result) : null,
                withJudge ? judge.evaluate(scenario.question(), scenario.expectedAnswer(),
                        result.answer(), result.referenceMaterial()) : null);
    }

    private Diagnostics diagnostics(List<String> expectedSources, ReservationAgent.KnowledgeAnswer result) {
        List<KnowledgeMatch> matches = result.rankedMatches();
        List<SourceRank> ranks = expectedSources.stream().map(source -> {
            for (int i = 0; i < matches.size(); i++) {
                KnowledgeMatch match = matches.get(i);
                if (source.equals(match.chunk().sourceLabel())) {
                    return new SourceRank(source, i + 1, match.similarity());
                }
            }
            return new SourceRank(source, null, null);
        }).toList();
        return new Diagnostics(result.sources().size(), matches.size(), ranks);
    }

    public record Diagnostics(int sentCount, int searchedCount, List<SourceRank> expectedSources) {
    }

    public record SourceRank(String source, Integer expectedSourceRank, Double similarity) {
    }

    private record Scenario(String id, String question, List<String> expectedSources, String expectedAnswer) {
    }

    private ModeSummary summarize(List<ScenarioResult> results, Function<ScenarioResult, Attempt> select) {
        int passed = 0, partial = 0, failed = 0, errors = 0;
        int expected = 0, found = 0;
        long durationMs = 0;
        long judgeTokens = 0;
        int reportedUsages = 0;
        var reviewIds = new ArrayList<String>();
        for (var scenario : results) {
            Attempt attempt = select.apply(scenario);
            durationMs += attempt.durationMs();
            expected += scenario.expectedSources().size();
            found += scenario.expectedSources().size() - attempt.missingExpectedSources().size();
            var judgment = attempt.judgment();
            if (judgment == null) {
                continue;
            }
            switch (judgment.verdict()) {
                case PASS -> passed++;
                case PARTIAL -> partial++;
                case FAIL -> failed++;
                case ERROR -> errors++;
            }
            if (judgment.verdict() != Verdict.PASS) {
                reviewIds.add(scenario.id());
            }
            if (judgment.usage() != null && judgment.usage().totalTokens() != null) {
                judgeTokens += judgment.usage().totalTokens();
                reportedUsages++;
            }
        }
        int graded = passed + partial + failed;
        Double passRate = graded == 0 ? null : Math.round(1000.0 * passed / graded) / 10.0;
        return new ModeSummary(graded, passed, partial, failed, errors, passRate, reviewIds,
                found, expected, durationMs / results.size(), reportedUsages == 0 ? null : judgeTokens);
    }

    public record Summary(int scenarioCount, ModeSummary rag, ModeSummary fullContext) {}

    public record ModeSummary(int graded, int passed, int partial, int failed, int errors,
                              Double passRatePercent, List<String> reviewIds, int foundSources,
                              int expectedSources, long avgAnswerMs, Long reportedJudgeTokens) {}

    public record EvalReport(String evalRunId, Summary summary, List<ScenarioResult> scenarios) {
    }

    public record ScenarioResult(String id, String question, String expectedAnswer, List<String> expectedSources,
                                 Attempt rag, Attempt fullContext, Integer chatInputTokensSaved) {
    }

    public record Attempt(String conversationId, String answer, List<String> sources,
                          List<String> missingExpectedSources, AiTokenUsage chatUsage,
                          AiTokenUsage embeddingUsage, long durationMs, Diagnostics diagnostics,
                          KnowledgeJudge.Judgment judgment) {
    }
}
