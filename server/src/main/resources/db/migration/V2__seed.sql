-- 默认演示账号（普通用户 demo / 123456，管理员 admin / admin123）
INSERT INTO users(id, username, password_hash, nickname, email, phone, avatar, role, status, created_at, updated_at) VALUES
(1, 'demo', '{noop}123456', '星苒漫迷', 'demo@sakuramall.cn', '13800138000', '/images/products/miku-sakura-figure.jpg', 'USER', 'ACTIVE', DATE_SUB(NOW(), INTERVAL 14 DAY), NOW()),
(2, 'admin', '{noop}admin123', '樱绘阁掌柜', 'admin@sakuramall.cn', '13900139000', '/images/products/frieren-figure.jpg', 'ADMIN', 'ACTIVE', DATE_SUB(NOW(), INTERVAL 30 DAY), NOW()),
(3, 'sakura_fan', '{noop}123456', '秋叶原收藏家', 'fan@sakuramall.cn', '13700137000', '/images/products/bocchi-the-rock.jpg', 'USER', 'ACTIVE', DATE_SUB(NOW(), INTERVAL 9 DAY), NOW()),
(4, 'kurisu_lab', '{noop}123456', '未来道具研究所004', 'lab@sakuramall.cn', '13600136000', '/images/products/steins-gate.jpg', 'USER', 'ACTIVE', DATE_SUB(NOW(), INTERVAL 5 DAY), NOW());

-- 9 个二级分类，分属 GAME / ANIME / MERCH 三大核心品类
INSERT INTO categories(id, name, product_type, sort, enabled, created_at, updated_at) VALUES
(1, '日系 RPG 与动作大作', 'GAME', 1, 1, NOW(), NOW()),
(2, '独立精品与银河城', 'GAME', 2, 1, NOW(), NOW()),
(3, '视觉小说与 Galgame', 'GAME', 3, 1, NOW(), NOW()),
(4, '典藏蓝光 BD 盒装', 'ANIME', 4, 1, NOW(), NOW()),
(5, '数字番剧全集', 'ANIME', 5, 1, NOW(), NOW()),
(6, '剧场版与原声特典', 'ANIME', 6, 1, NOW(), NOW()),
(7, '比例手办与景品', 'MERCH', 7, 1, NOW(), NOW()),
(8, '设定画集与精装刊物', 'MERCH', 8, 1, NOW(), NOW()),
(9, '立牌徽章与官方谷子', 'MERCH', 9, 1, NOW(), NOW());

-- 18 款正版游戏 / 番剧 / 周边精选商品
INSERT INTO products(
    id, category_id, product_type, delivery_type, ip_series,
    name, subtitle, price, original_price, stock, sales,
    main_image, detail, spec_meta, is_featured, rating_avg, review_count, status, created_at, updated_at
) VALUES
-- === 正版游戏 (6) ===
(1, 1, 'GAME', 'DIGITAL', '女神异闻录',
 '女神异闻录5 皇家版 Steam 正版激活码',
 'ATLUS 殿堂级 JRPG · 收录40+全部 DLC · 支付即刻发码',
 198.00, 268.00, 320, 286,
 '/images/products/persona5-royal.jpg',
 '白天是东京高中生，夜晚化身怪盗团潜入心灵殿堂。皇家版完整收录第三学期剧情、新角色芳泽霞与全部服装人格面具 DLC。支付完成后系统即时发放 Steam 国区正版激活码，可在订单详情与激活码库中一键复制。',
 '{"platform":"Steam (PC)","publisher":"ATLUS / SEGA","edition":"皇家版全 DLC 完整版","language":"简体中文 / 日语配音","region":"中国大陆及全球通用"}',
 1, 4.95, 2, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 12 DAY), NOW()),

(2, 1, 'GAME', 'DIGITAL', '艾尔登法环',
 '艾尔登法环 黄金树幽影典藏数字版',
 'FromSoftware 开放世界动作 RPG · 本体 + 黄金树幽影大型扩展',
 298.00, 398.00, 180, 342,
 '/images/products/elden-ring.jpg',
 '踏上交界地与幽影之地的宏大冒险。包含《艾尔登法环》游戏本体与大型资料片《黄金树幽影》，附带数字原声带与美术设定集访问权。下单支付后秒级发放正版激活密钥。',
 '{"platform":"Steam (PC)","publisher":"Bandai Namco / FromSoftware","edition":"本体 + 黄金树幽影合集","language":"简体中文 / 英语配音","region":"国区正版直充激活"}',
 1, 4.90, 1, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 11 DAY), NOW()),

