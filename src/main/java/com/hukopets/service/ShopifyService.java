package com.hukopets.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.hukopets.model.Produto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import java.util.*;

@Service
@Slf4j
@RequiredArgsConstructor
public class ShopifyService {

    @Value("${shopify.store}")
    private String store;

    @Value("${shopify.token}")
    private String token;

    @Value("${shopify.api-version}")
    private String apiVersion;

    private final ObjectMapper objectMapper;
    private WebClient webClient;

    private WebClient getClient() {
        if (webClient == null) {
            webClient = WebClient.builder()
                .baseUrl("https://" + store + "/admin/api/" + apiVersion)
                .defaultHeader("X-Shopify-Access-Token", token)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
        }
        return webClient;
    }

    public Optional<String> getPublicationId() {
        try {
            String response = getClient().get()
                .uri("/publications.json")
                .retrieve()
                .bodyToMono(String.class)
                .block();

            JsonNode root = objectMapper.readTree(response);
            for (JsonNode pub : root.path("publications")) {
                String name = pub.path("name").asText("").toLowerCase();
                if (name.contains("online") || name.contains("loja")) {
                    return Optional.of(pub.path("id").asText());
                }
            }
        } catch (Exception e) {
            log.error("Erro a obter publication ID: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public Optional<Long> criarProduto(Produto produto) {
        try {
            ObjectNode root    = objectMapper.createObjectNode();
            ObjectNode product = root.putObject("product");

            product.put("title",  produto.getNome());
            product.put("body_html", produto.getDescricao() != null ? produto.getDescricao() : "");
            product.put("vendor", produto.getMarca() != null ? produto.getMarca() : "");
            product.put("status", "active");
            product.put("tags",   "Hofman," + produto.getSku());

            // Variante
            ArrayNode variants = product.putArray("variants");
            ObjectNode variant  = variants.addObject();
            variant.put("sku",                  produto.getSku());
            variant.put("barcode",              produto.getEan() != null ? produto.getEan() : "");
            variant.put("price",                produto.getPrecoVenda().toString());
            variant.put("inventory_management", "shopify");
            variant.put("inventory_policy",     "deny");
            variant.put("inventory_quantity",   produto.getStock());

            // Imagens
            if (produto.getImagens() != null && !produto.getImagens().isBlank()) {
                ArrayNode images = product.putArray("images");
                List<String> urls = objectMapper.readValue(produto.getImagens(),
                    objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
                for (String url : urls) {
                    ObjectNode img = images.addObject();
                    img.put("src", url);
                    img.put("alt", produto.getNome());
                }
            }

            String response = getClient().post()
                .uri("/products.json")
                .bodyValue(root.toString())
                .retrieve()
                .bodyToMono(String.class)
                .block();

            JsonNode result = objectMapper.readTree(response);
            long productId  = result.path("product").path("id").asLong();

            if (productId > 0) {
                return Optional.of(productId);
            }
        } catch (Exception e) {
            log.error("Erro a criar produto {} no Shopify: {}", produto.getSku(), e.getMessage());
        }
        return Optional.empty();
    }

    public void publicarProduto(long productId, String publicationId) {
        try {
            String body = "{\"publish\":{\"publication_id\":" + publicationId + "}}";
            getClient().post()
                .uri("/products/" + productId + "/publications.json")
                .bodyValue(body)
                .retrieve()
                .bodyToMono(String.class)
                .block();
        } catch (Exception e) {
            log.warn("Erro a publicar produto {}: {}", productId, e.getMessage());
        }
    }

    public Optional<Long> getOrCreateCollection(String title) {
        try {
            // Verificar se existe
            String response = getClient().get()
                .uri("/custom_collections.json?title=" + title.replace(" ", "+") + "&limit=1")
                .retrieve()
                .bodyToMono(String.class)
                .block();

            JsonNode root = objectMapper.readTree(response);
            JsonNode cols = root.path("custom_collections");
            if (cols.isArray() && cols.size() > 0) {
                return Optional.of(cols.get(0).path("id").asLong());
            }

            // Criar nova
            String body = "{\"custom_collection\":{\"title\":\"" + title + "\",\"published\":true}}";
            String created = getClient().post()
                .uri("/custom_collections.json")
                .bodyValue(body)
                .retrieve()
                .bodyToMono(String.class)
                .block();

            long colId = objectMapper.readTree(created).path("custom_collection").path("id").asLong();
            return colId > 0 ? Optional.of(colId) : Optional.empty();

        } catch (Exception e) {
            log.error("Erro a criar coleção {}: {}", title, e.getMessage());
            return Optional.empty();
        }
    }

    public void adicionarAColecao(long productId, long collectionId) {
        try {
            String body = "{\"collect\":{\"product_id\":" + productId +
                          ",\"collection_id\":" + collectionId + "}}";
            getClient().post()
                .uri("/collects.json")
                .bodyValue(body)
                .retrieve()
                .bodyToMono(String.class)
                .block();
        } catch (Exception e) {
            log.warn("Erro a adicionar produto {} à coleção {}: {}", productId, collectionId, e.getMessage());
        }
    }

    public Map<String, Object> getStats() {
        Map<String, Object> stats = new HashMap<>();
        try {
            String response = getClient().get()
                .uri("/products/count.json")
                .retrieve()
                .bodyToMono(String.class)
                .block();
            stats.put("totalProdutos", objectMapper.readTree(response).path("count").asInt());
        } catch (Exception e) {
            stats.put("totalProdutos", 0);
        }
        return stats;
    }
}
