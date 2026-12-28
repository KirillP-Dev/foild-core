/**
 * Puts a canvas over the picture of a card on a page. Returns a function that shows a foil on it, unless current says by then
 * that the picture is for another card.
 */
async function cover(img, card, current = () => true) {
  const canvas = document.createElement("canvas");
  canvas.className = "foild-canvas";
  canvas.setAttribute("aria-hidden", "true");
  const renderer = new FoilRenderer(canvas, await loadShaders());

  const listening = new AbortController();
  const size = new ResizeObserver(() => {
    if (!canvas.parentNode) end();
    else if (img.offsetWidth) renderer.resize(img.offsetWidth, img.offsetHeight);
  });
  function end() {
    size.disconnect();
    listening.abort();
    // Another canvas may have taken its place.
    if (canvas.parentNode) img.classList.remove("foild-hidden");
    canvas.remove();
  }
  canvas.addEventListener("webglcontextlost", end);

  let request = 0;
  return async (foil) => {
    const mine = ++request;
    const layer = await makeLayer(card, foil);
    // Another foil may have been picked in the meantime.
    if (mine !== request || !current() || renderer.gl.isContextLost()) return;
    renderer.show(layer);
    if (canvas.parentNode) return;
    img.after(canvas);
    img.classList.add("foild-hidden");
    size.observe(img);
    img.addEventListener("pointermove", (event) => renderer.leanToPointer(event, img), { signal: listening.signal });
    img.addEventListener("pointerleave", () => renderer.leanTo(0, 0), { signal: listening.signal });
  };
}
