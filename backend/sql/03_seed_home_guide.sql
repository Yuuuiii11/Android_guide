-- =============================================================================
-- 首页配置种子数据（成员D）
-- 文件：backend/sql/03_seed_home_guide.sql
-- 日期：2026-11-03（2026-11-30 重写为 MySQL 5.5 兼容版本）
--
-- 说明：
--   1. 必须在 01_schema 之后执行；POI / route / route_poi 数据统一由
--      02_poi_route_seed.sql 负责，本文件只维护 digital_human_config 首页配置，
--      避免旧版硬编码 poi id（1~8）在真实库上错位的问题。
--   2. 兼容 MySQL 5.5：配置值以普通字符串写入 TEXT 字段，不使用 JSON_ARRAY()/JSON_OBJECT()。
--   3. 幂等：config_key 有唯一键，INSERT ... ON DUPLICATE KEY UPDATE 可重复执行。
--   4. 快捷入口 path 与 Android HomeScreen 支持的路由保持一致：
--      /interaction（AI 问答）、/poi（景点列表）、/routes（游玩攻略，页面开发中）、/lost-found（失物招领）
--   5. 后续修改方式：直接改本 SQL 重跑，或改 digital_human_config 对应行。
--   6. 轮播图图片文件位于 backend/uploads/home/banner-1~3.jpg（西湖实景），
--      由 app.ts 的 express.static('/uploads') 提供访问；部署新机器时需连同上传目录一起拷贝。
--
--   mysql -h127.0.0.1 -P3306 -uroot scenic_ai < 03_seed_home_guide.sql
-- =============================================================================

SET NAMES utf8mb4;

-- -----------------------------------------------------------------------------
-- digital_human_config：首页 Banner + 快捷入口
-- 值为 JSON 字符串（与后端 home.ts readJsonConfig 的解析约定一致）
-- -----------------------------------------------------------------------------

INSERT INTO digital_human_config (config_key, config_value, description) VALUES
('home_banners',
 '[{"id":1,"title":"欢迎来到西湖景区 AI 导览","image":"/uploads/home/banner-1.jpg","color":"linear-gradient(135deg, #526F61, #8AA094)"},{"id":2,"title":"智慧导览 · 沉浸式体验","image":"/uploads/home/banner-2.jpg","color":"linear-gradient(135deg, #4E8A68, #9DC8AF)"},{"id":3,"title":"语音交互 · 数字人陪伴","image":"/uploads/home/banner-3.jpg","color":"linear-gradient(135deg, #C28C43, #E8C58C)"}]',
 '首页轮播图（JSON 数组）'),

('home_quick_entries',
 '[{"icon":"service-o","label":"AI 导览","path":"/interaction","color":"#526F61"},{"icon":"location-o","label":"景色推荐","path":"/poi","color":"#4E8A68"},{"icon":"guide-o","label":"游玩攻略","path":"/routes","color":"#C28C43"},{"icon":"records","label":"失物招领","path":"/lost-found","color":"#7B5EA7"}]',
 '首页快捷入口（JSON 数组）')

ON DUPLICATE KEY UPDATE
  config_value = VALUES(config_value),
  description  = VALUES(description),
  updated_at   = CURRENT_TIMESTAMP;

-- -----------------------------------------------------------------------------
-- 验证（可选）
-- -----------------------------------------------------------------------------
-- SELECT config_key, config_value FROM digital_human_config WHERE config_key LIKE 'home_%';
