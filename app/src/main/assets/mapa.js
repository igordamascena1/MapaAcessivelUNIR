'use strict';
const campus = {lat: -8.83525, lon: -63.94064};
const mapa = document.getElementById('mapa');
const mosaico = document.getElementById('ladrilhos');
const marcas = document.getElementById('marcas');
const posicao = document.getElementById('posicao');
const aviso = document.getElementById('aviso');
const tiles = new Map(), dedos = new Map();
let zoom = 17, centro = projetar(campus.lat, campus.lon);
let angulo = 0;
let pontos = [], escolhido = -1, local = null, quadro = 0;
let gesto = null, mudou = false, toqueAnterior = null, espera = null;
let movimento = 0;

function limitar(v, min, max) { return Math.max(min, Math.min(max, v)); }
function envolver(x) { return ((x % 1) + 1) % 1; }
function projetar(lat, lon) {
    const rad = limitar(lat, -85.05112878, 85.05112878) * Math.PI / 180;
    return {x: envolver((lon + 180) / 360), y: (1 - Math.asinh(Math.tan(rad)) / Math.PI) / 2};
}
function coordenada(x, y) {
    return {lat: Math.atan(Math.sinh(Math.PI * (1 - 2 * limitar(y, 0, 1)))) * 180 / Math.PI,
            lon: envolver(x) * 360 - 180};
}
function escala() { return 256 * Math.pow(2, zoom); }
function girar(x, y, rad) {
    const c = Math.cos(rad), s = Math.sin(rad);
    return {x: x * c - y * s, y: x * s + y * c};
}
function deslocamento(px, py) {
    return girar(px - mapa.clientWidth / 2, py - mapa.clientHeight / 2, -angulo);
}
function mundo(px, py) {
    const delta = deslocamento(px, py);
    return {x: centro.x + delta.x / escala(), y: centro.y + delta.y / escala()};
}
function fixar(p, px, py) {
    const delta = deslocamento(px, py);
    centro.x = envolver(p.x - delta.x / escala());
    centro.y = limitar(p.y - delta.y / escala(), 0, 1);
}
function posicionar(elemento, lat, lon) {
    const p = projetar(lat, lon);
    const delta = girar(envolver(p.x - centro.x + 0.5) - 0.5, p.y - centro.y, angulo);
    elemento.style.left = (mapa.clientWidth / 2 + delta.x * escala()) + 'px';
    elemento.style.top = (mapa.clientHeight / 2 + delta.y * escala()) + 'px';
}
function agendar() {
    if (!quadro) quadro = requestAnimationFrame(() => { quadro = 0; desenhar(); });
}
function desenhar() {
    const z = limitar(Math.floor(zoom), 2, 19), n = Math.pow(2, z), lado = escala() / n;
    const largura = mapa.clientWidth / 2, altura = mapa.clientHeight / 2;
    const cx = centro.x * n * lado, cy = centro.y * n * lado;
    const c = Math.abs(Math.cos(angulo)), s = Math.abs(Math.sin(angulo));
    const alcanceX = largura * c + altura * s, alcanceY = altura * c + largura * s;
    const ox = cx - largura, oy = cy - altura;
    mosaico.style.transform = 'rotate(' + angulo + 'rad)';
    const usados = new Set();
    for (let y = Math.max(0, Math.floor((cy - alcanceY) / lado)); y <= Math.min(n - 1, Math.floor((cy + alcanceY) / lado)); y++) {
        for (let x = Math.floor((cx - alcanceX) / lado); x <= Math.floor((cx + alcanceX) / lado); x++) {
            const chave = z + '/' + x + '/' + y;
            usados.add(chave);
            let img = tiles.get(chave);
            if (!img) {
                img = document.createElement('img'); img.alt = ''; img.draggable = false;
                img.onerror = () => { img.dataset.erro = '1'; if (img.parentNode) aviso.hidden = false; };
                img.src = 'https://tile.openstreetmap.org/' + z + '/' + ((x % n + n) % n) + '/' + y + '.png';
                mosaico.appendChild(img); tiles.set(chave, img);
            }
            const left = Math.round(x * lado - ox), top = Math.round(y * lado - oy);
            Object.assign(img.style, {left:left+'px',top:top+'px',width:(Math.round((x+1)*lado-ox)-left)+'px',height:(Math.round((y+1)*lado-oy)-top)+'px'});
        }
    }
    tiles.forEach((img, chave) => { if (!usados.has(chave)) { img.remove(); tiles.delete(chave); } });
    aviso.hidden = !Array.from(tiles.values()).some(img => img.dataset.erro);
    pontos.forEach((p,i) => posicionar(marcas.children[i], p.lat, p.lon));
    posicao.hidden = !local;
    if (local) posicionar(posicao, local.lat, local.lon);
}
function exibirPontos(novos, id) {
    pontos = novos; escolhido = id; marcas.textContent = '';
    pontos.forEach(p => {
        const botao = document.createElement('button'), fundo = document.createElement('span'), desenho = document.createElement('img');
        botao.className = 'marca ' + (p.cat === 'Elevador' ? 'elevador' : p.cat === 'Obstáculo' ? 'obstaculo' : 'rampa');
        botao.setAttribute('aria-label', p.titulo + ', ' + p.cat);
        botao.setAttribute('aria-pressed', String(p.id === escolhido));
        desenho.alt = ''; desenho.draggable = false;
        desenho.src = p.cat === 'Rampa' ? '/icone_cadeira.png' : p.cat === 'Elevador' ? '/icone_elevador.png' : '/icone_barreira.png';
        fundo.appendChild(desenho); botao.appendChild(fundo);
        botao.onclick = e => { e.stopPropagation(); Android.selecionar(p.id); };
        marcas.appendChild(botao);
    });
    agendar();
}
function pararMovimento() {
    cancelAnimationFrame(movimento);
    movimento = 0;
}
function irPara(lat, lon, nivel) {
    pararMovimento();
    centro = projetar(lat, lon);
    zoom = limitar(nivel, 2, 19);
    agendar();
    informarVista();
}
function enquadrarPontos() {
    if (!pontos.length) return;

    const posicoes = pontos.map(p => projetar(p.lat, p.lon)).sort((a, b) => a.x - b.x);
    let inicio = posicoes[0].x, maiorIntervalo = 0;
    posicoes.forEach((p, i) => {
        const proximo = i + 1 < posicoes.length ? posicoes[i + 1].x : posicoes[0].x + 1;
        if (proximo - p.x > maiorIntervalo) {
            maiorIntervalo = proximo - p.x;
            inicio = envolver(proximo);
        }
    });

    let esquerda = Infinity, direita = -Infinity, topo = Infinity, base = -Infinity;
    posicoes.forEach(p => {
        const deslocado = girar(envolver(p.x - inicio), p.y, angulo);
        esquerda = Math.min(esquerda, deslocado.x);
        direita = Math.max(direita, deslocado.x);
        topo = Math.min(topo, deslocado.y);
        base = Math.max(base, deslocado.y);
    });
    const meio = girar((esquerda + direita) / 2, (topo + base) / 2, -angulo);
    const alvo = coordenada(inicio + meio.x, meio.y);
    const largura = Math.max(1, mapa.clientWidth - 96);
    const altura = Math.max(1, mapa.clientHeight - 96);
    const nivel = Math.log2(Math.min(largura / (direita - esquerda), altura / (base - topo)) / 256);
    irPara(alvo.lat, alvo.lon, Math.min(17, nivel));
}
function alinharNorte() {
    pararMovimento();
    clearTimeout(espera);
    toqueAnterior = null;
    const origem = angulo;
    if (origem === 0) return;
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
        angulo = 0;
        agendar();
        return;
    }
    const inicio = performance.now();
    function animar(agora) {
        const progresso = limitar((agora - inicio) / 350, 0, 1);
        const avanco = 1 - Math.pow(1 - progresso, 3);
        angulo = progresso < 1 ? origem * (1 - avanco) : 0;
        agendar();
        if (progresso < 1) {
            movimento = requestAnimationFrame(animar);
        } else {
            movimento = 0;
        }
    }
    movimento = requestAnimationFrame(animar);
}
function mostrarLocal(lat, lon) { local = {lat:lat,lon:lon}; irPara(lat, lon, 17); }
function ocultarLocal() { local = null; posicao.hidden = true; }
function informarVista() { const c = coordenada(centro.x, centro.y); Android.vista(c.lat,c.lon,zoom); }
function aproximar(delta, x, y) {
    pararMovimento();
    const base = mundo(x,y);
    zoom = limitar(zoom + delta, 2, 19); fixar(base,x,y); agendar(); informarVista();
}
function cadastrar(x,y) {
    const p = mundo(x,y), c = coordenada(p.x,p.y);
    Android.cadastrar(c.lat,c.lon);
}
function prepararGesto() {
    const a = Array.from(dedos.values());
    if (!a.length) { gesto = null; return; }
    const x = a.length === 1 ? a[0].x : (a[0].x+a[1].x)/2, y = a.length === 1 ? a[0].y : (a[0].y+a[1].y)/2;
    gesto = {x:x,y:y,base:mundo(x,y),zoom:zoom,dist:a.length < 2 ? 0 : Math.max(1,Math.hypot(a[0].x-a[1].x,a[0].y-a[1].y))};
    gesto.angulo = angulo;
    if (a.length > 1) gesto.direcao = Math.atan2(a[1].y - a[0].y, a[1].x - a[0].x);
}
mapa.onpointerdown = e => {
    if (e.target.closest('button') || e.button !== 0) return;
    pararMovimento();
    if (!dedos.size) mudou = false;
    dedos.set(e.pointerId,{x:e.clientX,y:e.clientY}); mapa.setPointerCapture(e.pointerId);
    if (dedos.size > 1) { mudou = true; clearTimeout(espera); toqueAnterior = null; }
    prepararGesto();
};
mapa.onpointermove = e => {
    if (!dedos.has(e.pointerId) || !gesto) return;
    dedos.set(e.pointerId,{x:e.clientX,y:e.clientY});
    const a = Array.from(dedos.values());
    if (a.length === 1) {
        if (!mudou && Math.hypot(a[0].x-gesto.x,a[0].y-gesto.y) < 6) return;
        mudou = true; fixar(gesto.base,a[0].x,a[0].y);
    } else {
        const d = Math.max(1,Math.hypot(a[0].x-a[1].x,a[0].y-a[1].y));
        zoom = limitar(gesto.zoom + Math.log2(d/gesto.dist),2,19);
        const giro = gesto.angulo + Math.atan2(a[1].y - a[0].y, a[1].x - a[0].x) - gesto.direcao;
        angulo = Math.atan2(Math.sin(giro), Math.cos(giro));
        fixar(gesto.base,(a[0].x+a[1].x)/2,(a[0].y+a[1].y)/2);
    }
    agendar();
};
function soltar(e) {
    if (!dedos.has(e.pointerId)) return;
    dedos.delete(e.pointerId);
    if (!mudou && e.type === 'pointerup') {
        const x = e.clientX, y = e.clientY, agora = Date.now();
        if (toqueAnterior && agora-toqueAnterior.t < 300 && Math.hypot(x-toqueAnterior.x,y-toqueAnterior.y)<30) {
            clearTimeout(espera); toqueAnterior=null; aproximar(1,x,y);
        } else {
            clearTimeout(espera);
            toqueAnterior={x:x,y:y,t:agora};
            espera=setTimeout(() => { toqueAnterior=null; cadastrar(x,y); },300);
        }
    }
    prepararGesto(); informarVista();
}
mapa.onpointerup=soltar; mapa.onpointercancel=soltar;
document.getElementById('mais').onclick=()=>aproximar(1,mapa.clientWidth/2,mapa.clientHeight/2);
document.getElementById('menos').onclick=()=>aproximar(-1,mapa.clientWidth/2,mapa.clientHeight/2);
document.getElementById('campus').onclick=()=>irPara(campus.lat,campus.lon,17);
document.getElementById('cadastro').onclick=()=>cadastrar(mapa.clientWidth/2,mapa.clientHeight/2);
aviso.onclick=()=>{tiles.forEach((img,k)=>{if(img.dataset.erro){img.remove();tiles.delete(k);}});agendar();};
window.addEventListener('resize',agendar);
if (window.ResizeObserver) new ResizeObserver(agendar).observe(mapa);
agendar();
