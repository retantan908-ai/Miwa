/* KomikUp API adapter for Anibu.
 * API response shapes can vary; keep raw responses available for debugging.
 */
(function () {
  "use strict";

  const BASES = [
    "https://api.komikup.com/api",
    "https://api2.komikup.com/api"
  ];

  async function request(path) {
    let lastError;
    for (const base of BASES) {
      try {
        const response = await fetch(base + path, {
          method: "GET",
          headers: { "Accept": "application/json" }
        });
        if (!response.ok) throw new Error("HTTP " + response.status + " dari " + base);
        return await response.json();
      } catch (error) {
        lastError = error;
      }
    }
    throw lastError || new Error("Semua server KomikUp tidak dapat dihubungi.");
  }

  function newest(page) {
    return request("/comic/newest/page/" + Math.max(1, Number(page) || 1));
  }
  function popular() {
    return request("/comic/top");
  }
  function search(query) {
    return request("/comic/search/" + encodeURIComponent(String(query || "").trim()));
  }
  function detail(slug) {
    return request("/comic/info/" + encodeURIComponent(slug) + "/");
  }
  function chapters(slug) {
    return request("/comic/info/manga/" + encodeURIComponent(slug) + "/");
  }
  function chapter(slug) {
    return request("/comic/chapter/" + encodeURIComponent(slug));
  }
  function filter(params) {
    const query = new URLSearchParams(params || {}).toString();
    return request("/comic/list" + (query ? "?" + query : ""));
  }

  window.KomikUpAPI = { newest, popular, search, detail, chapters, chapter, filter };
})();