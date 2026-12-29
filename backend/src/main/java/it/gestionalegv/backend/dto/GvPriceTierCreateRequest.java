package it.gestionalegv.backend.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public class GvPriceTierCreateRequest {

    @NotNull(message = "Il prezzo della fascia è obbligatorio")
    @DecimalMin(value = "0.01", message = "Il prezzo deve essere maggiore di zero")
    @DecimalMax(value = "1000", message = "Il prezzo è troppo alto")
    @Digits(integer = 4, fraction = 2, message = "Il prezzo può avere al massimo due decimali")
    private BigDecimal price;

    public GvPriceTierCreateRequest() {
    }

    public GvPriceTierCreateRequest(BigDecimal price) {
        this.price = price;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }
}
