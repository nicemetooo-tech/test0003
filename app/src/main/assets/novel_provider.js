const WR_REFERER = "https://weread.qq.com/web/category/all";
const DB_REFERER = "https://m.douban.com/book/";
const QD_REFERER = "https://www.qidian.com/rank/";

const PLATFORM_CATALOG = [
  {
    key: "weread",
    name: "微信读书",
    tagline: "36 个原生榜单与分类目录 · 免登录直连",
    categories: [
      { key: "rising", name: "飙升榜", hint: "24h 热度" },
      { key: "newrating", name: "神作榜", hint: "口碑殿堂" },
      { key: "general_novel_rising", name: "小说榜", hint: "人气小说" },
      { key: "all", name: "总榜", hint: "全站综合" },
      { key: "newbook", name: "新书榜", hint: "近期上架" },
      { key: "hotsearch", name: "热搜榜", hint: "搜索热度" },
      { key: "100000", name: "精品小说", hint: "大类 100000" },
      { key: "100001", name: "玄幻奇幻", hint: "网文子类" },
      { key: "100002", name: "武侠仙侠", hint: "网文子类" },
      { key: "100003", name: "都市职场", hint: "网文子类" },
      { key: "100004", name: "历史军事", hint: "网文子类" },
      { key: "100005", name: "游戏竞技", hint: "网文子类" },
      { key: "100006", name: "科幻灵异", hint: "网文子类" },
      { key: "100007", name: "言情小说", hint: "网文子类" },
      { key: "100008", name: "悬疑惊悚", hint: "网文子类" },
      { key: "200000", name: "影视原著", hint: "大类 200000" },
      { key: "300000", name: "历史传记", hint: "大类 300000" },
      { key: "300001", name: "中国历史", hint: "历史子类" },
      { key: "300002", name: "世界历史", hint: "历史子类" },
      { key: "400000", name: "文学艺术", hint: "大类 400000" },
      { key: "400001", name: "现当代文学", hint: "文学子类" },
      { key: "400002", name: "外国文学", hint: "文学子类" },
      { key: "400003", name: "散文随笔", hint: "文学子类" },
      { key: "500000", name: "人物传记", hint: "大类 500000" },
      { key: "600000", name: "哲学宗教", hint: "大类 600000" },
      { key: "700000", name: "心理健康", hint: "大类 700000" },
      { key: "800000", name: "科幻经典", hint: "大类 800000" },
      { key: "900000", name: "悬疑推理", hint: "大类 900000" },
      { key: "1000000", name: "个人成长", hint: "大类 1000000" },
      { key: "1100000", name: "社会文化", hint: "大类 1100000" },
      { key: "1200000", name: "经济理财", hint: "大类 1200000" },
      { key: "1300000", name: "科技科普", hint: "大类 1300000" },
      { key: "1400000", name: "计算机技术", hint: "大类 1400000" },
      { key: "1500000", name: "艺术设计", hint: "大类 1500000" },
      { key: "1600000", name: "生活百科", hint: "大类 1600000" },
      { key: "1800000", name: "童书绘本", hint: "大类 1800000" }
    ]
  },
  {
    key: "douban",
    name: "豆瓣读书",
    tagline: "16 个原生集合书单 · 评分与口碑",
    categories: [
      { key: "book_fiction", name: "虚构类热门", hint: "小说/故事" },
      { key: "book_top250", name: "图书 Top 250", hint: "经典高分" },
      { key: "book_nonfiction", name: "非虚构热门", hint: "纪实/社科" },
      { key: "book_latest", name: "新书速递", hint: "近期出版" },
      { key: "book_score_fiction", name: "高分虚构榜", hint: "口碑精选" },
      { key: "book_score_nonfiction", name: "高分非虚构", hint: "深度阅读" },
      { key: "book_mystery", name: "推理悬疑", hint: "烧脑侦探" },
      { key: "book_scifi", name: "科幻奇幻", hint: "想象世界" },
      { key: "book_foreign", name: "外国文学", hint: "译介经典" },
      { key: "book_chinese", name: "中国文学", hint: "本土佳作" },
      { key: "book_history", name: "历史文化", hint: "史学脉络" },
      { key: "book_biography", name: "传记回忆", hint: "人物故事" },
      { key: "book_philosophy", name: "哲学思想", hint: "思辨体系" },
      { key: "book_psychology", name: "心理学", hint: "行为洞察" },
      { key: "book_business", name: "商业经管", hint: "财商管理" },
      { key: "book_art", name: "艺术设计", hint: "美学鉴赏" }
    ]
  },
  {
    key: "qidian",
    name: "起点中文",
    tagline: "24 个榜单 × 频道组合 · 连载风向",
    categories: [
      { key: "hotsales", name: "热销·全站", hint: "畅销总榜" },
      { key: "yuepiao", name: "月票·全站", hint: "核心榜单" },
      { key: "recom", name: "推荐·全站", hint: "潜力连载" },
      { key: "readindex", name: "阅读·全站", hint: "追更热度" },
      { key: "collect", name: "收藏·全站", hint: "书架增量" },
      { key: "newbook", name: "新书·全站", hint: "签约新书" },
      { key: "fin", name: "完本·全站", hint: "完结长篇" },
      { key: "hotsales/chn21", name: "热销·玄幻", hint: "频道 chn21" },
      { key: "yuepiao/chn21", name: "月票·玄幻", hint: "频道 chn21" },
      { key: "hotsales/chn1", name: "热销·奇幻", hint: "频道 chn1" },
      { key: "hotsales/chn2", name: "热销·武侠", hint: "频道 chn2" },
      { key: "hotsales/chn22", name: "热销·仙侠", hint: "频道 chn22" },
      { key: "yuepiao/chn22", name: "月票·仙侠", hint: "频道 chn22" },
      { key: "hotsales/chn4", name: "热销·都市", hint: "频道 chn4" },
      { key: "yuepiao/chn4", name: "月票·都市", hint: "频道 chn4" },
      { key: "hotsales/chn5", name: "热销·历史", hint: "频道 chn5" },
      { key: "hotsales/chn6", name: "热销·军事", hint: "频道 chn6" },
      { key: "hotsales/chn7", name: "热销·游戏", hint: "频道 chn7" },
      { key: "hotsales/chn9", name: "热销·科幻", hint: "频道 chn9" },
      { key: "yuepiao/chn9", name: "月票·科幻", hint: "频道 chn9" },
      { key: "hotsales/chn10", name: "热销·悬疑", hint: "频道 chn10" },
      { key: "hotsales/chn12", name: "热销·轻小说", hint: "频道 chn12" },
      { key: "recom/chn21", name: "推荐·玄幻", hint: "频道 chn21" },
      { key: "fin/chn21", name: "完本·玄幻", hint: "频道 chn21" }
    ]
  },
  {
    key: "openlibrary",
    name: "OpenLibrary",
    tagline: "12 个中文友好大类 · 多主题合并",
    categories: [
      { key: "cn_scifi", name: "科幻与未来", hint: "科幻/赛博/太空" },
      { key: "cn_fantasy", name: "奇幻与魔法", hint: "奇幻/神话/剑与魔法" },
      { key: "cn_mystery", name: "悬疑推理惊悚", hint: "侦探/悬疑/惊悚/恐怖" },
      { key: "cn_literature", name: "文学与经典名著", hint: "经典/小说/诗歌/戏剧" },
      { key: "cn_history", name: "历史与文明", hint: "世界史/古代史/战争" },
      { key: "cn_biography", name: "人物传记回忆", hint: "传记/自传/回忆录" },
      { key: "cn_philosophy", name: "哲学与思辨", hint: "哲学/逻辑/伦理" },
      { key: "cn_psychology", name: "心理与社会", hint: "心理学/社会学/人类学" },
      { key: "cn_business", name: "经济与商业", hint: "经济学/金融/管理" },
      { key: "cn_tech", name: "科学与计算机", hint: "计算机/编程/物理/数学" },
      { key: "cn_art", name: "艺术与设计", hint: "美术/建筑/音乐/摄影" },
      { key: "cn_romance", name: "爱情与青春", hint: "言情/青春/家庭故事" }
    ]
  }
];

