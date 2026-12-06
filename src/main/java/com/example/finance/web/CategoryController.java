package com.example.finance.web;

import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.finance.form.CategoryForm;
import com.example.finance.service.LedgerService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/categories")
public class CategoryController {

    private final LedgerService ledgerService;

    public CategoryController(LedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }

    @PostMapping
    public String add(@Valid @ModelAttribute CategoryForm form,
            BindingResult result,
            RedirectAttributes redirect) {

        if (result.hasErrors()) {
            redirect.addFlashAttribute("categoryError", result.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/ledger";
        }

        try {
            ledgerService.addCategory(form);
            redirect.addFlashAttribute("message", "已新增分類「" + form.getName().trim() + "」");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("categoryError", e.getMessage());
        }
        return "redirect:/ledger";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            ledgerService.deleteCategory(id);
            redirect.addFlashAttribute("message", "已刪除分類");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("categoryError", e.getMessage());
        }
        return "redirect:/ledger";
    }
}