(3, 2, 'GAME', 'DIGITAL', '空洞骑士',
 '空洞骑士 虚空之心完全版（含官方原声集）',
 'Team Cherry 手绘昆虫王国 · 全4部免费扩展包 · 极佳口碑独立神作',
 58.00, 76.00, 500, 415,
 '/images/products/hollow-knight.jpg',
 '深入衰败的圣巢地下王国，体验流畅精准的横版动作探索与动人心弦的钢琴弦乐原声。本版本包含全部扩展内容及 FLAC/MP3 双格式官方原声带。',
 '{"platform":"Steam (PC / macOS)","publisher":"Team Cherry","edition":"完全版 + OST","language":"简体中文 / 多国语言","region":"全球无锁激活"}',
 1, 5.00, 1, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 10 DAY), NOW()),

(4, 1, 'GAME', 'DIGITAL', '尼尔：机械纪元',
 '尼尔：机械纪元 年度版 Game of the YoRHa',
 '白金工作室动作美学 · 2B/9S/A2 多周目史诗剧情',
 139.00, 274.00, 210, 194,
 '/images/products/nier-automata.jpg',
 '在机械生命体占据的废墟地球上，寄叶部队人造人展开关于存在与记忆的悲歌。收录 3C3C1D119440927 竞技场扩展包与限定辅助机皮肤。',
 '{"platform":"Steam (PC)","publisher":"Square Enix","edition":"年度典藏版","language":"简体中文 / 日英双语","region":"亚区正版激活"}',
 0, 4.85, 1, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 9 DAY), NOW()),

(5, 3, 'GAME', 'DIGITAL', 'CLANNAD',
 'CLANNAD 高清重制中文版',
 'Key 社催泪巅峰视觉小说 · 全角色日语语音 · 1080P 重制画面',
 88.00, 126.00, 400, 168,
 '/images/products/clannad.jpg',
 '樱花坡道下的初遇与小镇羁绊，Key 社最具代表性的家族物语。Steam 官方高清中文重制版，完整收录「学园篇」与「After Story」，附带高清壁纸特典。',
 '{"platform":"Steam (PC)","publisher":"VisualArts / Key","edition":"HD 高清重制版","language":"官方简体中文 / 日语全语音","region":"全球正版激活"}',
 0, 5.00, 1, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 8 DAY), NOW()),

(6, 3, 'GAME', 'DIGITAL', '命运石之门',
 '命运石之门 精英版 STEINS;GATE ELITE',
 '全动画演出重构 · 科学 ADV 悬疑天花板 · 秋叶原时间跳跃物语',
 118.00, 180.00, 160, 152,
 '/images/products/steins-gate.jpg',
 '以全篇 TV 动画画面重新演绎的《命运石之门》互动视觉小说，由 WHITE FOX 补充全新分支动画片段，完整呈现世界线收束与选择分支的震撼体验。',
 '{"platform":"Steam (PC)","publisher":"MAGES. / Spike Chunsoft","edition":"ELITE 全动画互动版","language":"简体中文 / 日语全语音","region":"国区正版激活"}',
 0, 4.80, 0, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 7 DAY), NOW()),

-- === 正版番剧 (6) ===
(7, 4, 'ANIME', 'PHYSICAL', '葬送的芙莉莲',
 '《葬送的芙莉莲》全28话 蓝光典藏收纳盒装 BD',
 'Madhouse 制作 · 1080P 无损音轨 · 附赠 84 页设定资料集与明信片',
 368.00, 428.00, 42, 165,
 '/images/products/frieren.jpg',
 '打倒魔王之后的故事才真正开始。正版蓝光盒装收录第一季全 28 话高清正片、无字幕 OP/ED、声优评论音轨，并随盒附赠精装设定画册与烫银书签，防震泡沫箱顺丰发出。',
 '{"studio":"MADHOUSE","episodes":"全 28 话（4碟装 BD）","format":"实体蓝光光盘 + 设定集","releaseYear":"2024","audio":"日语 LPCM 2.0 / 简体中文字幕"}',
 1, 5.00, 2, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 12 DAY), NOW()),