const OPENLIBRARY_CN_GROUPS = {
  cn_scifi: ["science_fiction", "cyberpunk", "space_opera"],
  cn_fantasy: ["fantasy", "mythology", "magic"],
  cn_mystery: ["mystery_and_detective_stories", "thriller", "horror"],
  cn_literature: ["classics", "fiction", "poetry"],
  cn_history: ["history", "ancient_history", "military_history"],
  cn_biography: ["biography", "autobiography", "memoirs"],
  cn_philosophy: ["philosophy", "ethics", "logic"],
  cn_psychology: ["psychology", "sociology", "anthropology"],
  cn_business: ["economics", "finance", "management"],
  cn_tech: ["computer_science", "programming", "physics"],
  cn_art: ["art", "architecture", "music"],
  cn_romance: ["romance", "young_adult_fiction", "family"]
};

function upgradeWeReadCover(url) {
  if (!url) return "";
  return url.replace("/s_", "/t6_");
}

function getPlatformMeta(platformKey) {
  for (var i = 0; i < PLATFORM_CATALOG.length; i++) {
    if (PLATFORM_CATALOG[i].key === platformKey) return PLATFORM_CATALOG[i];
  }
  return PLATFORM_CATALOG[0];
}

function getCategoryName(platformMeta, categoryKey) {
  var cats = platformMeta.categories || [];
  for (var i = 0; i < cats.length; i++) {
    if (cats[i].key === categoryKey) return cats[i].name;
  }
  return cats.length > 0 ? cats[0].name : "全部";
}

