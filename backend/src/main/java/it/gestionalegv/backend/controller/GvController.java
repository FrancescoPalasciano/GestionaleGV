package it.gestionalegv.backend.controller;

import it.gestionalegv.backend.dto.*;
import it.gestionalegv.backend.security.SecurityUtils;
import it.gestionalegv.backend.exception.InvoiceParseException;
import it.gestionalegv.backend.service.GvService;
import it.gestionalegv.backend.service.IdempotencyService;
import it.gestionalegv.backend.service.LottomaticaInvoiceParser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Controller REST per tutte le operazioni relative ai Gratta e Vinci.
 * Tutti gli endpoint richiedono autenticazione JWT e agiscono sul Tabacchino dell'utente loggato.
 */
@RestController
@RequestMapping("/api/v1/gv")
public class GvController {

    private final GvService gvService;
    private final SecurityUtils securityUtils;
    private final LottomaticaInvoiceParser invoiceParser;
    private final IdempotencyService idempotencyService;

    // Identifica l'operazione: se il client la reinvia (risposta persa, rete instabile) non viene registrata due volte
    private static final String IDEMPOTENCY_HEADER = "Idempotency-Key";

    public GvController(GvService gvService, SecurityUtils securityUtils, LottomaticaInvoiceParser invoiceParser,
                        IdempotencyService idempotencyService) {
        this.gvService = gvService;
        this.securityUtils = securityUtils;
        this.invoiceParser = invoiceParser;
        this.idempotencyService = idempotencyService;
    }

