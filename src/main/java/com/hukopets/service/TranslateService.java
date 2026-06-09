package com.hukopets.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class TranslateService {

    @Value("${translate.base-url}")
    private String baseUrl;

    @Value("${translate.source-lang}")
    private String sourceLang;

    @Value("${translate.target-lang}")
    private String targetLang;

    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private final WebClient webClient = WebClient.builder().build();

    public String translate(String text) {
        if (text == null || text.isBlank()) return text;

        // Remover HTML para traduzir só texto
        String clean = text.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
        if (clean.isBlank()) return text;

        return cache.computeIfAbsent(clean, this::doTranslate);
    }

    private String doTranslate(String text) {
        try {
            var result = webClient.get()
                .uri(uriBuilder -> uriBuilder
                    .scheme("https")
                    .host("translate.googleapis.com")
                    .path("/translate_a/single")
                    .queryParam("client", "gtx")
                    .queryParam("sl", sourceLang)
                    .queryParam("tl", targetLang)
                    .queryParam("dt", "t")
                    .queryParam("q", text.length() > 4900 ? text.substring(0, 4900) : text)
                    .build())
                .retrieve()
                .bodyToMono(Object.class)
                .block();

            if (result instanceof java.util.List<?> list && !list.isEmpty()) {
                var sentences = (java.util.List<?>) list.get(0);
                StringBuilder sb = new StringBuilder();
                for (Object sentence : sentences) {
                    if (sentence instanceof java.util.List<?> s && !s.isEmpty()) {
                        sb.append(s.get(0));
                    }
                }
                return sb.toString();
            }
        } catch (Exception e) {
            log.warn("Erro ao traduzir: {}", e.getMessage());
        }
        return text;
    }

    public String translateHtml(String html) {
        if (html == null || html.isBlank()) return html;
        String translated = translate(html);
        return "<p>" + translated + "</p>";
    }
}
