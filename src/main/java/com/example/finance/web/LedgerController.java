package com.example.finance.web;

import java.time.YearMonth;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.finance.form.EntryForm;
import com.example.finance.model.EntryType;
import com.example.finance.service.LedgerService;

import jakarta.validation.Valid;

@Controller
@RequestMapping("/ledger")
public class LedgerController {

    private final LedgerService ledgerService;

    public LedgerController(LedgerService ledgerService) {
        this.ledgerService = ledgerService;
    }

    @GetMapping
    public String list(@RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month,
            Model model) {
        if (month == null) {
            month = YearMonth.now();
        }

        addPageData(model, month);
        model.addAttribute("entryForm", new EntryForm());

        return "ledger/list";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("entryForm") EntryForm form,
            BindingResult result,
            Model model,
            RedirectAttributes redirect) {

        if (result.hasErrors()) {
            addPageData(model, YearMonth.now());
            return "ledger/list";
        }

        try {
            ledgerService.create(form);
        } catch (IllegalArgumentException e) {
            result.rejectValue("categoryId", "mismatch", e.getMessage());
            addPageData(model, YearMonth.now());
            return "ledger/list";
        }
        redirect.addFlashAttribute("message", "已記一筆");
        return "redirect:/ledger";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        ledgerService.delete(id);
        redirect.addFlashAttribute("message", "已刪除");
        return "redirect:/ledger";
    }

    /** 月報表：選單、首頁、記帳頁的「看月報表 →」都連到這裡 */
    @GetMapping("/report")
    public String report(@RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month,
            Model model) {
        if (month == null) {
            month = YearMonth.now();
        }
        model.addAttribute("month", month);
        model.addAttribute("report", ledgerService.report(month));
        return "ledger/report";
    }

    /** 記帳頁需要的資料：list 和 create（填錯時）都會用到 */
    private void addPageData(Model model, YearMonth month) {
        model.addAttribute("month", month);
        model.addAttribute("entries", ledgerService.findByMonth(month));
        model.addAttribute("report", ledgerService.report(month));
        model.addAttribute("expenseCategories", ledgerService.categories(EntryType.EXPENSE));
        model.addAttribute("incomeCategories", ledgerService.categories(EntryType.INCOME));
    }
}