(8, 5, 'ANIME', 'DIGITAL', '孤独摇滚！',
 '《孤独摇滚！》全12话 4K 数字典藏版（含 Live 音轨）',
 'CloverWorks 高燃音乐日常 · 支付即发观影与无损原声兑换码',
 78.00, 98.00, 600, 298,
 '/images/products/bocchi-the-rock.jpg',
 '社恐吉他手后藤一里与结束乐队在下北泽 STARRY 的青春回响。数字典藏版提供 4K 高码率在线/离线观影权限与结束乐队专辑曲目数字兑换码，购买后即刻解锁。',
 '{"studio":"CloverWorks","episodes":"全 12 话 + 特番","format":"4K 数字典藏兑换码","releaseYear":"2023","audio":"日语原声 / 简繁双语字幕"}',
 1, 4.95, 1, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 11 DAY), NOW()),

(9, 4, 'ANIME', 'PHYSICAL', '紫罗兰永恒花园',
 '《紫罗兰永恒花园》全集+剧场版 蓝光纪念礼盒',
 '京都动画极美作画 · 烫金布面书盒 · 随赠邮票贴纸与信笺套装',
 428.00, 498.00, 28, 134,
 '/images/products/violet-evergarden.jpg',
 '收录 TV 本篇 13 话、OVA、外传与完结剧场版全套蓝光碟片。京都动画标志性光影质感与 Evan Call 交响配乐无损呈现，包装采用樱花烫金硬壳书盒，极具收藏价值。',
 '{"studio":"Kyoto Animation","episodes":"TV 13话 + OVA + 两部剧场版","format":"实体蓝光典藏盒装","releaseYear":"2022","audio":"日语 DTS-HD MA 5.1 / 中文字幕"}',
 1, 5.00, 1, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 10 DAY), NOW()),

(10, 6, 'ANIME', 'DIGITAL', '你的名字。',
 '《你的名字。》4K HDR 剧场版数字珍藏版',
 '新海诚经典剧场版 · 4K HDR 杜比视界 · 附 RADWIMPS 原声特典',
 48.00, 68.00, 800, 276,
 '/images/products/your-name.jpg',
 '跨越彗星轨迹与时间隔阂的黄昏重逢。4K HDR 高规格母带数字珍藏版，支付完成后自动发放数字观影兑换码与壁纸原声包下载凭证。',
 '{"studio":"CoMix Wave Films","episodes":"107 分钟完整剧场版","format":"4K HDR 数字兑换码","releaseYear":"2016","audio":"日语 / 国语双音轨"}',
 0, 4.90, 0, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 9 DAY), NOW()),

(11, 5, 'ANIME', 'DIGITAL', '赛博朋克：边缘行者',
 '《赛博朋克：边缘行者》完全数字典藏集',
 'TRIGGER 扳机社年度神作 · 全10话无删减 · 附夜之城设定电子书',
 68.00, 88.00, 450, 208,
 '/images/products/cyberpunk-edgerunners.jpg',
 '今石洋之执导的夜之城悲壮浪漫谭。收录全 10 话未删减高清片源及官方数字美术设定电子书，支付完成即刻交付兑换密钥。',
 '{"studio":"TRIGGER","episodes":"全 10 话完整版","format":"1080P/4K 数字典藏码","releaseYear":"2022","audio":"日语 / 英语 / 简体中文字幕"}',
 0, 4.90, 1, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 8 DAY), NOW()),

(12, 6, 'ANIME', 'PHYSICAL', '铃芽之旅',
 '《铃芽之旅》蓝光初回限定版（双碟 + 分镜画册）',
 '新海诚灾难三部曲收官作 · 附赠 120P 剧场分镜别册与胶片书签',
 258.00, 298.00, 56, 98,
 '/images/products/suzume.jpg',
 '废墟门扉与日本列岛公路物语。初回限定蓝光双碟装收录正片、幕后制作纪录片与主创访谈，随盒附赠精装分镜册及随机一帧剧场版纪念胶片书签。',
 '{"studio":"CoMix Wave Films","episodes":"122 分钟正片 + 特典碟","format":"实体蓝光初回限定版","releaseYear":"2023","audio":"日语 Atmos / 简体中文字幕"}',
 0, 4.80, 0, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 6 DAY), NOW()),

