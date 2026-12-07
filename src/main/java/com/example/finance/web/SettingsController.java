package com.example.finance.web;

import com.example.finance.form.ProfileForm;
import com.example.finance.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// 第7步
// 設定頁只管薪資工時；收支分類搬到記帳頁（rain 的 CategoryController，/categories）
@Controller
@RequestMapping("/settings")   // 這個類別裡的網址都以 /settings 開頭
public class SettingsController {

    private final ProfileService profileService;

    public SettingsController(ProfileService profileService) {
        this.profileService = profileService;
    }

    /** 打開設定頁：GET /settings */
    @GetMapping
    public String settings(Model model) {
        if (!model.containsAttribute("profileForm")) {
            model.addAttribute("profileForm", ProfileService.toForm(profileService.get()));
        }
        return "settings/index";   // → templates/settings/index.html
    }

    /** 按下「儲存」：POST /settings/profile */
    @PostMapping("/profile")
    public String saveProfile(@Valid @ModelAttribute("profileForm") ProfileForm form, BindingResult result,
            RedirectAttributes redirect) {
        if (result.hasErrors()) {
            // 有填錯：不存檔，回到同一頁顯示紅字（表單保留使用者剛填的值）
            return "settings/index";
        }
        profileService.update(form);
        redirect.addFlashAttribute("message", "已更新薪資與上下班時間");
        return "redirect:/settings";   // 存檔成功：轉址回 GET /settings
    }
}
