package com.hukopets.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hukopets.model.Produto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class HofmanService {

    @Value("${hofman.api.key}")
    private String apiKey;

    @Value("${hofman.api.base-url}")
    private String baseUrl;

    @Value("${hofman.api.locale}")
    private String locale;

    @Value("${hofman.api.per-page}")
    private int perPage;

    private final ObjectMapper objectMapper;
    private final TranslateService translateService;
    private final WebClient webClient = WebClient.builder().build();

    public List<Produto> buscarProdutosComStock(int maxPaginas) {
        log.info("A buscar produtos Hofman...");
        List<Produto> produtos = new ArrayList<>();

        // Primeira página para saber o total
        JsonNode firstPage = fetchPage(1);
        if (firstPage == null) return produtos;

        int lastPage = firstPage.path("meta").path("last_page").asInt(1);
        if (maxPaginas > 0) lastPage = Math.min(lastPage, maxPaginas);

        log.info("Hofman: {} páginas", lastPage);

        // Processar primeira página
        processPage(firstPage, produtos);

        // Restantes em paralelo
        if (lastPage > 1) {
            ExecutorService executor = Executors.newFixedThreadPool(3);
            List<Future<JsonNode>> futures = new ArrayList<>();

            for (int page = 2; page <= lastPage; page++) {
                int p = page;
                futures.add(executor.submit(() -> fetchPage(p)));
            }

            for (Future<JsonNode> future : futures) {
                try {
                    JsonNode page = future.get(30, TimeUnit.SECONDS);
                    if (page != null) processPage(page, produtos);
                } catch (Exception e) {
                    log.error("Erro a processar página Hofman: {}", e.getMessage());
                }
            }
            executor.shutdown();
        }

        log.info("Hofman: {} produtos com stock encontrados", produtos.size());
        return produtos;
    }

    private JsonNode fetchPage(int page) {
        try {
            String url = baseUrl + "/feeds/variants/json?api_key=" + apiKey +
                         "&page=" + page + "&per_page=" + perPage;
            String response = webClient.get()
                .uri(url)
                .header("Locale", locale)
                .retrieve()
                .bodyToMono(String.class)
                .block();
            return objectMapper.readTree(response);
        } catch (Exception e) {
            log.error("Erro a buscar página {} da Hofman: {}", page, e.getMessage());
            return null;
        }
    }

    private void processPage(JsonNode page, List<Produto> produtos) {
        JsonNode data = page.path("data");
        if (!data.isArray()) return;

        for (JsonNode v : data) {
            if (!isValid(v)) continue;

            Produto p = new Produto();
            p.setSku(v.path("article_number").asText());
            p.setEan(v.path("ean").asText());
            p.setMarca(v.path("brand").asText());
            p.setStock(v.path("in_stock").asInt(0));
            p.setFornecedor(Produto.Fornecedor.HOFMAN);
            p.setStatus(Produto.Status.PENDENTE);

            // Nome e descrição originais
            String nomeOriginal = v.path("product_name").asText();
            String descOriginal = v.path("product_full_description").asText();
            if (descOriginal.isBlank()) {
                descOriginal = v.path("product_short_description").asText();
            }
            p.setNomeOriginal(nomeOriginal);
            p.setDescricaoOriginal(descOriginal);

            // Traduzir para PT-PT
            p.setNome(translateService.translate(nomeOriginal));
            p.setDescricao(translateService.translateHtml(descOriginal));

            // Preços
            double precoInc = v.path("price_inc_vat").asDouble(0);
            double precoEx  = v.path("your_price_ex_vat").asDouble(0);
            p.setPrecoVenda(BigDecimal.valueOf(precoInc));
            p.setPrecoFornecedor(BigDecimal.valueOf(precoEx));

            // Categoria
            JsonNode cats = v.path("categories");
            if (cats.isArray() && cats.size() > 0) {
                p.setCategoria(cats.get(cats.size() - 1).asText());
            }

            // Imagens
            JsonNode imgs = v.path("images");
            if (imgs.isArray()) {
                List<String> urls = new ArrayList<>();
                for (JsonNode img : imgs) {
                    urls.add(img.asText());
                }
                try {
                    p.setImagens(objectMapper.writeValueAsString(urls));
                } catch (Exception ignored) {}
            }

            produtos.add(p);
        }
    }

    private boolean isValid(JsonNode v) {
        if (v.path("in_stock").asInt(0) <= 0) return false;
        if (!v.path("is_visible_for_consumers").asBoolean(false)) return false;
        if (v.path("not_suitable_for_sales").asBoolean(false)) return false;

        String desc = v.path("product_short_description").asText("");
        if (desc.toLowerCase().contains("not available in your country")) return false;

        JsonNode countries = v.path("countries");
        if (countries.isArray() && countries.size() > 0) {
            for (JsonNode c : countries) {
                String code = c.asText().toUpperCase();
                if (code.equals("ALL") || code.equals("PT")) return true;
            }
            return false;
        }
        return true;
    }
}
