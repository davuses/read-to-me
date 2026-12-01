(() => {
  const started = performance.now();
  const url = new URL(document.location.href);
  if (!["http:", "https:"].includes(url.protocol)) return null;
  url.username = "";
  url.password = "";
  url.search = "";
  url.hash = "";

  const excluded = "nav, aside, footer, form, figure, figcaption, button, iframe, script, style, " +
    "[role=navigation], [role=complementary], [role=contentinfo], [hidden], [aria-hidden=true]";
  const pending = "[aria-busy=true], [role=progressbar], [rel=next], [data-loading=true]";
  const blockSelector = "p, h2, h3, h4, h5, h6, li, blockquote, pre";
  const normalize = (text) => text.replace(/\s+/gu, " ").trim();
  const candidates = [...document.querySelectorAll("article, [role=article]")].filter(
    (node) => !node.closest(excluded) && !node.parentElement?.closest("article, [role=article]")
  );
  const article = candidates.length === 1 ? candidates[0] : null;
  const markedBody = article ? [...article.querySelectorAll("[itemprop=articleBody], .entry-content")].filter(
    (node) => !node.closest(excluded)
  ) : [];
  const body = markedBody.length === 1 ? markedBody[0] : article ?? document.querySelector("main, [role=main]");
  if (!body) return null;

  const blocks = [];
  let ending = false;
  let supportingSection = false;
  for (const node of body.querySelectorAll(blockSelector)) {
    if (node.closest(excluded)) continue;
    const copy = node.cloneNode(true);
    for (const nested of copy.querySelectorAll(`${excluded}, ${blockSelector}`)) nested.remove();
    const text = normalize(copy.textContent);
    if (!text) continue;
    if (/^(end of (the )?article|article ends here)[.!]?$/iu.test(text)) {
      ending = true;
      continue;
    }
    // A separate download section can explicitly delimit publisher prose. A heading alone is insufficient.
    if (markedBody.length === 1 && node.parentElement === body && /^H[2-6]$/u.test(node.tagName)
        && /^downloads?(?: (?:&|and) related information)?$/iu.test(text)) {
      const next = node.nextElementSibling;
      if (next?.tagName === "P" && /^the following sections contain links to download\b/iu.test(normalize(next.textContent))
          && !next.nextElementSibling) {
        supportingSection = true;
        break;
      }
    }
    ending = false;
    blocks.push(text);
  }

  if (blocks.join(" ").length < 80) return null;
  const stable = document.readyState === "complete" && !body.querySelector(pending)
    && !document.querySelector("link[rel=next]") && !body.closest(pending);
  const boundary = stable && article
    ? ending ? "explicit-ending" : supportingSection ? "separate-support-section" : null
    : null;
  return {
    title: normalize(article?.querySelector("h1")?.textContent || document.querySelector("h1")?.textContent || document.title),
    url: url.href,
    blocks,
    boundary,
    elapsedMs: Math.round(performance.now() - started)
  };
})();
