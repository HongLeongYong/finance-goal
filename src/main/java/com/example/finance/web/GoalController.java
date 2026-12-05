package com.example.finance.web;

import com.example.finance.form.GoalForm;
import com.example.finance.service.GoalService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/goals")
public class GoalController {

    private final GoalService goalService;

    public GoalController(GoalService goalService) {
        this.goalService = goalService;
    }

    @GetMapping
    public String list(Model model) {
        if (!model.containsAttribute("goalForm")) {
            model.addAttribute("goalForm", new GoalForm());
        }
        model.addAttribute("results", goalService.evaluateAll());
        model.addAttribute("defaults", goalService.defaults());
        return "goals/list";
    }

    @PostMapping
    public String create(@Valid @ModelAttribute("goalForm") GoalForm form, BindingResult result,
            Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("results", goalService.evaluateAll());
            model.addAttribute("defaults", goalService.defaults());
            model.addAttribute("openForm", true);
            return "goals/list";
        }
        Long id = goalService.save(null, form).getId();
        redirect.addFlashAttribute("message", "已新增目標「" + form.getName() + "」");
        return "redirect:/goals/" + id;
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("r", goalService.evaluate(goalService.goal(id)));
        return "goals/detail";
    }

    @GetMapping("/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        model.addAttribute("goalForm", GoalService.toForm(goalService.goal(id)));
        model.addAttribute("goalId", id);
        model.addAttribute("defaults", goalService.defaults());
        return "goals/edit";
    }

    @PostMapping("/{id}")
    public String update(@PathVariable Long id, @Valid @ModelAttribute("goalForm") GoalForm form,
            BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("goalId", id);
            model.addAttribute("defaults", goalService.defaults());
            return "goals/edit";
        }
        goalService.save(id, form);
        redirect.addFlashAttribute("message", "已更新目標");
        return "redirect:/goals/" + id;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        goalService.delete(id);
        redirect.addFlashAttribute("message", "已刪除目標");
        return "redirect:/goals";
    }
}
