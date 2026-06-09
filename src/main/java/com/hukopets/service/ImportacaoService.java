package com.hukopets.service;

import com.hukopets.model.ImportacaoLog;
import com.hukopets.model.Produto;
import com.hukopets.repository.ImportacaoLogRepository;
import com.hukopets.repository.ProdutoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class ImportacaoService {

    private final HofmanService hofmanService;
    private final ShopifyService shopifyService;
    private final ProdutoRepository produtoRepository;
    private final ImportacaoLogRepository logRepository;

    private final Map<String, Long> collectionCache = new ConcurrentHashMap<>();

    // Estado do progresso actual
    private volatile ImportacaoProgressoDTO progressoActual = null;

    public ImportacaoLog importarHofman(int maxPaginas) {
        ImportacaoLog importLog = new ImportacaoLog();
        importLog.setFornecedor(Produto.Fornecedor.HOFMAN);
        importLog.setEstado(ImportacaoLog.Estado.EM_CURSO);
        logRepository.save(importLog);

        progressoActual = new ImportacaoProgressoDTO("HOFMAN", 0, 0, 0, 0, "A obter produtos...");

        try {
            // 1. Buscar produtos da Hofman
            List<Produto> produtos = hofmanService.buscarProdutosComStock(maxPaginas);
            importLog.setTotalEncontrados(produtos.size());
            progressoActual.setTotal(produtos.size());
            progressoActual.setMensagem("A importar para Shopify...");

            // 2. Obter publication ID
            Optional<String> pubId = shopifyService.getPublicationId();

            // 3. Importar em paralelo (5 workers)
            ExecutorService executor = Executors.newFixedThreadPool(5);
            List<Future<Boolean>> futures = new ArrayList<>();

            for (Produto produto : produtos) {
                futures.add(executor.submit(() -> importarProduto(produto, pubId.orElse(null))));
            }

            int ok = 0, erros = 0;
            for (Future<Boolean> future : futures) {
                try {
                    if (future.get(30, TimeUnit.SECONDS)) {
                        ok++;
                    } else {
                        erros++;
                    }
                } catch (Exception e) {
                    erros++;
                }
                progressoActual.setImportados(ok);
                progressoActual.setErros(erros);
                progressoActual.setProcessados(ok + erros);
            }
            executor.shutdown();

            importLog.setTotalImportados(ok);
            importLog.setTotalErros(erros);
            importLog.setEstado(ImportacaoLog.Estado.CONCLUIDO);
            progressoActual.setMensagem("Concluído: " + ok + " importados, " + erros + " erros");

        } catch (Exception e) {
            log.error("Erro na importação Hofman: {}", e.getMessage(), e);
            importLog.setEstado(ImportacaoLog.Estado.ERRO);
            importLog.setDetalhes(e.getMessage());
            progressoActual.setMensagem("Erro: " + e.getMessage());
        } finally {
            importLog.setFim(LocalDateTime.now());
            logRepository.save(importLog);
        }

        return importLog;
    }

    private boolean importarProduto(Produto produto, String publicationId) {
        try {
            // Verificar se já existe
            if (produtoRepository.findBySku(produto.getSku()).isPresent()) {
                log.debug("Produto {} já existe, a saltar", produto.getSku());
                return true;
            }

            // Criar no Shopify
            Optional<Long> shopifyId = shopifyService.criarProduto(produto);
            if (shopifyId.isEmpty()) return false;

            produto.setShopifyProductId(shopifyId.get());
            produto.setStatus(Produto.Status.IMPORTADO);

            // Publicar
            if (publicationId != null) {
                shopifyService.publicarProduto(shopifyId.get(), publicationId);
            }

            // Adicionar à coleção
            if (produto.getCategoria() != null && !produto.getCategoria().isBlank()) {
                Long colId = collectionCache.computeIfAbsent(
                    produto.getCategoria(),
                    cat -> shopifyService.getOrCreateCollection(cat).orElse(null)
                );
                if (colId != null) {
                    shopifyService.adicionarAColecao(shopifyId.get(), colId);
                }
            }

            // Guardar na BD
            produtoRepository.save(produto);
            return true;

        } catch (Exception e) {
            log.error("Erro a importar produto {}: {}", produto.getSku(), e.getMessage());
            produto.setStatus(Produto.Status.ERRO);
            produtoRepository.save(produto);
            return false;
        }
    }

    public ImportacaoProgressoDTO getProgresso() {
        return progressoActual;
    }

    public record ImportacaoProgressoDTO(
        String fornecedor,
        int total,
        int processados,
        int importados,
        int erros,
        String mensagem
    ) {
        public ImportacaoProgressoDTO(String fornecedor, int total, int processados,
                                       int importados, int erros, String mensagem) {
            this.fornecedor = fornecedor;
            this.total = total;
            this.processados = processados;
            this.importados = importados;
            this.erros = erros;
            this.mensagem = mensagem;
        }

        void setTotal(int v) {}
        void setProcessados(int v) {}
        void setImportados(int v) {}
        void setErros(int v) {}
        void setMensagem(String v) {}
    }
}
