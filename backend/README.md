# 景区 AI 导览 · 后端

Node.js 18+ / TypeScript (ESM) / Express **4**（勿升 5，SSE 会写不出去）/ MySQL 5.5+ / 可选 Redis。

> 本目录已纳入团队仓库 `repo/backend`（2026-12-01 起）。`.env`、`data/`、`.venv/`、`node_modules/`、`dist/`、`logs/` 由 `.gitignore` 排除——**`.env` 含密钥，严禁提交**。同步方式：改完本目录后拷贝到 `repo/backend` 再提交。

## 快速启动

```bash
npm install          # 必须执行：依赖 @alicloud/dypnsapi20170525 未装会导致 tsc 报错
npm run dev          # tsx watch 热重载，监听 .env 中的 PORT（本机统一 8020）
# 生产/自测
npm run build && npm start   # 注意：只跑 dist，改完 src 必须重新 build
```

自检：

```bash
curl http://127.0.0.1:8020/health
curl http://127.0.0.1:8020/api/v1/poi
curl http://127.0.0.1:8020/api/v1/home
```

## 语音环境（真实 ASR/TTS，每台机器装一次）

ASR 用本地 faster-whisper、TTS 用微软 edge-tts 在线合成，脚本在 `scripts/`，但 **Python 依赖和模型不在仓库里**：

```powershell
cd backend
python -m venv .venv
.\.venv\Scripts\python -m pip install -r scripts\requirements.txt
# .env 里把 ASR_CLI_BIN / TTS_PYTHON 指向 .venv\Scripts\python.exe
# 首次识别自动下载 small 模型（约 460MB）；国内先 set HF_ENDPOINT=https://hf-mirror.com
```

本机（2026-12-01）已装好并实测：ASR 约 18s/次（每次请求重新加载模型），TTS 秒级流式返回 mp3 分片。只想调 UI 可把两个 PROVIDER 切回 `mock`。

## 环境变量（`.env`）

参考 `.env.example`，最小可运行集合：

| 变量 | 说明 |
| --- | --- |
| `PORT` | 后端端口，本机统一 **8020**（8000 被其他进程占用；与 Android 默认 BASE_URL 一致） |
| `DB_NAME` / `DB_USER` / `DB_PASSWORD` | MySQL 库与账号（本机 `scenic_ai` / `root` / 空密码） |
| `DB_MASTER_HOST` / `DB_MASTER_PORT` | 主库（写），本机 **3306**。⚠️ 不配会落到代码默认值 3307 连不上 |
| `DB_SLAVE_HOST` / `DB_SLAVE_PORT` | 从库（读），本机同主库 3306 |
| `CAPTCHA_ENABLED` | 图形验证码开关，默认 `true`；本地移动端联调设 `false` 可免验证码登录/注册，生产必须 `true` |
| `ASR_PROVIDER` / `TTS_PROVIDER` | `mock`（免依赖）/ `whisper-cli` / `whisper-api` / `edge`。**2026-12-01 起本机已切真实链路**：`whisper-cli` + `edge`，依赖装在 `backend/.venv` |
| `ASR_CLI_BIN` / `TTS_PYTHON` | 指向 `.venv\Scripts\python.exe`（真实语音必配，否则找不到 faster-whisper / edge-tts） |
| `HF_ENDPOINT` | Whisper 模型下载镜像，国内建议 `https://hf-mirror.com`（模型缓存在 `~/.cache/huggingface`，装好后可留可删） |
| `DASHSCOPE_API_KEY` | AI 问答大模型 Key，留空走 mock 降级 |
| `REDIS_ENABLED` | Redis 开关，`false` 或连不上时自动降级（日志直写 MySQL） |

## 数据库

本机 MySQL 5.5.32（`127.0.0.1:3306`，root 空密码），20+ 张表，utf8mb4。

导入顺序（5.5 环境全部可跑，脚本均幂等可重复执行）：

```
backend/sql/01_schema_mysql55.sql   # 建表（5.5 专用版；MySQL 8 用 01_schema.sql）
backend/sql/02_schema_lost_found.sql
backend/sql/03_log_schema.sql
backend/sql/04_product_like.sql
backend/sql/02_poi_route_seed.sql   # 23 条 POI + 4 条路线 + 24 条途经点（含 image_url，自动补列）
backend/sql/03_seed_home_guide.sql  # digital_human_config 首页 banner / 快捷入口
```

导入示例：

```bash
"D:/phpstudy_pro/Extensions/MySQL5.7.26/bin/mysql.exe" -h127.0.0.1 -P3306 -uroot --default-character-set=utf8mb4 scenic_ai < sql/02_poi_route_seed.sql
```

## 静态资源（景点图片）

`backend/uploads/poi/*.jpg` 为自托管景点图（AI 生成），由 `express.static` 挂载在 `/uploads`。
数据库 `poi.image_url` 存**相对路径**（如 `/uploads/poi/poi-leifeng-pagoda.jpg`），客户端按自己的 `BASE_URL` 拼接：

- Android：`PoiImage` 自动把相对路径拼到 `BuildConfig.BASE_URL` 上
- curl / 浏览器：`http://127.0.0.1:8020/uploads/poi/poi-leifeng-pagoda.jpg`

## 已知坑（必读）

1. **Express 必须是 4**，升 5 SSE 失效。
2. 音频上传字段名固定 `audio`，其他名字返回 40002。
3. TTS 是 GET + query：`/api/v1/tts/stream?text=&lastSeq=`，单次上限 500 字符。
4. TTS 的 `audio` 事件是 Base64，按 `seq` 顺序解码写临时文件，收到 `done` 再播放。
5. SSE：空行分隔的 `event:` / `data:` / `id:`，冒号开头是心跳；客户端 `readTimeout` 必须 0；`error` 事件后会补一个空 `done`。
6. `chat/stream` 的错误响应体是 `{"error": "..."}`，不是统一包络。
7. 认证用户库是 SQLite，文件在 `backend/data/auth.db`（2026-12-01 起从临时目录迁入），后端重启不丢账号；**不要删除该文件**，它就是全部注册账号。
8. `npm start` 只跑 `dist/`；改完源码忘记 `npm run build` 会以为功能没生效。
9. `uploads/` 里的图片不在任何版本库里，换机器部署时需要连同 `backend/` 一起拷走。

## 目录速览

```
src/app.ts            入口（路由挂载、静态资源、启动）
src/config.ts         全部环境变量集中读取
src/routes/           auth / poi / home / lostFound / chat / asrTts / tts / guide / analytics ...
src/services/         业务服务（authService 用 SQLite；poiService 只读查询）
src/analytics/        MySQL 连接池（读写分离）与统计
sql/                  建表与种子脚本
uploads/              用户上传 + 景点图片静态资源
scripts/              Python 语音脚本（whisper_transcribe.py / edge_tts_stream.py）
```