function fetchWeRead(categoryId, maxIndex, limit, prefix) {
  var url = "https://weread.qq.com/web/bookListInCategory/" + categoryId +
    "?maxIndex=" + maxIndex + "&rank=1";
  var raw = NativeBridge.httpGet(url, WR_REFERER);
  if (!raw) return [];
  try {
    var data = JSON.parse(raw);
    return (data.books || []).slice(0, limit).map(function (entry, idx) {
      var info = entry.bookInfo || entry;
      var globalRank = maxIndex + idx + 1;
      var rating = info.newRating ? (info.newRating / 10).toFixed(1) + "% 推荐" : "微信精选";
      var tag = (info.newRatingDetail && info.newRatingDetail.title) ? info.newRatingDetail.title : "微信读书";
      return {
        id: prefix + "_" + (info.bookId || globalRank),
        bookId: "wr_" + String(info.bookId || globalRank),
        title: info.title || "未知书名",
        author: info.author || "佚名",
        subtitle: (info.author || "佚名") + " · " + rating,
        cover: upgradeWeReadCover(info.cover),
        badge: globalRank <= 3 ? "TOP " + globalRank : tag,
        ratingTag: tag,
        sourcePlatform: "微信读书",
        categoryName: info.category || "精品小说",
        summary: (info.intro || "暂无简介").trim(),
        searchKeyword: ((info.title || "") + " " + (info.author || "")).trim()
      };
    });
  } catch (e) {
    return [];
  }
}

function fetchDoubanCollection(collectionId, start, limit, prefix) {
  var url = "https://m.douban.com/rexxar/api/v2/subject_collection/" + collectionId +
    "/items?start=" + start + "&count=" + limit;
  var raw = NativeBridge.httpGet(url, DB_REFERER);
  if (!raw) return [];
  try {
    var data = JSON.parse(raw);
    return (data.subject_collection_items || []).map(function (item, idx) {
      var score = (item.rating && item.rating.value) ? item.rating.value.toFixed(1) + " 分" : "高分推荐";
      var author = (item.author && item.author.length > 0) ? item.author.join(" / ") : (item.info || "豆瓣书目");
      var coverUrl = (item.cover && item.cover.url) ? item.cover.url : "";
      return {
        id: prefix + "_" + (item.id || (start + idx)),
        bookId: "db_" + String(item.id || (start + idx)),
        title: item.title || "未知书名",
        author: author,
        subtitle: author + " · 豆瓣 " + score,
        cover: coverUrl,
        badge: "豆瓣 " + score,
        ratingTag: "豆瓣高分",
        sourcePlatform: "豆瓣读书",
        categoryName: "豆瓣精选",
        summary: (item.description || item.card_subtitle || "豆瓣热门高分书目，点击查看详情。").trim(),
        searchKeyword: ((item.title || "") + " " + author).trim()
      };
    });
  } catch (e) {
    return [];
  }
}

