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

    const allFinite = (v) => {
        for (let i = 0; i < v.length; i++) if (!isFinite(v[i])) return false;
        return true;
    };

    // world vertices (x,y pairs) of a region / mesh attachment, or null for other attachment types.
    // Older runtimes (3.x / 4.0) want the bone for region attachments, 4.1+ wants the slot: try both.
    const worldVerts = (att, slot) => {
        if (typeof att.computeWorldVertices !== 'function') return null;
        if (att.triangles && att.worldVerticesLength) {
            try {
                const v = new Float32Array(att.worldVerticesLength);
                att.computeWorldVertices(slot, 0, att.worldVerticesLength, v, 0, 2);
                if (allFinite(v)) {
                    return { v, tris: att.triangles, hull: Math.max(3, (att.hullLength || att.worldVerticesLength) / 2) };
                }
            } catch (err) { /* not a mesh we can read */ }
            return null;
        }
        if (att.offset && att.offset.length === 8) {
            for (const arg of [slot.bone, slot]) {
                try {
                    const v = new Float32Array(8);
                    att.computeWorldVertices(arg, v, 0, 2);
                    if (allFinite(v)) return { v, tris: [0, 1, 2, 2, 3, 0], hull: 4 };
                } catch (err) { /* try the other signature */ }
            }
        }
        return null;
    };

    // skeleton world y -> pixi container local y. Found by comparing the model's pixi bounds with the
    // raw vertex range, because runtimes differ in whether they already flip y.
    let ySign = 1;
    const calibrate = (spineObj) => {
        let rawMin = Infinity, rawMax = -Infinity;
        for (const slot of spineObj.skeleton.drawOrder) {
            const att = slot.getAttachment();
            if (!att || slot.color.a <= 0.01 || !regionOf(att, slot)) continue;
            const w = worldVerts(att, slot);
            if (!w) continue;
            for (let i = 1; i < w.v.length; i += 2) {
                if (w.v[i] < rawMin) rawMin = w.v[i];
                if (w.v[i] > rawMax) rawMax = w.v[i];
            }
        }
        let b = null;
        try { b = spineObj.getLocalBounds(); } catch (err) { /* fall back below */ }
        if (!b || !(b.height > 0) || !isFinite(rawMin)) {
            ySign = spineObj.skeleton.scaleY < 0 ? 1 : -1;
            return;
        }
        const same = Math.abs(b.y - rawMin) + Math.abs(b.y + b.height - rawMax);
        const flip = Math.abs(b.y + rawMax) + Math.abs(b.y + b.height + rawMin);
        ySign = same <= flip ? 1 : -1;
    };
    const toLocalY = (spineObj, y) => y * ySign;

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
        calibrate(spineObj);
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

    const pageImage = (page) => {
        if (!page) return null;
        if (typeof pageImages !== 'undefined' && pageImages[page.name]) return pageImages[page.name];
        const bt = page.baseTexture || (page.texture && page.texture.baseTexture);
        const res = bt && bt.resource;
        return (res && res.source) || null;
    };

    // where a region sits on its atlas page: x, y, original size (w x h) and whether it is stored turned 90 degrees
    const regionInfo = (r) => {
        const page = r.page;
        let x = r.x, y = r.y, w = r.width, h = r.height;
        let rot = r.degrees === 90 || r.rotate === true || r.rotate === 90;
        const tx = r.texture;
        if (tx && tx.frame && typeof tx.frame.width === 'number') {
            // PixiJS texture: the frame is the rectangle as stored on the page
            x = tx.frame.x; y = tx.frame.y;
            rot = !!tx.rotate;
            w = rot ? tx.frame.height : tx.frame.width;
            h = rot ? tx.frame.width : tx.frame.height;
        }
        const img = pageImage(page);
        return {
            name: r.name, page, img, x, y, w, h, rot,
            pageW: rot ? h : w, pageH: rot ? w : h,
            pageSizeW: (page && page.width) || (img && img.width) || 0,
            pageSizeH: (page && page.height) || (img && img.height) || 0,
        };
    };

    // cut piece restored to its original orientation
    const pieceCanvas = (i) => {
        if (!i.img) return null;
        const c = createTag('canvas');
        c.width = i.w; c.height = i.h;
        const ctx = c.getContext('2d');
        if (i.rot) {
            // stored turned 90 degrees clockwise: turn it back
            ctx.setTransform(0, -1, 1, 0, 0, i.pageW);
        }
        ctx.drawImage(i.img, i.x, i.y, i.pageW, i.pageH, 0, 0, i.pageW, i.pageH);
        c.className = 'pick-piece';
        return c;
    };

    // whole atlas page, scaled down, with the piece marked
    const pageCanvas = (i) => {
        if (!i.img) return null;
        const s = Math.min(1, 240 / i.img.width);
        const c = createTag('canvas');
        c.width = Math.round(i.img.width * s);
        c.height = Math.round(i.img.height * s);
        const ctx = c.getContext('2d');
        ctx.fillStyle = '#555';
        ctx.fillRect(0, 0, c.width, c.height);
        ctx.drawImage(i.img, 0, 0, c.width, c.height);
        ctx.fillStyle = 'rgba(255,64,64,0.35)';
        ctx.fillRect(i.x * s, i.y * s, i.pageW * s, i.pageH * s);
        ctx.strokeStyle = '#ff4040';
        ctx.lineWidth = 2;
        ctx.strokeRect(i.x * s, i.y * s, i.pageW * s, i.pageH * s);
        c.className = 'pick-page';
        return c;
    };

    const showDetail = (box, hit) => {
        box.replaceChildren();
        const i = regionInfo(hit.region);
        const line = (k, v) => {
            const row = el('div', 'pick-line');
            row.append(el('span', 'pick-key', k), el('span', 'pick-val', v));
            box.append(row);
        };
        line('Slot', hit.slot.data.name);
        line('Attachment', hit.attachment.name || '-');
        line('Region', i.name || '-');
        line('Page file', i.page ? i.page.name : '?');
        line('Position', `x ${i.x}, y ${i.y} (page ${i.pageSizeW}x${i.pageSizeH})`);
        line('Size', `${i.w} x ${i.h}${i.rot ? ' (stored rotated, on page ' + i.pageW + ' x ' + i.pageH + ')' : ''}`);
        const piece = pieceCanvas(i);
        if (piece) box.append(el('div', 'pick-caption', 'This piece'), piece);
        const pg = pageCanvas(i);
        if (pg) box.append(el('div', 'pick-caption', 'Where it sits on the page'), pg);
        if (!piece) box.append(el('div', 'pick-empty', 'Atlas image not available for preview.'));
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