    private ResponseEntity<?> once(Long tabacchinoId, String key, HttpStatus status, Supplier<?> operation) {
        IdempotencyService.Outcome<?> outcome = idempotencyService.runOnce(tabacchinoId, key, operation);
        if (outcome.alreadyApplied()) {
            return ResponseEntity.ok(Map.of("status", "already_applied"));
        }
        return ResponseEntity.status(status).body(outcome.result() != null ? outcome.result() : Map.of("status", "updated"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Fasce di Prezzo
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/price-tiers")
    public ResponseEntity<List<GvPriceTierDTO>> getPriceTiers() {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        return ResponseEntity.ok(gvService.getPriceTiers(tabacchinoId));
    }

    @PostMapping("/price-tiers")
    public ResponseEntity<GvPriceTierDTO> addPriceTier(@Valid @RequestBody GvPriceTierCreateRequest request) {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        GvPriceTierDTO created = gvService.addPriceTier(tabacchinoId, request.getPrice());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/price-tiers/{price}")
    public ResponseEntity<Map<String, String>> deletePriceTier(@PathVariable BigDecimal price) {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        gvService.deletePriceTier(tabacchinoId, price);
        return ResponseEntity.ok(Map.of("message", "Fascia di prezzo eliminata con successo"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Vendite Odierne
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/sales/today")
    public ResponseEntity<List<GvSaleDTO>> getSalesToday() {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        return ResponseEntity.ok(gvService.getSalesToday(tabacchinoId));
    }

    @PostMapping("/sales")
    public ResponseEntity<GvSaleDTO> updateSale(@Valid @RequestBody GvSaleUpdateRequest request) {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        GvSaleDTO updated = gvService.updateSale(tabacchinoId, request.getPrice(), request.getDelta());
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/sales/transaction")
    public ResponseEntity<?> updateSaleAndLog(
            @RequestHeader(value = IDEMPOTENCY_HEADER, required = false) String key,
            @Valid @RequestBody GvSaleTransactionRequest request) {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        return once(tabacchinoId, key, HttpStatus.OK, () -> gvService.updateSaleAndLog(tabacchinoId, request));
    }

    @PostMapping("/sales/reset")
    public ResponseEntity<Map<String, String>> resetSalesToday() {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        gvService.resetSalesToday(tabacchinoId);
        return ResponseEntity.ok(Map.of("message", "Vendite odierne azzerate con successo"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Vincite Odierne
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/winnings/today")
    public ResponseEntity<List<GvWinningDTO>> getWinningsToday() {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        return ResponseEntity.ok(gvService.getWinningsToday(tabacchinoId));
    }

    @PostMapping("/winnings")
    public ResponseEntity<GvWinningDTO> addWinning(@Valid @RequestBody GvWinningCreateRequest request) {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        GvWinningDTO created = gvService.addWinning(tabacchinoId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/winnings/transaction")
    public ResponseEntity<?> addWinningAndLog(
            @RequestHeader(value = IDEMPOTENCY_HEADER, required = false) String key,
            @Valid @RequestBody GvWinningCreateRequest request) {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        return once(tabacchinoId, key, HttpStatus.CREATED, () -> gvService.addWinningWithLog(tabacchinoId, request));
    }

    @DeleteMapping("/winnings/{id}")
    public ResponseEntity<Map<String, String>> deleteWinning(@PathVariable Long id) {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        gvService.deleteWinning(tabacchinoId, id);
        return ResponseEntity.ok(Map.of("message", "Vincita eliminata con successo"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Storico Transazioni
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/transactions/today")
    public ResponseEntity<List<GvTransactionLogDTO>> getTransactionsToday() {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        return ResponseEntity.ok(gvService.getTransactionsToday(tabacchinoId));
    }

    @PostMapping("/transactions")
    public ResponseEntity<GvTransactionLogDTO> logTransaction(@Valid @RequestBody GvTransactionLogCreateRequest request) {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        GvTransactionLogDTO created = gvService.logTransaction(tabacchinoId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/transactions/{id}")
    public ResponseEntity<Map<String, String>> deleteTransaction(@PathVariable Long id) {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        gvService.deleteTransaction(tabacchinoId, id);
        return ResponseEntity.ok(Map.of("message", "Transazione eliminata con successo"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Acquisti / Forniture Settimanali
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/purchases")
    public ResponseEntity<List<GvPurchaseDTO>> getPurchases(@RequestParam(required = false) String period) {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        return ResponseEntity.ok(gvService.getPurchases(tabacchinoId, period));
    }

    @PostMapping("/purchases")
    public ResponseEntity<GvPurchaseDTO> addPurchase(@Valid @RequestBody GvPurchaseCreateRequest request) {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        GvPurchaseDTO created = gvService.addPurchase(tabacchinoId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/purchases/stecca")
    public ResponseEntity<?> updateStecca(
            @RequestHeader(value = IDEMPOTENCY_HEADER, required = false) String key,
            @Valid @RequestBody GvSaleUpdateRequest request) {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        return once(tabacchinoId, key, HttpStatus.OK,
                () -> gvService.addSteccaPurchase(tabacchinoId, request.getPrice(), request.getDelta()));
    }

    @PostMapping("/purchases/singles")
    public ResponseEntity<?> addSinglesPurchase(
            @RequestHeader(value = IDEMPOTENCY_HEADER, required = false) String key,
            @Valid @RequestBody GvSinglesPurchaseRequest request) {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        return once(tabacchinoId, key, HttpStatus.CREATED, () -> gvService.addSinglesPurchase(tabacchinoId, request));
    }

    @PostMapping(value = "/purchases/invoice/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<GvInvoicePreviewDTO> previewInvoice(@RequestParam("file") MultipartFile file) throws IOException {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        byte[] bytes = file.getBytes();
        if (bytes.length < 5 || !new String(bytes, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")) {
            throw new InvoiceParseException("Il file caricato non è un PDF");
        }
        GvInvoicePreviewDTO preview = invoiceParser.parse(bytes, file.getOriginalFilename());
        return ResponseEntity.ok(gvService.markInvoiceImportStatus(tabacchinoId, preview));
    }

    @PostMapping("/purchases/invoice/import")
    public ResponseEntity<?> importInvoice(
            @RequestHeader(value = IDEMPOTENCY_HEADER, required = false) String key,
            @Valid @RequestBody GvInvoiceImportRequest request) {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        return once(tabacchinoId, key, HttpStatus.CREATED, () -> gvService.importInvoice(tabacchinoId, request));
    }

    @DeleteMapping("/purchases/{id}")
    public ResponseEntity<Map<String, String>> deletePurchase(@PathVariable Long id) {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        gvService.deletePurchase(tabacchinoId, id);
        return ResponseEntity.ok(Map.of("message", "Acquisto eliminato con successo"));
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Statistiche Avanzate Gratta e Vinci
    // ─────────────────────────────────────────────────────────────────────────

    @GetMapping("/statistics")
    public ResponseEntity<GvStatisticsDTO> getStatistics(
            @RequestParam(required = false, defaultValue = "day") String period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        Long tabacchinoId = securityUtils.getCurrentTabacchinoId();
        return ResponseEntity.ok(gvService.getStatistics(tabacchinoId, period, date));
    }
}