function fetchQidianRank(rankPath, pageNum, limit, prefix) {
  var base = "https://www.qidian.com/rank/" + rankPath;
  var url = pageNum <= 1 ? (base + "/") : (base + "/page" + pageNum + "/");
  var html = NativeBridge.httpGet(url, QD_REFERER);
  if (!html) return [];
  var items = [];
  try {
    var liRegex = /<li data-rid="\d+"[\s\S]*?<\/li>/g;
    var blocks = html.match(liRegex) || [];
    var baseRank = (pageNum - 1) * 20;
    for (var i = 0; i < blocks.length && items.length < limit; i++) {
      var block = blocks[i];
      var titleMatch = block.match(/<h4><a[^>]*>([^<]+)<\/a><\/h4>/);
      var authorMatch = block.match(/<a class="name"[^>]*>([^<]+)<\/a>/);
      var catMatch = block.match(/<a[^>]*data-eid="qd_C42"[^>]*>([^<]+)<\/a>/) ||
        block.match(/<\/a><em>\|<\/em><a[^>]*>([^<]+)<\/a>/);
      var introMatch = block.match(/<p class="intro">([\s\S]*?)<\/p>/);
      var imgMatch = block.match(/<img[^>]*src="([^"]+)"/);

      if (titleMatch) {
        var title = titleMatch[1].trim();
        var author = authorMatch ? authorMatch[1].trim() : "起点作家";
        var cat = catMatch ? catMatch[1].trim() : "热门网文";
        var intro = introMatch ? introMatch[1].replace(/<[^>]+>/g, "").trim() : "起点中文网人气连载佳作。";
        var cover = imgMatch ? imgMatch[1].trim() : "";
        if (cover.indexOf("//") === 0) cover = "https:" + cover;
        var rankNum = baseRank + items.length + 1;

        items.push({
          id: prefix + "_" + rankNum,
          bookId: "qd_" + title + "_" + author,
          title: title,
          author: author,
          subtitle: author + " · " + cat,
          cover: cover,
          badge: "起点 TOP " + rankNum,
          ratingTag: "起点网文",
          sourcePlatform: "起点中文",
          categoryName: cat,
          summary: intro,
          searchKeyword: title + " " + author
        });
      }
    }
  } catch (e) {}
  return items;
}

function fetchOpenLibrarySubject(subject, offset, limit, prefix, groupLabel) {
  var url = "https://openlibrary.org/subjects/" + subject + ".json?limit=" + limit + "&offset=" + offset;
  var raw = NativeBridge.httpGet(url, "https://openlibrary.org/");
  if (!raw) return [];
  try {
    var data = JSON.parse(raw);
    return (data.works || []).map(function (w, idx) {
      var author = (w.authors && w.authors.length > 0) ? w.authors[0].name : "Classic Author";
      var cover = w.cover_id ? ("https://covers.openlibrary.org/b/id/" + w.cover_id + "-M.jpg") : "";
      return {
        id: prefix + "_" + subject + "_" + (offset + idx),
        bookId: "ol_" + String(w.key || (offset + idx)),
        title: w.title || "Unknown",
        author: author,
        subtitle: author + " · " + (w.first_publish_year || "Classic"),
        cover: cover,
        badge: groupLabel || "原版精选",
        ratingTag: subject,
        sourcePlatform: "OpenLibrary",
        categoryName: groupLabel || "外文原版",
        summary: "主题：" + subject + " · 首次出版：" + (w.first_publish_year || "未知") + " · 版本数：" + (w.edition_count || 1),
        searchKeyword: (w.title || "") + " " + author
      };
    });
  } catch (e) {
    return [];
  }
}

