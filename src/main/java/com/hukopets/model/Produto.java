package com.hukopets.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "produtos")
@Data
@NoArgsConstructor
public class Produto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String sku;

    @Column(nullable = false)
    private String nome;

    @Column(columnDefinition = "TEXT")
    private String nomeOriginal;

    @Column(columnDefinition = "TEXT")
    private String descricao;

    @Column(columnDefinition = "TEXT")
    private String descricaoOriginal;

    private String ean;
    private String marca;
    private String categoria;

    @Column(precision = 10, scale = 2)
    private BigDecimal precoFornecedor;

    @Column(precision = 10, scale = 2)
    private BigDecimal precoVenda;

    private Integer stock;

    @Column(columnDefinition = "TEXT")
    private String imagens; // JSON array de URLs

    @Enumerated(EnumType.STRING)
    private Fornecedor fornecedor;

    private Long shopifyProductId;

    @Enumerated(EnumType.STRING)
    private Status status = Status.PENDENTE;

    private LocalDateTime criadoEm;
    private LocalDateTime atualizadoEm;

    @PrePersist
    protected void onCreate() {
        criadoEm = LocalDateTime.now();
        atualizadoEm = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        atualizadoEm = LocalDateTime.now();
    }

    public enum Fornecedor {
        HOFMAN, BIGBUY, PRODAC, MANUAL
    }

    public enum Status {
        PENDENTE, IMPORTADO, ERRO, ARQUIVADO
    }
}
