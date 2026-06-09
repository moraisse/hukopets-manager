package com.hukopets.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "importacao_logs")
@Data
@NoArgsConstructor
public class ImportacaoLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private Produto.Fornecedor fornecedor;

    private Integer totalEncontrados;
    private Integer totalImportados;
    private Integer totalErros;

    @Column(columnDefinition = "TEXT")
    private String detalhes;

    @Enumerated(EnumType.STRING)
    private Estado estado = Estado.EM_CURSO;

    private LocalDateTime inicio;
    private LocalDateTime fim;

    @PrePersist
    protected void onCreate() {
        inicio = LocalDateTime.now();
    }

    public enum Estado {
        EM_CURSO, CONCLUIDO, ERRO
    }
}