function fetchOpenLibraryGrouped(groupKey, page, groupLabel) {
  var subjects = OPENLIBRARY_CN_GROUPS[groupKey] || ["science_fiction", "classics"];
  var merged = [];
  var perSubject = 10;
  var offset = page * perSubject;
  for (var i = 0; i < subjects.length; i++) {
    var part = fetchOpenLibrarySubject(subjects[i], offset, perSubject, "ol_g" + page, groupLabel);
    merged = merged.concat(part);
  }
  return merged;
}

function buildPagePayload(platformKey, categoryKey, blocks, isAppend) {
  var meta = getPlatformMeta(platformKey);
  var catName = getCategoryName(meta, categoryKey);
  return JSON.stringify({
    category: "reader_text",
    platformKey: meta.key,
    platformName: meta.name,
    categoryKey: categoryKey,
    categoryName: catName,
    isAppend: !!isAppend,
    platforms: PLATFORM_CATALOG,
    blocks: blocks
  });
}

function loadPlatformBlocks(platformKey, categoryKey, page) {
  var p = page || 0;
  var meta = getPlatformMeta(platformKey);
  var catKey = categoryKey || (meta.categories[0] ? meta.categories[0].key : "rising");
  var catName = getCategoryName(meta, catKey);
  var blocks = [];

  if (meta.key === "weread") {
    var offset = p * 20;
    var wrItems = fetchWeRead(catKey, offset, 20, "wr_" + catKey + "_p" + p);
    if (p === 0 && wrItems.length > 0) {
      blocks.push({ blockId: "hero_wr_" + catKey, title: "微信读书 · " + catName, layoutHint: "banner", items: wrItems.slice(0, 4) });
      blocks.push({ blockId: "rank_main", title: catName + "（目录明细）", layoutHint: "rank_list", items: wrItems });
    } else {
      blocks.push({ blockId: "rank_main", title: catName, layoutHint: "rank_list", items: wrItems });
    }
    return buildPagePayload(meta.key, catKey, blocks, p > 0);
  }

  if (meta.key === "douban") {
    var start = p * 20;
    var dbItems = fetchDoubanCollection(catKey, start, 20, "db_" + catKey + "_p" + p);
    if (p === 0 && dbItems.length > 0) {
      blocks.push({ blockId: "rail_db_" + catKey, title: "豆瓣 · " + catName + "海报", layoutHint: "poster_rail", items: dbItems.slice(0, 8) });
      blocks.push({ blockId: "rank_main", title: catName + "（完整书单）", layoutHint: "rank_list", items: dbItems });
    } else {
      blocks.push({ blockId: "rank_main", title: catName, layoutHint: "rank_list", items: dbItems });
    }
    return buildPagePayload(meta.key, catKey, blocks, p > 0);
  }

  if (meta.key === "qidian") {
    var qdItems = fetchQidianRank(catKey, p + 1, 20, "qd_" + catKey.replace("/", "_") + "_p" + p);
    if (p === 0 && qdItems.length > 0) {
      blocks.push({ blockId: "hero_qd_" + catKey.replace("/", "_"), title: "起点 · " + catName, layoutHint: "banner", items: qdItems.slice(0, 4) });
      blocks.push({ blockId: "rank_main", title: catName + "（连载榜单）", layoutHint: "rank_list", items: qdItems });
    } else {
      blocks.push({ blockId: "rank_main", title: catName, layoutHint: "rank_list", items: qdItems });
    }
    return buildPagePayload(meta.key, catKey, blocks, p > 0);
  }

  var olItems = fetchOpenLibraryGrouped(catKey, p, catName);
  if (p === 0 && olItems.length > 0) {
    blocks.push({ blockId: "rail_ol_" + catKey, title: "OpenLibrary · " + catName, layoutHint: "poster_rail", items: olItems.slice(0, 8) });
    blocks.push({ blockId: "rank_main", title: catName + "（整合馆藏）", layoutHint: "rank_list", items: olItems });
  } else {
    blocks.push({ blockId: "rank_main", title: catName, layoutHint: "rank_list", items: olItems });
  }
  return buildPagePayload(meta.key, catKey, blocks, p > 0);
}

