package com.example.finance.service;

import com.example.finance.form.ProfileForm;
import com.example.finance.model.Profile;
import com.example.finance.repository.ProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// 第五步
@Service
// 告訴 Spring：「請建立這個類別的物件，並且幫我管理」。這樣 Controller 就能直接要求使用 ProfileService。
public class ProfileService {

    private final ProfileRepository profileRepository;

    // 建構子注入：Spring 啟動時會自動把 ProfileRepository 傳進來
    public ProfileService(ProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    /** 讀出唯一那一筆設定 */
    // @Transactional：方法裡的資料庫操作算同一筆「交易」，中途出錯就全部取消。
    @Transactional(readOnly = true)
    public Profile get() {
        return profileRepository.findById(Profile.SINGLETON_ID)
                .orElseThrow(() -> new IllegalStateException("找不到 profile，請確認 Flyway migration 有執行"));
    }

    /** 目前的分薪：給設定頁、rain 的記帳、hanz 的目標使用 */
    @Transactional(readOnly = true)
    public PayRate payRate() {
        Profile p = get();
        return new PayRate(
                p.getMonthlySalary(),
                p.getWorkDaysPerMonth(),
                p.getWorkStartTime(),
                p.getWorkEndTime(),
                p.getBreakMinutes());
    }

    // 第六。二步，有了 ProfileForm 後才能新增
    /** 把表單的值存回資料庫（表單已經檢查過才會呼叫這裡） */
    // update()：  畫面送出的值  ──→  ProfileForm  ──→  Profile（資料庫）
    @Transactional
    public void update(ProfileForm form) {
        Profile p = get();
        p.setMonthlySalary(form.getMonthlySalary());
        p.setWorkDaysPerMonth(form.getWorkDaysPerMonth());
        p.setWorkStartTime(form.getWorkStartTime());
        p.setWorkEndTime(form.getWorkEndTime());
        p.setBreakMinutes(form.getBreakMinutes());
        // 合併時保留：股票手續費
        p.setFeeDiscount(form.getFeeDiscount());
        p.setMinFee(form.getMinFee());
        profileRepository.save(p);
    }

    /** 把資料庫的值放進表單：打開設定頁時，表單要先顯示目前的設定 */
    // toForm()：  Profile（資料庫）  ──→  ProfileForm  ──→  畫面上的表單已經填好目前的值
    public static ProfileForm toForm(Profile p) {
        ProfileForm f = new ProfileForm();
        f.setMonthlySalary(p.getMonthlySalary());
        f.setWorkDaysPerMonth(p.getWorkDaysPerMonth());
        f.setWorkStartTime(p.getWorkStartTime());
        f.setWorkEndTime(p.getWorkEndTime());
        f.setBreakMinutes(p.getBreakMinutes());
        f.setFeeDiscount(p.getFeeDiscount());
        f.setMinFee(p.getMinFee());
        return f;
    }
}
