package com.hukopets.repository;

import com.hukopets.model.ImportacaoLog;
import com.hukopets.model.Produto;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ImportacaoLogRepository extends JpaRepository<ImportacaoLog, Long> {
    List<ImportacaoLog> findTop10ByOrderByInicioDesc();
    List<ImportacaoLog> findByFornecedorOrderByInicioDesc(Produto.Fornecedor fornecedor);
}
