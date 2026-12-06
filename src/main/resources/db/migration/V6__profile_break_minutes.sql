-- 第一步（合併版）：把 profile 表改成 hong 在 finance_practice 練習時的設計
--   1. 午休改存「幾分鐘」（break_minutes），不再存開始 / 結束時間
--   2. 月薪是台幣，不留小數
--   3. id 改成流水號（AUTO_INCREMENT）
-- 練習版是直接 CREATE TABLE；這裡的表已經存在而且有資料，所以用 ALTER 一步一步改。
-- 注意：已經執行過的 V1~V5 不能再改（Flyway 會檢查 checksum），所以只能新增 V6。

-- 1. 先加新欄位，再把舊的午休時間換算成分鐘，最後才刪掉舊欄位（資料不會不見）
ALTER TABLE profile ADD COLUMN break_minutes INT NOT NULL DEFAULT 0;
UPDATE profile
SET break_minutes = (HOUR(break_end_time) * 60 + MINUTE(break_end_time))
                  - (HOUR(break_start_time) * 60 + MINUTE(break_start_time))
WHERE break_start_time IS NOT NULL AND break_end_time IS NOT NULL;
ALTER TABLE profile DROP COLUMN break_start_time;
ALTER TABLE profile DROP COLUMN break_end_time;

-- 每天工時改由 PayRate 即時計算，不用再存；updated_at 練習版也沒有
ALTER TABLE profile DROP COLUMN work_hours_per_day;
ALTER TABLE profile DROP COLUMN updated_at;

-- 2. 月薪不留小數（原本 DECIMAL(15,2)）
ALTER TABLE profile MODIFY COLUMN monthly_salary DECIMAL(15,0) NOT NULL DEFAULT 0;

-- 3. id 改成流水號
ALTER TABLE profile MODIFY COLUMN id INT NOT NULL AUTO_INCREMENT;
