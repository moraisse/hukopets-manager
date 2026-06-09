package com.hukopets.controller;

import com.hukopets.service.ImportacaoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.util.concurrent.CompletableFuture;

@Controller
@RequestMapping("/importacao")
@RequiredArgsConstructor
@Slf4j
public class ImportacaoController {

    private final ImportacaoService importacaoService;
    private volatile boolean importacaoEmCurso = false;

    @GetMapping
    public String importacao(Model model) {
        model.addAttribute("emCurso", importacaoEmCurso);
        return "importacao/index";
    }

    @PostMapping("/hofman/iniciar")
    @ResponseBody
    public ResponseEntity<String> iniciarHofman(
            @RequestParam(defaultValue = "1") int paginas) {

        if (importacaoEmCurso) {
            return ResponseEntity.badRequest().body("Importação já em curso");
        }

        importacaoEmCurso = true;
        CompletableFuture.runAsync(() -> {
            try {
                importacaoService.importarHofman(paginas);
            } finally {
                importacaoEmCurso = false;
            }
        });

        return ResponseEntity.ok("Importação iniciada");
    }

    @GetMapping("/progresso")
    @ResponseBody
    public ResponseEntity<?> getProgresso() {
        var progresso = importacaoService.getProgresso();
        if (progresso == null) {
            return ResponseEntity.ok().body("{\"estado\":\"inativo\"}");
        }
        return ResponseEntity.ok(progresso);
    }
}
