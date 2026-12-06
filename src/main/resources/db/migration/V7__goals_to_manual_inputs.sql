-- 舊目標資料轉成 hanz 新版的格式（只改資料，不改程式）
-- 新版目標試算：只剩「存到目標，需要幾年？」，本金 / 每月可存 / 年報酬全部手動輸入，空白 = 0。
-- 舊版的目標是「指定金額 + 年限」「N 年後有多少」，本金和每月可存是系統自動帶入，
-- 所以升級後這些目標全部變成 0。這裡把舊版當時自動算的值，一次寫進手動欄位。

-- 1. 被動收入目標 → 換算成目標金額：每月被動收入 × 12 ÷ 提領率
UPDATE goal
SET target_amount = ROUND(monthly_passive_income * 12 * 100 / withdrawal_rate, 0),
    target_type   = 'AMOUNT'
WHERE target_type = 'PASSIVE_INCOME'
  AND monthly_passive_income IS NOT NULL
  AND withdrawal_rate > 0;

-- 2. 本金「存入紀錄累積」→ 存入紀錄加總（存入紀錄功能已經拿掉，資料表保留不刪）
UPDATE goal
SET principal_override = (SELECT COALESCE(SUM(c.amount), 0) FROM goal_contribution c WHERE c.goal_id = goal.id)
WHERE principal_mode = 'CONTRIBUTIONS'
  AND principal_override IS NULL;

-- 3. 本金「自動帶入淨資產」→ 最近一個月的淨資產快照（負的當 0）
UPDATE goal
SET principal_override = GREATEST((SELECT s.net_worth FROM net_worth_snapshot s
                                   WHERE s.snapshot_month = (SELECT MAX(snapshot_month) FROM net_worth_snapshot)), 0)
WHERE principal_mode = 'AUTO'
  AND principal_override IS NULL;

-- 4. 每月可存沒填的 → 近 3 個月（含本月）有記帳月份的平均（收入 − 支出），和舊版自動帶入的算法一樣
--    平均是 0 或負的就保持空白
UPDATE goal
SET monthly_saving_override = NULLIF(GREATEST((
        SELECT ROUND(SUM(CASE WHEN e.type = 'INCOME' THEN e.amount ELSE -e.amount END)
                     / COUNT(DISTINCT YEAR(e.entry_date) * 12 + MONTH(e.entry_date)), 0)
        FROM ledger_entry e
        WHERE YEAR(e.entry_date) * 12 + MONTH(e.entry_date) >= YEAR(CURRENT_DATE) * 12 + MONTH(CURRENT_DATE) - 2
    ), 0), 0)
WHERE principal_mode <> 'MANUAL'
  AND monthly_saving_override IS NULL;

-- 5. 全部改成新版唯一的模式
UPDATE goal
SET mode           = 'TIME_TO_TARGET',
    years          = NULL,
    principal_mode = 'MANUAL';