-- === 官方周边 (6) ===
(13, 7, 'MERCH', 'PHYSICAL', '葬送的芙莉莲',
 '芙莉莲 1/7 比例涂装完成品手办（花田魔法阵底座）',
 'Good Smile Company 正版授权 · PVC/ABS 精工涂装 · 全高约 235mm',
 899.00, 960.00, 18, 86,
 '/images/products/frieren-figure.jpg',
 '还原芙莉莲手持法杖回眸凝望花田的经典画面。飘逸银发采用半透明渐变件与细腻珠光涂装，底座精致刻画苍月草花丛细节。国内现货，加固气柱袋顺丰包邮发货。',
 '{"brand":"Good Smile Company","scale":"1/7 比例（高约 235mm）","material":"PVC & ABS 涂装完成品","stockType":"国内现货 · 48小时内发货"}',
 1, 5.00, 2, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 12 DAY), NOW()),

(14, 7, 'MERCH', 'PHYSICAL', '初音未来',
 '樱初音 2026 春日赏花透明件景品手办',
 'TAITO AMP+ 高规格景品 · 樱瓣渐变双马尾 · 樱绘阁镇店推荐',
 168.00, 198.00, 64, 245,
 '/images/products/miku-sakura-figure.jpg',
 '以早春樱花为灵感设计的樱初音 AMP+ 高精细景品手办，双马尾末端采用清透樱粉渐变透明件并点缀立体花瓣发饰，附带樱花轮廓定制底座，性价比与观感俱佳。',
 '{"brand":"TAITO AMP+","scale":"高约 210mm","material":"PVC / 透明 ABS","stockType":"现货速发"}',
 1, 4.95, 1, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 11 DAY), NOW()),

(15, 9, 'MERCH', 'PHYSICAL', '孤独摇滚！',
 '结束乐队 四人舞台双面亚克力立牌礼盒套装',
 'Aniplex 官方正版 · 高透加厚 5mm 亚克力 · 一套集齐四位成员',
 148.00, 168.00, 95, 188,
 '/images/products/bocchi-acrylic.jpg',
 '后藤一里、伊地知虹夏、山田凉、喜多郁代四人 Live 舞台造型立牌套装，5mm 高透进口亚克力双面柯式精印，拼接式 STARRY 舞台底座可单独摆放也可合体展示。',
 '{"brand":"Aniplex 官方周边","scale":"单件高约 155mm（4件套）","material":"5mm 高透亚克力","stockType":"现货速发"}',
 0, 4.90, 1, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 10 DAY), NOW()),

(16, 8, 'MERCH', 'PHYSICAL', '新世纪福音战士',
 '《新世纪福音战士》贞本义行全彩画集 CARMINE 精装版',
 '角川原版引进 · 大 16 开锁线精装 · 160 页全彩铜版纸收录百幅原画',
 238.00, 268.00, 35, 112,
 '/images/products/evangelion-artbook.jpg',
 '完整收录贞本义行自 1995 年以来创作的百余幅《新世纪福音战士》经典封面、杂志彩页与剧场版视觉原画，附带作者创作访谈与纸质书函，硬壳气泡膜严密包装。',
 '{"brand":"KADOKAWA 角川","scale":"大 16 开（297×225mm / 160P）","material":"精装特种铜版纸","stockType":"现货速发"}',
 0, 4.95, 0, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 9 DAY), NOW()),

(17, 9, 'MERCH', 'PHYSICAL', '原神',
 '《原神》芙宁娜 主题坐姿毛绒玩偶挂件礼盒',
 'miHoYo 官方正版 · 细腻短毛绒刺绣 · 礼盒内附限定金属挂扣',
 129.00, 149.00, 110, 224,
 '/images/products/genshin-plush.jpg',
 '枫丹人气角色芙宁娜 Q 版坐姿毛绒玩偶，帽饰、领结与眼部刺绣还原度高，手感柔软饱满。自带樱花粉礼盒包装与金属钥匙扣，自留送礼皆宜。',
 '{"brand":"miHoYo 官方旗舰","scale":"高约 160mm","material":"聚酯纤维短毛绒 / 锌合金扣","stockType":"现货速发"}',
 0, 4.85, 0, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 8 DAY), NOW()),

