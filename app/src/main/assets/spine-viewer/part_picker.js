// Part Picker: tap the model to find which atlas piece (slot attachment) is under the finger.
// Results go in the side drawer: piece name, atlas page file, rectangle, the cut-out piece,
// and the whole atlas page with the piece marked. The piece is also outlined on the model.
(function () {
    const toggle = getById('pick-toggle');
    const result = getById('pick-result');
    if (!toggle || !result) return;

    let selected = null; // { slot, attachment, label }

    // --- overlay canvas that outlines the selected piece on the scene ---
    const overlay = createTag('canvas');
    overlay.id = 'pick-overlay';
    scene.appendChild(overlay);
    const octx = overlay.getContext('2d');

    const getSpine = () => app.stage.children[0];

    const regionOf = (att, slot) => {
        if (att.region) return att.region;
        if (att.sequence && att.sequence.regions && att.sequence.regions.length) {
            const i = Math.max(0, Math.min(att.sequence.regions.length - 1, slot.sequenceIndex || 0));
            return att.sequence.regions[i];
        }
        return null;
    };

    // world vertices (x,y pairs) of a region / mesh attachment, or null for other attachment types
    const worldVerts = (att, slot) => {
        try {
            if (typeof att.computeWorldVertices !== 'function') return null;
            if (att.triangles && att.worldVerticesLength) {
                const v = new Float32Array(att.worldVerticesLength);
                att.computeWorldVertices(slot, 0, att.worldVerticesLength, v, 0, 2);
                return { v, tris: att.triangles, hull: Math.max(3, (att.hullLength || att.worldVerticesLength) / 2) };
            }
            if (att.offset && att.offset.length === 8) {
                const v = new Float32Array(8);
                att.computeWorldVertices(slot, v, 0, 2);
                return { v, tris: [0, 1, 2, 2, 3, 0], hull: 4 };
            }
        } catch (err) {
            console.warn('part picker: computeWorldVertices failed', err);
        }
        return null;
    };

    // skeleton world -> pixi container local (the runtime flips y when skeleton.scaleY < 0)
    const toLocalY = (spineObj, y) => (spineObj.skeleton.scaleY < 0 ? y : -y);

    const inTri = (px, py, ax, ay, bx, by, cx, cy) => {
        const d1 = (px - bx) * (ay - by) - (ax - bx) * (py - by);
        const d2 = (px - cx) * (by - cy) - (bx - cx) * (py - cy);
        const d3 = (px - ax) * (cy - ay) - (cx - ax) * (py - ay);
        const neg = d1 < 0 || d2 < 0 || d3 < 0;
        const pos = d1 > 0 || d2 > 0 || d3 > 0;
        return !(neg && pos);
    };

    // all pieces under a canvas point, top-most first
    const pickAt = (cx, cy) => {
        const spineObj = getSpine();
        if (!spineObj || !spineObj.skeleton) return [];
        const p = spineObj.toLocal(new PIXI.Point(cx, cy));
        const hits = [];
        const order = spineObj.skeleton.drawOrder;
        for (let i = order.length - 1; i >= 0; i--) {
            const slot = order[i];
            const att = slot.getAttachment();
            if (!att || slot.color.a <= 0.01) continue;
            if (slot.bone && slot.bone.active === false) continue;
            const region = regionOf(att, slot);
            if (!region) continue;
            const w = worldVerts(att, slot);
            if (!w) continue;
            const v = w.v, t = w.tris;
            let hit = false;
            for (let k = 0; k + 2 < t.length && !hit; k += 3) {
                const a = t[k] * 2, b = t[k + 1] * 2, c = t[k + 2] * 2;
                hit = inTri(p.x, p.y,
                    v[a], toLocalY(spineObj, v[a + 1]),
                    v[b], toLocalY(spineObj, v[b + 1]),
                    v[c], toLocalY(spineObj, v[c + 1]));
            }
            if (hit) hits.push({ slot, attachment: att, region, label: slot.data.name });
        }
        return hits;
    };

    // --- result panel ---
    const el = (tag, cls, text) => {
        const n = createTag(tag);
        if (cls) n.className = cls;
        if (text !== undefined) n.textContent = text;
        return n;
    };

    // cut piece restored to its original orientation
    const pieceCanvas = (region) => {
        const page = region.page;
        const img = page && pageImages[page.name];
        if (!img) return null;
        const rotated = region.degrees === 90;
        const w = region.width, h = region.height;
        const c = createTag('canvas');
        c.width = w; c.height = h;
        const ctx = c.getContext('2d');
        if (rotated) {
            // the piece is stored turned 90 degrees clockwise: it occupies h x w on the page
            ctx.setTransform(0, -1, 1, 0, 0, h);
            ctx.drawImage(img, region.x, region.y, h, w, 0, 0, h, w);
        } else {
            ctx.drawImage(img, region.x, region.y, w, h, 0, 0, w, h);
        }
        c.className = 'pick-piece';
        return c;
    };

    // whole atlas page, scaled down, with the piece marked
    const pageCanvas = (region) => {
        const page = region.page;
        const img = page && pageImages[page.name];
        if (!img) return null;
        const maxW = 240;
        const s = Math.min(1, maxW / img.width);
        const c = createTag('canvas');
        c.width = Math.round(img.width * s);
        c.height = Math.round(img.height * s);
        const ctx = c.getContext('2d');
        ctx.fillStyle = '#555';
        ctx.fillRect(0, 0, c.width, c.height);
        ctx.drawImage(img, 0, 0, c.width, c.height);
        const rotated = region.degrees === 90;
        const rw = rotated ? region.height : region.width;
        const rh = rotated ? region.width : region.height;
        ctx.fillStyle = 'rgba(255,64,64,0.35)';
        ctx.fillRect(region.x * s, region.y * s, rw * s, rh * s);
        ctx.strokeStyle = '#ff4040';
        ctx.lineWidth = 2;
        ctx.strokeRect(region.x * s, region.y * s, rw * s, rh * s);
        c.className = 'pick-page';
        return c;
    };

    const showDetail = (box, hit) => {
        box.replaceChildren();
        const r = hit.region;
        const page = r.page;
        const rotated = r.degrees === 90;
        const rw = rotated ? r.height : r.width;
        const rh = rotated ? r.width : r.height;
        const line = (k, v) => {
            const row = el('div', 'pick-line');
            row.append(el('span', 'pick-key', k), el('span', 'pick-val', v));
            box.append(row);
        };
        line('Slot', hit.slot.data.name);
        line('Attachment', hit.attachment.name || '-');
        line('Region', r.name || '-');
        line('Page file', page ? page.name : '?');
        line('Position', `x ${r.x}, y ${r.y} (page ${page ? page.width + 'x' + page.height : '?'})`);
        line('Size', `${r.width} x ${r.height}${rotated ? ' (stored rotated, on page ' + rw + ' x ' + rh + ')' : ''}`);
        const piece = pieceCanvas(r);
        if (piece) box.append(el('div', 'pick-caption', 'This piece'), piece);
        const pg = pageCanvas(r);
        if (pg) box.append(el('div', 'pick-caption', 'Where it sits on the page'), pg);
    };

    const render = (hits) => {
        result.replaceChildren();
        if (!hits.length) {
            selected = null;
            result.append(el('div', 'pick-empty', 'No part here. Tap on the model.'));
            return;
        }
        const list = el('div', 'pick-hits');
        const detail = el('div', 'pick-detail');
        const buttons = hits.map((h, i) => {
            const b = el('button', 'pick-hit', (i === 0 ? 'Top: ' : '') + h.label);
            b.addEventListener('click', () => select(i));
            list.append(b);
            return b;
        });
        const select = (i) => {
            selected = hits[i];
            buttons.forEach((b, j) => b.classList.toggle('active', j === i));
            showDetail(detail, hits[i]);
        };
        result.append(el('div', 'pick-caption', hits.length + ' piece(s) under your finger, top first'), list, detail);
        select(0);
    };

    // --- tap detection (a short press that did not move, with a single finger) ---
    let down = null;
    let maxPointers = 0;
    const active = new Set();
    app.view.addEventListener('pointerdown', (e) => {
        active.add(e.pointerId);
        maxPointers = Math.max(maxPointers, active.size);
        if (active.size === 1) down = { x: e.clientX, y: e.clientY, t: performance.now() };
    });
    const finish = (e, canPick) => {
        active.delete(e.pointerId);
        const d = down;
        if (active.size === 0) {
            const single = maxPointers === 1;
            maxPointers = 0;
            down = null;
            if (!canPick || !d || !single || !toggle.checked) return;
            const moved = Math.hypot(e.clientX - d.x, e.clientY - d.y);
            if (moved > 10 || performance.now() - d.t > 600) return;
            const rect = app.view.getBoundingClientRect();
            render(pickAt(e.clientX - rect.left, e.clientY - rect.top));
            // bring the result into view: open the drawer if it is collapsed and scroll it to the top
            if (getById('main').classList.contains('side-collapsed')) getById('toggle-button').click();
            getById('side').scrollTop = 0;
        }
    };
    app.view.addEventListener('pointerup', (e) => finish(e, true));
    app.view.addEventListener('pointercancel', (e) => finish(e, false));
    app.view.addEventListener('pointerleave', (e) => { if (active.has(e.pointerId)) finish(e, false); });

    toggle.addEventListener('change', () => {
        if (!toggle.checked) {
            selected = null;
            result.replaceChildren(el('div', 'pick-empty', 'Turn on, then tap the model.'));
        } else {
            result.replaceChildren(el('div', 'pick-empty', 'Tap a part of the model.'));
        }
    });

    // --- outline of the selected piece, redrawn every frame so it follows the animation ---
    const frame = () => {
        const dpr = window.devicePixelRatio || 1;
        const W = scene.clientWidth, H = scene.clientHeight;
        if (overlay.width !== Math.round(W * dpr) || overlay.height !== Math.round(H * dpr)) {
            overlay.width = Math.round(W * dpr);
            overlay.height = Math.round(H * dpr);
            overlay.style.width = W + 'px';
            overlay.style.height = H + 'px';
        }
        octx.setTransform(dpr, 0, 0, dpr, 0, 0);
        octx.clearRect(0, 0, W, H);
        const spineObj = getSpine();
        if (selected && toggle.checked && spineObj && spineObj.skeleton &&
            selected.slot.getAttachment() === selected.attachment) {
            const w = worldVerts(selected.attachment, selected.slot);
            if (w) {
                octx.beginPath();
                const n = w.hull;
                for (let i = 0; i < n; i++) {
                    const g = spineObj.toGlobal(new PIXI.Point(w.v[i * 2], toLocalY(spineObj, w.v[i * 2 + 1])));
                    if (i === 0) octx.moveTo(g.x, g.y); else octx.lineTo(g.x, g.y);
                }
                octx.closePath();
                octx.fillStyle = 'rgba(255,64,64,0.25)';
                octx.fill();
                octx.strokeStyle = '#ff4040';
                octx.lineWidth = 2;
                octx.stroke();
            }
        }
        requestAnimationFrame(frame);
    };
    requestAnimationFrame(frame);
})();