function searchBooks(keyword, page, platformKey) {
  var pageIdx = page || 0;
  var scope = platformKey || "weread";
  var results = [];

  if (scope === "weread") {
    var wrMaxIdx = pageIdx * 20;
    var wrUrl = "https://weread.qq.com/web/search/global?keyword=" + encodeURIComponent(keyword) +
      "&maxIdx=" + wrMaxIdx + "&fragmentSize=120&count=20";
    var wrRaw = NativeBridge.httpGet(wrUrl, "https://weread.qq.com/web/search/books");
    if (wrRaw) {
      try {
        var wrData = JSON.parse(wrRaw);
        (wrData.books || []).forEach(function (entry, idx) {
          var info = entry.bookInfo || entry;
          results.push({
            id: "s_wr_" + pageIdx + "_" + (info.bookId || idx),
            bookId: "wr_" + String(info.bookId || (wrMaxIdx + idx)),
            title: info.title || "",
            author: info.author || "佚名",
            subtitle: (info.author || "佚名") + " · 微信读书",
            cover: upgradeWeReadCover(info.cover),
            badge: "微信读书",
            ratingTag: "微信读书",
            sourcePlatform: "微信读书",
            categoryName: info.category || "综合",
            summary: (info.intro || "").trim(),
            searchKeyword: ((info.title || "") + " " + (info.author || "")).trim()
          });
        });
      } catch (e) {}
    }
  } else if (scope === "openlibrary") {
    var olOffset = pageIdx * 15;
    var olUrl = "https://openlibrary.org/search.json?q=" + encodeURIComponent(keyword) +
      "&limit=15&offset=" + olOffset;
    var olRaw = NativeBridge.httpGet(olUrl, "https://openlibrary.org/");
    if (olRaw) {
      try {
        var olData = JSON.parse(olRaw);
        (olData.docs || []).forEach(function (doc, idx) {
          var author = (doc.author_name && doc.author_name.length > 0) ? doc.author_name[0] : "Author";
          results.push({
            id: "s_ol_" + pageIdx + "_" + idx,
            bookId: "ol_" + String(doc.key || (olOffset + idx)),
            title: doc.title || "",
            author: author,
            subtitle: author + " · OpenLibrary",
            cover: doc.cover_i ? ("https://covers.openlibrary.org/b/id/" + doc.cover_i + "-M.jpg") : "",
            badge: "外文库",
            ratingTag: "OpenLibrary",
            sourcePlatform: "OpenLibrary",
            categoryName: "原版书目",
            summary: "出版年份：" + (doc.first_publish_year || "未知"),
            searchKeyword: (doc.title || "") + " " + author
          });
        });
      } catch (e) {}
    }
  } else {
    results.push({
      id: "s_hint_" + scope,
      bookId: "hint_" + scope,
      title: "当前平台仅开放榜单浏览",
      author: getPlatformMeta(scope).name,
      subtitle: "可切至「微信读书」或「OpenLibrary」使用关键词检索",
      cover: "",
      badge: "提示",
      ratingTag: getPlatformMeta(scope).name,
      sourcePlatform: getPlatformMeta(scope).name,
      categoryName: "检索提示",
      summary: "豆瓣榜单集合与起点排行页未开放免登录关键词搜索接口，请返回该平台目录浏览。",
      searchKeyword: keyword
    });
  }

  return JSON.stringify({
    category: "reader_text",
    platformKey: scope,
    platforms: PLATFORM_CATALOG,
    blocks: [
      {
        blockId: "search_merged",
        title: "检索结果（仅限 " + getPlatformMeta(scope).name + "）",
        layoutHint: "rank_list",
        items: results
      }
    ]
  });
}