(18, 9, 'MERCH', 'PHYSICAL', '崩坏：星穹铁道',
 '《崩坏：星穹铁道》流萤 萤火流光马口铁徽章礼盒（6枚装）',
 'miHoYo 官方正版 · 75mm 双闪镭射底 · 独立防氧化收纳盒',
 89.00, 108.00, 15, 310,
 '/images/products/starrail-badge.jpg',
 '收录流萤与萨姆经典立绘及光锥卡面的 6 枚装 75mm 马口铁吧唧礼盒，采用星砂镭射覆膜工艺，光线折射细腻不刺眼，附带展示立架。当前最后少量现货。',
 '{"brand":"miHoYo 官方旗舰","scale":"直径 75mm × 6枚","material":"马口铁 + 镭射星砂膜","stockType":"现货紧俏 · 低库存"}',
 1, 5.00, 1, 'ON_SALE', DATE_SUB(NOW(), INTERVAL 7 DAY), NOW());

-- 商品图集（确保每款商品详情页均有图集记录）
INSERT INTO product_images(product_id, image_url, sort, created_at, updated_at) VALUES
(1, '/images/products/persona5-royal.jpg', 1, NOW(), NOW()),
(2, '/images/products/elden-ring.jpg', 1, NOW(), NOW()),
(3, '/images/products/hollow-knight.jpg', 1, NOW(), NOW()),
(4, '/images/products/nier-automata.jpg', 1, NOW(), NOW()),
(5, '/images/products/clannad.jpg', 1, NOW(), NOW()),
(6, '/images/products/steins-gate.jpg', 1, NOW(), NOW()),
(7, '/images/products/frieren.jpg', 1, NOW(), NOW()),
(8, '/images/products/bocchi-the-rock.jpg', 1, NOW(), NOW()),
(9, '/images/products/violet-evergarden.jpg', 1, NOW(), NOW()),
(10, '/images/products/your-name.jpg', 1, NOW(), NOW()),
(11, '/images/products/cyberpunk-edgerunners.jpg', 1, NOW(), NOW()),
(12, '/images/products/suzume.jpg', 1, NOW(), NOW()),
(13, '/images/products/frieren-figure.jpg', 1, NOW(), NOW()),
(14, '/images/products/miku-sakura-figure.jpg', 1, NOW(), NOW()),
(15, '/images/products/bocchi-acrylic.jpg', 1, NOW(), NOW()),
(16, '/images/products/evangelion-artbook.jpg', 1, NOW(), NOW()),
(17, '/images/products/genshin-plush.jpg', 1, NOW(), NOW()),
(18, '/images/products/starrail-badge.jpg', 1, NOW(), NOW());

-- 默认收货地址
INSERT INTO addresses(id, user_id, receiver_name, receiver_phone, detail, is_default, created_at, updated_at) VALUES
(1, 1, '星苒', '13800138000', '湖北省武汉市洪山区光谷大道樱花苑 6 栋 1204 室', 1, NOW(), NOW()),
(2, 1, '星苒（学校驿站）', '13800138000', '湖北省荆州市荆州区南环路菜鸟驿站 3 号柜', 0, NOW(), NOW()),
(3, 3, '林秋叶', '13700137000', '上海市徐汇区漕溪北路动漫文创园 B 座 502', 1, NOW(), NOW());

-- 初始收藏与购物车（方便 demo 登录即有丰富体验）
INSERT INTO favorites(user_id, product_id, created_at, updated_at) VALUES
(1, 1, NOW(), NOW()),
(1, 7, NOW(), NOW()),
(1, 14, NOW(), NOW());

INSERT INTO cart_items(user_id, product_id, quantity, created_at, updated_at) VALUES
(1, 3, 1, NOW(), NOW()),
(1, 14, 1, NOW(), NOW());

