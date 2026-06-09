package com.hukopets.controller;

import com.hukopets.model.Produto;
import com.hukopets.repository.ProdutoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/produtos")
@RequiredArgsConstructor
public class ProdutosController {

    private final ProdutoRepository produtoRepository;

    @GetMapping
    public String produtos(
            @RequestParam(defaultValue = "") String query,
            @RequestParam(required = false) String fornecedor,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            Model model) {

        Produto.Fornecedor forn = fornecedor != null && !fornecedor.isBlank()
            ? Produto.Fornecedor.valueOf(fornecedor) : null;
        Produto.Status stat = status != null && !status.isBlank()
            ? Produto.Status.valueOf(status) : null;

        var pageable = PageRequest.of(page, 20, Sort.by("atualizadoEm").descending());
        var produtos  = produtoRepository.search(forn, stat, query.isBlank() ? null : query, pageable);

        model.addAttribute("produtos",      produtos);
        model.addAttribute("query",         query);
        model.addAttribute("fornecedor",    fornecedor);
        model.addAttribute("status",        status);
        model.addAttribute("fornecedores",  Produto.Fornecedor.values());
        model.addAttribute("estados",       Produto.Status.values());
        return "produtos/lista";
    }

    @GetMapping("/{id}")
    public String detalhe(@PathVariable Long id, Model model) {
        return produtoRepository.findById(id)
            .map(p -> { model.addAttribute("produto", p); return "produtos/detalhe"; })
            .orElse("redirect:/produtos");
    }
}
