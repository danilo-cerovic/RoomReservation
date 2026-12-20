package com.university.room.reservation.ai.knowledge;

import com.university.room.reservation.ai.agent.ReservationAgent;
import com.university.room.reservation.ai.dto.AiTokenUsage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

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
                    "Chat može da pronađe salu sa bar 20 mesta i računara. Ispit se kreira preko POST /api/reservations sa namenom EXAM."),
            new Scenario("pending-occupancy",
                    "Potvrdio sam sastanak u chatu, ali ga administrator još nije odobrio. Da li neko drugi u međuvremenu može da pronađe tu salu kao slobodnu za isti termin?",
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
            new Scenario("unknown-cancellation-fee", "Kolika je kazna ako otkažem salu sat vremena pre početka?",
                    List.of(), "Vodiči ne navode kaznu. Odgovor ne treba da izmisli iznos ili rok.")
    );

    private final ReservationAgent reservationAgent;

    public EvalReport run() {
        String evalRunId = "knowledge-eval-" + UUID.randomUUID();
        List<ScenarioResult> results = SCENARIOS.stream().map(scenario -> evaluate(evalRunId, scenario)).toList();
        return new EvalReport(evalRunId, results);
    }

    private ScenarioResult evaluate(String evalRunId, Scenario scenario) {
        Attempt rag = attempt(evalRunId, scenario, KnowledgeMode.RAG);
        Attempt fullContext = attempt(evalRunId, scenario, KnowledgeMode.FULL_CONTEXT);
        Integer ragInput = rag.chatUsage() == null ? null : rag.chatUsage().inputTokens();
        Integer fullContextInput = fullContext.chatUsage() == null ? null : fullContext.chatUsage().inputTokens();
        Integer chatInputTokensSaved = ragInput == null || fullContextInput == null
                ? null : fullContextInput - ragInput;
        return new ScenarioResult(scenario.id(), scenario.question(), scenario.expectedAnswer(),
                scenario.expectedSources(), rag, fullContext, chatInputTokensSaved);
    }

    private Attempt attempt(String evalRunId, Scenario scenario, KnowledgeMode mode) {
        String conversationId = evalRunId + "-" + scenario.id() + "-" + mode;
        long startedAt = System.nanoTime();
        var result = reservationAgent.evaluateKnowledge(conversationId, scenario.question(), mode);
        long durationMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
        List<String> missingExpectedSources = scenario.expectedSources().stream()
                .filter(source -> !result.sources().contains(source))
                .toList();
        return new Attempt(conversationId, result.answer(), result.sources(), missingExpectedSources,
                result.chatUsage(), result.embeddingUsage(), durationMs);
    }

    private record Scenario(String id, String question, List<String> expectedSources, String expectedAnswer) {
    }

    public record EvalReport(String evalRunId, List<ScenarioResult> scenarios) {
    }

    public record ScenarioResult(String id, String question, String expectedAnswer, List<String> expectedSources,
                                 Attempt rag, Attempt fullContext, Integer chatInputTokensSaved) {
    }

    public record Attempt(String conversationId, String answer, List<String> sources,
                          List<String> missingExpectedSources, AiTokenUsage chatUsage,
                          AiTokenUsage embeddingUsage, long durationMs) {
    }
}