-- 分布于近 7 日的历史订单（让后台仪表盘趋势折线图、品类营收图与订单列表开箱即有饱满数据）
INSERT INTO orders(id, user_id, order_no, status, delivery_mode, total_amount, receiver_name, receiver_phone, receiver_address, tracking_company, tracking_no, paid_at, shipped_at, completed_at, created_at, updated_at) VALUES
(1, 1, 'SKM202612140001', 'COMPLETED', 'DIGITAL', 198.00, '星苒漫迷', '13800138000', '数字商品自动发卡履约', NULL, NULL,
 DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY)),

(2, 3, 'SKM202612150002', 'COMPLETED', 'PHYSICAL', 899.00, '林秋叶', '13700137000', '上海市徐汇区漕溪北路动漫文创园 B 座 502', '顺丰速运', 'SF1689234500112',
 DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),

(3, 1, 'SKM202612160003', 'COMPLETED', 'PHYSICAL', 368.00, '星苒', '13800138000', '湖北省武汉市洪山区光谷大道樱花苑 6 栋 1204 室', '顺丰速运', 'SF1689234500289',
 DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),

(4, 4, 'SKM202612170004', 'COMPLETED', 'DIGITAL', 376.00, '未来道具研究所004', '13600136000', '数字商品自动发卡履约', NULL, NULL,
 DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),

(5, 3, 'SKM202612180005', 'SHIPPED', 'PHYSICAL', 428.00, '林秋叶', '13700137000', '上海市徐汇区漕溪北路动漫文创园 B 座 502', '京东物流', 'JDVA29481029384',
 DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),

(6, 1, 'SKM202612190006', 'PAID', 'PHYSICAL', 237.00, '星苒', '13800138000', '湖北省武汉市洪山区光谷大道樱花苑 6 栋 1204 室', NULL, NULL,
 DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),

(7, 4, 'SKM202612200007', 'COMPLETED', 'DIGITAL', 139.00, '未来道具研究所004', '13600136000', '数字商品自动发卡履约', NULL, NULL,
 DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR));

