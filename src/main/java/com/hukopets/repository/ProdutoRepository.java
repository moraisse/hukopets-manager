package com.hukopets.repository;

import com.hukopets.model.Produto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    Optional<Produto> findBySku(String sku);

    Page<Produto> findByFornecedor(Produto.Fornecedor fornecedor, Pageable pageable);

    Page<Produto> findByStatus(Produto.Status status, Pageable pageable);

    @Query("SELECT p FROM Produto p WHERE " +
           "(:fornecedor IS NULL OR p.fornecedor = :fornecedor) AND " +
           "(:status IS NULL OR p.status = :status) AND " +
           "(:query IS NULL OR LOWER(p.nome) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :query, '%')))")
    Page<Produto> search(
        @Param("fornecedor") Produto.Fornecedor fornecedor,
        @Param("status") Produto.Status status,
        @Param("query") String query,
        Pageable pageable
    );

    long countByFornecedor(Produto.Fornecedor fornecedor);
    long countByStatus(Produto.Status status);

    @Query("SELECT COUNT(p) FROM Produto p WHERE p.stock > 0")
    long countComStock();
}
