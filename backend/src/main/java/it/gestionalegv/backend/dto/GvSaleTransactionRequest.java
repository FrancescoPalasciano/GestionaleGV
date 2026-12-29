package it.gestionalegv.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Pattern;
import java.math.BigDecimal;

public class GvSaleTransactionRequest {

    @NotNull(message = "Il prezzo è obbligatorio")
    @DecimalMin(value = "0.01", message = "Il prezzo deve essere maggiore di zero")
    @DecimalMax(value = "1000", message = "Il prezzo è troppo alto")
    @Digits(integer = 4, fraction = 2, message = "Il prezzo può avere al massimo due decimali")
    private BigDecimal price;

    @NotNull(message = "Il delta quantità è obbligatorio")
    @Min(value = -1000, message = "Quantità troppo alta")
    @Max(value = 1000, message = "Quantità troppo alta")
    private Integer delta;

    @Pattern(regexp = "^([01]\\d|2[0-3]):[0-5]\\d$", message = "Orario non valido")
    private String timeRecorded;

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Integer getDelta() { return delta; }
    public void setDelta(Integer delta) { this.delta = delta; }
    public String getTimeRecorded() { return timeRecorded; }
    public void setTimeRecorded(String timeRecorded) { this.timeRecorded = timeRecorded; }
}