INSERT INTO order_items(order_id, product_id, product_type, delivery_type, product_name, product_image, sale_price, quantity, digital_code, created_at, updated_at) VALUES
(1, 1, 'GAME', 'DIGITAL', '女神异闻录5 皇家版 Steam 正版激活码', '/images/products/persona5-royal.jpg', 198.00, 1, 'SKM-P5R9-7X4K-2M8Q', DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY)),
(2, 13, 'MERCH', 'PHYSICAL', '芙莉莲 1/7 比例涂装完成品手办（花田魔法阵底座）', '/images/products/frieren-figure.jpg', 899.00, 1, NULL, DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY)),
(3, 7, 'ANIME', 'PHYSICAL', '《葬送的芙莉莲》全28话 蓝光典藏收纳盒装 BD', '/images/products/frieren.jpg', 368.00, 1, NULL, DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY)),
(4, 2, 'GAME', 'DIGITAL', '艾尔登法环 黄金树幽影典藏数字版', '/images/products/elden-ring.jpg', 298.00, 1, 'SKM-ELDR-5N2J-9V6W', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(4, 8, 'ANIME', 'DIGITAL', '《孤独摇滚！》全12话 4K 数字典藏版（含 Live 音轨）', '/images/products/bocchi-the-rock.jpg', 78.00, 1, 'SKM-BTR4-8H3P-6C1L', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(5, 9, 'ANIME', 'PHYSICAL', '《紫罗兰永恒花园》全集+剧场版 蓝光纪念礼盒', '/images/products/violet-evergarden.jpg', 428.00, 1, NULL, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(6, 15, 'MERCH', 'PHYSICAL', '结束乐队 四人舞台双面亚克力立牌礼盒套装', '/images/products/bocchi-acrylic.jpg', 148.00, 1, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(6, 18, 'MERCH', 'PHYSICAL', '《崩坏：星穹铁道》流萤 萤火流光马口铁徽章礼盒（6枚装）', '/images/products/starrail-badge.jpg', 89.00, 1, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(7, 4, 'GAME', 'DIGITAL', '尼尔：机械纪元 年度版 Game of the YoRHa', '/images/products/nier-automata.jpg', 139.00, 1, 'SKM-NIER-4T7B-3K9D', DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR));

INSERT INTO order_status_logs(order_id, from_status, to_status, note, created_at, updated_at) VALUES
(1, NULL, 'UNPAID', '用户创建订单', DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY)),
(1, 'UNPAID', 'COMPLETED', '支付成功，数字激活码已自动发放并完成交付', DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY)),
(2, NULL, 'UNPAID', '用户创建订单', DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY)),
(2, 'UNPAID', 'PAID', '支付成功，等待仓库打包发货', DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY)),
(2, 'PAID', 'SHIPPED', '管理员发货：顺丰速运 SF1689234500112', DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY)),
(2, 'SHIPPED', 'COMPLETED', '用户确认收货', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(3, NULL, 'UNPAID', '用户创建订单', DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY)),
(3, 'UNPAID', 'PAID', '支付成功，等待仓库打包发货', DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY)),
(3, 'PAID', 'SHIPPED', '管理员发货：顺丰速运 SF1689234500289', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(3, 'SHIPPED', 'COMPLETED', '用户确认收货', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(4, NULL, 'UNPAID', '用户创建订单', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(4, 'UNPAID', 'COMPLETED', '支付成功，数字激活码已自动发放并完成交付', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(5, NULL, 'UNPAID', '用户创建订单', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(5, 'UNPAID', 'PAID', '支付成功，等待仓库打包发货', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(5, 'PAID', 'SHIPPED', '管理员发货：京东物流 JDVA29481029384', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(6, NULL, 'UNPAID', '用户创建订单', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(6, 'UNPAID', 'PAID', '支付成功，等待管理员在后台填单发货', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(7, NULL, 'UNPAID', '用户创建订单', DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR)),
(7, 'UNPAID', 'COMPLETED', '支付成功，数字激活码已自动发放并完成交付', DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR));

-- 精选用户评价（真实口碑展示）
INSERT INTO product_reviews(product_id, user_id, rating, content, created_at, updated_at) VALUES
(1, 1, 5, '付款一秒就收到激活码了，Steam 激活顺畅入库，皇家版剧情和配乐真的百玩不腻。', DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY)),
(1, 3, 5, '价格比平史低还划算，激活码可以直接在个人中心查到，非常省心。', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(2, 4, 5, '黄金树幽影完整合集一次到位，发码极快，周末直接开荒交界地。', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(3, 1, 5, '带官方原声带的版本太值了，泪水之城的钢琴曲循环了一整天。', DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY)),
(4, 4, 5, '2B 和 9S 的故事后劲太大，年度版全 DLC 一步到位，激活无任何问题。', DATE_SUB(NOW(), INTERVAL 2 HOUR), DATE_SUB(NOW(), INTERVAL 2 HOUR)),
(5, 3, 5, '高中时就想补票的 CLANNAD，高清中文版在 2K 屏上观感非常舒服。', DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY)),
(7, 1, 5, '蓝光盒装外箱八角尖尖，设定集纸张质感很厚实，芙莉莲值得实体收藏。', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(7, 3, 5, '顺丰发得很快，防震泡沫包得很严实，画面和原声轨品质一流。', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(8, 4, 5, '下北泽 Live 片段高码率看太爽了，兑换码支付完马上就能在订单里看到。', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(9, 3, 5, '京阿尼的封神之作，烫金书盒实物比图片还要精致，绝对的镇柜收藏。', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(11, 4, 5, '扳机社的美术风格永远不让人失望，附带的电子设定集内容很扎实。', DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY)),
(13, 3, 5, 'GSC 涂装非常稳，芙莉莲的头发透明渐变件在台灯下超级通透，花田底座细节满分。', DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
(13, 1, 5, '实物面相很还原，拆箱完全无中奖瑕疵，快递保护很到位。', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(14, 1, 5, '樱初音的透明件双马尾和整个商城的樱花色调好搭，百元档景品做工出乎意料。', DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
(15, 3, 5, '5mm 厚度很有分量感，四个人拼成结束乐队舞台摆在显示器下面超治愈。', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY)),
(18, 1, 5, '星砂镭射底很有质感，流萤柄图太美了，每枚都有独立保护套。', DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY));
