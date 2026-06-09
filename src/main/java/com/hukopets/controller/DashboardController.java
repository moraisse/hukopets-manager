package com.hukopets.controller;

import com.hukopets.model.Produto;
import com.hukopets.repository.ImportacaoLogRepository;
import com.hukopets.repository.ProdutoRepository;
import com.hukopets.service.ShopifyService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final ProdutoRepository produtoRepository;
    private final ImportacaoLogRepository logRepository;
    private final ShopifyService shopifyService;

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("totalProdutos",    produtoRepository.count());
        model.addAttribute("totalImportados",  produtoRepository.countByStatus(Produto.Status.IMPORTADO));
        model.addAttribute("totalComStock",    produtoRepository.countComStock());
        model.addAttribute("totalHofman",      produtoRepository.countByFornecedor(Produto.Fornecedor.HOFMAN));
        model.addAttribute("totalBigbuy",      produtoRepository.countByFornecedor(Produto.Fornecedor.BIGBUY));
        model.addAttribute("ultimasImportacoes", logRepository.findTop10ByOrderByInicioDesc());
        model.addAttribute("shopifyStats",     shopifyService.getStats());
        return "dashboard/index";
    }
}
