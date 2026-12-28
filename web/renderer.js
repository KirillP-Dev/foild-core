// Draws a card with WebGL. The shaders are the ones of the Foild app. Follows FoilRenderer.kt.

/** How much wider than the card the canvas is on each side, in parts of the card. Leaning corners come closer and need room. */
const ROOM = 0.12;

/** A random place on the foil sheet to cut a card from: x, y and the angle of its strips, which lean up to 60 degrees from upright. */
const randomCut = () => [Math.random() * 100, Math.random() * 100, Math.PI * (0.5 + (Math.random() * 2 - 1) / 3)];

class FoilRenderer {
  /** Throws when the browser can't draw it. */
  constructor(canvas, shaders) {
    this.canvas = canvas;
    const gl = (this.gl = canvas.getContext("webgl2", { antialias: false, depth: false }));
    if (!gl) throw new Error("No WebGL 2");
    this.program = this.link(shaders);
    this.places = {};
    gl.useProgram(this.program);
    gl.bindBuffer(gl.ARRAY_BUFFER, gl.createBuffer());
    gl.bufferData(gl.ARRAY_BUFFER, new Float32Array([0, 0, 0, 1, 1, 0, 1, 1]), gl.STATIC_DRAW);
    gl.enableVertexAttribArray(0);
    gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
    gl.enable(gl.BLEND);
    gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
    this.textures = [this.newTexture(0), this.newTexture(1)];
    gl.uniform1i(this.uniform("uCard"), 0);
    gl.uniform1i(this.uniform("uMap"), 1);
    gl.uniform1f(this.uniform("uLight"), 1);
    gl.uniform2f(this.uniform("uTurn"), 1, 0);
    this.cutFrom(randomCut());
    this.lean = [0, 0];
    this.target = [0, 0];
  }

  cutFrom([x, y, angle]) {
    this.gl.uniform2f(this.uniform("uOffset"), x, y);
    this.gl.uniform2f(this.uniform("uGrain"), Math.cos(angle), Math.sin(angle));
  }

  /** Takes what makeLayer returns. */
  show(layer) {
    const gl = this.gl;
    [layer.image, layer.map].forEach((picture, unit) => {
      gl.activeTexture(gl.TEXTURE0 + unit);
      gl.bindTexture(gl.TEXTURE_2D, this.textures[unit]);
      gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, picture);
      gl.generateMipmap(gl.TEXTURE_2D);
    });
    gl.uniform1i(this.uniform("uFoil"), layer.foil);
    gl.uniform1i(this.uniform("uMarks"), layer.marks ? 1 : 0);
    this.draw();
  }

  /** Fits the canvas around a card of this size in CSS pixels. Whole pixels on every side keep the lettering sharp. */
  resize(width, height) {
    const canvas = this.canvas, room = Math.round(width * ROOM), density = Math.min(devicePixelRatio || 1, 2);
    const w = width + 2 * room, h = height + 2 * room;
    Object.assign(canvas.style, { left: `${-room}px`, top: `${-room}px`, width: `${w}px`, height: `${h}px` });
    canvas.width = Math.round(w * density);
    canvas.height = Math.round(h * density);
    this.gl.viewport(0, 0, canvas.width, canvas.height);
    this.gl.uniform2f(this.uniform("uFit"), width / w, height / h);
    this.draw();
  }

  /** Pushes the card down at a place, -1..1 on each axis with y up. The card gets there smoothly, and 0, 0 lays it flat. */
  leanTo(x, y) {
    this.target[0] = x;
    this.target[1] = y;
    if (!this.frame) this.start();
  }

  /** Pushes the card down where the pointer is. Its place on the element itself is right on turned cards too. */
  leanToPointer(event, element) {
    const place = (at, whole) => Math.min(Math.max(at / whole, 0), 1) * 2 - 1;
    this.leanTo(place(event.offsetX, element.offsetWidth), -place(event.offsetY, element.offsetHeight));
  }

  start() {
    let last = performance.now();
    const next = (now) => {
      // The same speed on every screen: 18 percent of the way in each sixtieth of a second.
      const share = 1 - Math.pow(0.82, Math.min(Math.max(now - last, 0), 100) / (1000 / 60));
      last = now;
      const { lean, target } = this;
      const done = Math.abs(target[0] - lean[0]) + Math.abs(target[1] - lean[1]) < 0.002;
      for (let i = 0; i < 2; i++) lean[i] = done ? target[i] : lean[i] + (target[i] - lean[i]) * share;
      this.draw();
      this.frame = done ? 0 : requestAnimationFrame(next);
    };
    this.frame = requestAnimationFrame(next);
  }

  draw() {
    const gl = this.gl, [x, y] = this.lean;
    gl.clear(gl.COLOR_BUFFER_BIT);
    gl.uniform2f(this.uniform("uLean"), x, y);
    // The light stays where it is while the card moves under it.
    gl.uniform2f(this.uniform("uTilt"), -x, -y);
    gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
  }

  uniform(name) {
    return (this.places[name] ??= this.gl.getUniformLocation(this.program, name));
  }

  newTexture(unit) {
    const gl = this.gl, texture = gl.createTexture();
    gl.activeTexture(gl.TEXTURE0 + unit);
    gl.bindTexture(gl.TEXTURE_2D, texture);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
    return texture;
  }

  link({ vertex, fragment }) {
    const gl = this.gl, program = gl.createProgram();
    for (const [type, source] of [[gl.VERTEX_SHADER, vertex], [gl.FRAGMENT_SHADER, fragment]]) {
      const shader = gl.createShader(type);
      gl.shaderSource(shader, source);
      gl.compileShader(shader);
      if (!gl.getShaderParameter(shader, gl.COMPILE_STATUS)) throw new Error(gl.getShaderInfoLog(shader));
      gl.attachShader(program, shader);
    }
    gl.linkProgram(program);
    if (!gl.getProgramParameter(program, gl.LINK_STATUS)) throw new Error(gl.getProgramInfoLog(program));
    return program;
  }
}
