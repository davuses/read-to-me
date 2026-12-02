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
  const archive = archivedWikinewsBody();
  const body = archive?.body ?? (markedBody.length === 1 ? markedBody[0] : article ?? document.querySelector("main, [role=main]"));
  if (!body) return null;

  function archivedWikinewsBody() {
    if (url.hostname !== "en.wikinews.org" || !url.pathname.startsWith("/wiki/") ||
        !document.body?.classList.contains("ns-0") ||
        !document.querySelector('#catlinks a[href="/wiki/Category:Archived"]')) return null;
    const matches = document.querySelectorAll("#mw-content-text > .mw-parser-output");
    if (matches.length !== 1 || !matches[0].querySelector('.xambox a[href="/wiki/Wikinews:Archive_conventions"]')) return null;
    const source = matches[0];
    const body = source.cloneNode(true);
    const notices = ".noprint, .metadata, table.infobox, .published, .hatnote, .mw-editsection, sup.reference";
    for (const node of body.querySelectorAll(notices)) node.remove();
    const headings = "#Sources, #External_links";
    const references = [...body.children].find((node) =>
      (node.matches(headings) || node.querySelector("h2#Sources, h2#External_links")) &&
      node.nextElementSibling?.querySelector("li a[href]")
    );
    if (!references) return null;
    const lateContent = "h2:not(#Sources, #External_links), h3, h4, h5, h6";
    for (let node = references.nextElementSibling; node; node = node.nextElementSibling) {
      if (node.matches(lateContent) || node.querySelector(lateContent) ||
          [...(node.matches("p") ? [node] : []), ...node.querySelectorAll("p")].some((p) => normalize(p.textContent))) return null;
    }
    while (references.nextElementSibling) references.nextElementSibling.remove();
    references.remove();
    return { body, source };
  }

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
  const source = archive?.source ?? body;
  const stable = document.readyState === "complete" && !source.querySelector(pending)
    && !document.querySelector("link[rel=next]") && !source.closest(pending);
  const boundary = stable
    ? archive ? "archived-wikinews-references" :
      article && ending ? "explicit-ending" :
      article && supportingSection ? "separate-support-section" : null
    : null;
  return {
    title: normalize(article?.querySelector("h1")?.textContent || document.querySelector("h1")?.textContent || document.title),
    url: url.href,
    blocks,
    boundary,
    elapsedMs: Math.round(performance.now() - started)
  };
})();
