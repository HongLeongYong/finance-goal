package com.example.finance.repository;

import com.example.finance.model.Profile;
import org.springframework.data.jpa.repository.JpaRepository;

// 第三步
// 你只寫了「有這個東西」，沒有寫任何實作。Spring Data JPA 在啟動時會自動幫你產生實作，再把它變成一個 Bean。這也是為什麼它放在 repository/，卻不需要加 @Repository 或 @Service。
public interface ProfileRepository extends JpaRepository<Profile, Integer> {
}