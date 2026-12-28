// Fetches cards and pictures and turns them into what the renderer draws.

/** The rules shared with the app, from Web.kt: which foil and which mask a card has, and where the foil shows. */
const foild = globalThis["dev.foilcards:foild-core"];

const API = "https://api.scryfall.com";

let nextRequest = 0;

/** Undefined when the file doesn't exist. Requests to Scryfall's API are spaced, because it locks out those that ask too quickly. */
async function load(url, options) {
  if (url.startsWith(API)) {
    const turn = Math.max(Date.now(), nextRequest);
    nextRequest = turn + (url.includes("/cards/search") ? 500 : 100);
    await new Promise((done) => setTimeout(done, turn - Date.now()));
  }
  const response = await fetch(url, { credentials: "omit", ...options });
  if (response.status === 404) return undefined;
  if (!response.ok) throw new Error(`HTTP ${response.status} for ${url}`);
  return response;
}

/** The card with this id, or this set and number, such as fdn/391. */
const cardObject = async (id) => (await load(`${API}/cards/${id.split("/").map(encodeURIComponent).join("/")}`))?.json();

/** Loads something once for all cards, or again after it failed. The page has its own function asset, which gives the address of a file. */
const once = (work) => {
  let loaded;
  return () => (loaded ??= work().catch((error) => {
    loaded = undefined;
    throw error;
  }));
};

const specialFrames = once(async () => (await load(asset("masks/frames.json"))).json());

async function readShaders() {
  const [vertex, fragment] = await Promise.all(["vert", "frag"].map(async (type) => (await load(asset(`shaders/foil.${type}`))).text()));
  return { vertex, fragment };
}

const loadShaders = once(readShaders);

/** The picture of a printing that looks the same without the foil pattern, for cards that need it. */
async function cleanPicture(card) {
  if (!card.twinSet) return undefined;
  const query = encodeURIComponent(`!"${card.name}" set:${card.twinSet}`);
  const found = await load(`${API}/cards/search?q=${query}&unique=prints`);
  return found && card.plainPicture((await found.json()).data);
}

/** What the promise brings, or undefined with a line in the console when it fails. For things a card can be shown without. */
const attempt = (problem, promise) => promise.catch((error) => {
  console.warn(`Foild: ${problem}:`, error);
  return undefined;
});

async function bitmap(url) {
  const file = await load(url);
  // Masks are numbers, not colours, so they must not be fitted to the screen.
  return file && createImageBitmap(await file.blob(), { colorSpaceConversion: "none", premultiplyAlpha: "none" });
}

/** RGBA bytes of what draw paints on an empty canvas of this size. */
function painted(width, height, draw) {
  const context = new OffscreenCanvas(width, height).getContext("2d", { willReadFrequently: true });
  draw(context);
  return context.getImageData(0, 0, width, height).data;
}

/** A picture from the assets, or undefined when there is none: asking for a missing file fails instead of answering 404. */
const assetBitmap = (path) => bitmap(asset(path)).catch(() => undefined);

/** A picture from the assets, stretched to this size, or undefined when there is none. */
async function assetPixels(path, width, height) {
  const picture = await assetBitmap(path);
  return picture && painted(width, height, (context) => context.drawImage(picture, 0, 0, width, height));
}

/** The same as painted, for things placed by the pixels of Scryfall's large pictures. */
const paintedOnCard = (width, height, draw) => painted(width, height, (context) => {
  context.scale(width / foild.pictureWidth, height / foild.pictureHeight);
  draw(context);
});

/** The mana symbols: a pattern that repeats, starting from a random place. */
async function scatteredPixels(path, width, height) {
  const tile = await bitmap(asset(path));
  const scale = width / foild.cardWidth / foild.manaScale;
  return painted(width, height, (context) => {
    context.scale(scale, scale);
    context.translate(-Math.floor(Math.random() * tile.width), -Math.floor(Math.random() * tile.height));
    context.fillStyle = context.createPattern(tile, "repeat");
    context.fillRect(0, 0, 3 * tile.width, 3 * tile.height);
  });
}

/**
 * The same pattern in a new order for every card, made from only the five symbols. The same symbol never touches itself.
 * A page chooses this with the constant buildMana, which it has to define like the function asset.
 */
