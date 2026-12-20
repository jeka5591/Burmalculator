// Run with Playwright.
const {chromium} = require('playwright');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
(async () => {
  const browser = await chromium.launch({executablePath:process.env.CHROMIUM});
  try {
    const site = await browser.newPage();
    await site.setContent(`
      <script type="application/ld+json">{"@type":"Product","name":"Лимонад","offers":{"priceCurrency":"BYN","price":"3.5"}}</script>
      <article><h3>Шефбургер</h3><span>9,10 руб.</span></article>
      <article><div>Чизбургер</div><div>5.99 BYN</div></article>
      <article><div class="title">Баскет</div><div class="price">25.00</div></article>
      <article><h4>Твистер</h4><span>8 руб. 5 коп.</span></article>
      <article><h4>Доставка</h4><span>4 р.</span></article>`);
    const incoming = await site.evaluate(fs.readFileSync(path.join(__dirname,'../app/src/main/assets/extract.js'),'utf8'));
    assert.deepEqual(incoming,[{name:'Лимонад',cents:350},{name:'Шефбургер',cents:910},
      {name:'Чизбургер',cents:599},{name:'Баскет',cents:2500},{name:'Твистер',cents:805}]);
    console.log("Menu extraction OK");
  } finally { await browser.close(); }
})().catch(err=>{console.error(err);process.exitCode=1;});