async function builtManaPixels(width, height) {
  const symbols = await bitmap(asset(foild.manaSymbols));
  const size = symbols.height, count = symbols.width / size;
  // How far apart the symbols are in patterns/mana.webp.
  const stepX = 156, stepY = 127.5;
  const scale = width / foild.cardWidth / foild.manaScale;
  const columns = Math.ceil(width / scale / stepX) + 2, rows = Math.ceil(height / scale / stepY) + 2;
  const picked = new Uint8Array(rows * columns);
  const left = -Math.random() * stepX - stepX / 2, top = -Math.random() * stepY - size / 2;
  return painted(width, height, (context) => {
    context.scale(scale, scale);
    for (let row = 0, i = 0; row < rows; row++) {
      const shifted = row % 2;
      for (let column = 0; column < columns; column++, i++) {
        const above = i - columns + (shifted ? 1 : -1);
        do picked[i] = Math.random() * count;
        while (column && picked[i] === picked[i - 1] || row && (picked[i] === picked[i - columns] || picked[i] === picked[above]));
        context.drawImage(symbols, picked[i] * size, 0, size, size, left + (column + shifted / 2) * stepX, top + row * stepY, size, size);
      }
    }
  });
}

/** Follows drawLogo in CardArt.kt. */
async function logoPixels(logo, width, height) {
  const file = await load(logo.url, { referrerPolicy: "no-referrer" });
  const svg = file && (await file.text());
  return svg && paintedOnCard(width, height, (context) => {
    context.fillStyle = "#fff";
    if (logo.ring) {
      const [x, y, inner, outer] = logo.ring;
      const circle = (radius) => {
        context.beginPath();
        context.arc(x, y, radius, 0, 2 * Math.PI);
      };
      circle(outer);
      context.fill();
      circle(inner);
      context.clip();
      context.globalCompositeOperation = "destination-out";
    }
    context.translate(logo.left, logo.top);
    context.scale(logo.scaleX, logo.scaleY);
    for (const path of svg.matchAll(/<path[^>]* d="([^"]+)"/g)) context.fill(new Path2D(path[1]));
  });
}

/** The symbol behind the rules text or the logo over the card, if it has one. */
function symbolPixels(card, width, height) {
  if (card.logo) return attempt("no logo", logoPixels(card.logo, width, height));
  return card.watermarkFile ? watermarkPixels(card.watermarkFile, width, height) : undefined;
}

async function watermarkPixels(path, width, height) {
  const picture = await assetBitmap(path);
  return picture && paintedOnCard(width, height, (context) => context.drawImage(picture, foild.watermarkLeft, foild.watermarkTop));
}

function patternPixels(card, foil, width, height) {
  const path = card.patternFile(foil);
  if (path === foild.manaPattern) return buildMana ? builtManaPixels(width, height) : scatteredPixels(path, width, height);
  return path && assetPixels(path, width, height);
}

/** A card with one treatment, ready to draw: { image, map, foil, marks }, both pictures as ImageData. */
async function makeLayer(anyCard, foil) {
  // Without a clean printing the card is shown with its own scan.
  const clean = await attempt("no clean picture", cleanPicture(anyCard));
  const picture = await bitmap(clean || anyCard.imageUrl);
  if (!picture) throw new Error("No picture");
  const { width, height } = picture;
  let image = painted(width, height, (context) => context.drawImage(picture, 0, 0));
  if (clean) image = anyCard.withOwnBorder(image, width, height);
  image = anyCard.withFoilStar(image, width, height, foil, Boolean(clean));
  if (anyCard.hasSerialPlate) {
    const scan = clean ? await attempt("no serial number", bitmap(anyCard.imageUrl)) : picture;
    if (scan) image = anyCard.withSerialPlate(image, painted(width, height, (context) => context.drawImage(scan, 0, 0, width, height)), width, height);
  }
  const card = anyCard.fitted(image, width, height);
  const [mask, pattern, watermark] = await Promise.all([
    assetPixels(card.maskFile(foil), width, height),
    patternPixels(card, foil, width, height),
    // Only the foil needs it: the print has it already.
    foil ? symbolPixels(card, width, height) : undefined,
  ]);
  const map = card.foilMap(image, width, height, foil, mask, pattern, watermark);
  // Step-and-compleat foil gets its marks drawn only over a picture that has none.
  return { image: new ImageData(image, width, height), map: new ImageData(map, width, height), foil, marks: Boolean(clean) };
}
