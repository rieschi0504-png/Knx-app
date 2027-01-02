/* Raum-Dashboard 2.0 – erzeugt aus quelle/raum-dashboard.js (esbuild, chrome69) */
const ALLE = "__haus__";
const KATEGORIEN = [
  { id: "licht", name: "Licht", bild: "lampen" },
  { id: "rollladen", name: "Rollläden", bild: "rollladen" },
  { id: "tor", name: "Tor", bild: "garage" },
  { id: "kameras", name: "Kameras", bild: "kamera" },
  { id: "klima", name: "Klima", bild: "thermostat" },
  { id: "medien", name: "Medien", bild: "fernseher" },
  { id: "gong", name: "Gong", bild: "gong" },
  { id: "sicherheit", name: "Sicherheit", bild: "melder" },
  { id: "geraete", name: "Geräte", bild: "steckdose" },
  { id: "sensoren", name: "Sensoren", bild: "sensor" }
];
const SICHER_KLASSEN = ["motion", "occupancy", "presence", "door", "window", "opening", "garage_door", "smoke", "gas", "carbon_monoxide", "moisture", "tamper", "safety", "lock", "vibration", "problem"];
const TORE = ["garage", "gate", "door"];
const TOR_WORT = /(^|[^a-zäöüß])((garagen?|hof|roll|schiebe|sektional|einfahrts?|schwing)[\s_-]*)?tor([\s_-]*(öffner|oeffner|taster|antrieb|impuls))?(?![a-zäöüß])/i;
const TOR_NICHT = /licht|lampe|leucht|steckdose|kamera|sperr|automatik/i;
const istTor = (n) => TOR_WORT.test(n) && !TOR_NICHT.test(n);
const KAMERA_RAUM = /au(ß|ss)en|garage/i;
const KLAENGE = [
  { id: "kirche", name: "Kirchenglocke", icon: "mdi:church", fest: 1.75, schlag: 2 },
  { id: "westminster", name: "Westminster", icon: "mdi:clock-outline", fest: 14.19, schlag: 1.9 },
  { id: "kuckuck", name: "Kuckuck", icon: "mdi:bird", fest: 0.5, schlag: 1.25 },
  { id: "aufzug", name: "Aufzug", icon: "mdi:elevator-passenger", fest: 2.55, schlag: 0 },
  { id: "dingdong", name: "Türklingel", icon: "mdi:bell-ring", fest: 3.35, schlag: 0 },
  { id: "bahnhof", name: "Bahnhof", icon: "mdi:train", fest: 3.55, schlag: 0 },
  { id: "klangschale", name: "Klangschale", icon: "mdi:bowl", fest: 4.25, schlag: 0 },
  { id: "harfe", name: "Harfe", icon: "mdi:music", fest: 3.55, schlag: 0 },
  { id: "digital", name: "Digitaluhr", icon: "mdi:watch", fest: 1.05, schlag: 0 },
  { id: "schlitten", name: "Schlitten", icon: "mdi:snowflake", fest: 3.05, schlag: 0 }
];
const ANSAGEN = [
  ["Uhrzeit", "Es ist {uhrzeit}."],
  ["Mit Gruß", "{gruss}! Es ist {uhrzeit}."],
  ["Mit Wetter", "Es ist {uhrzeit}. Draußen sind es {temperatur} Grad."]
];
const DURCHSAGEN = ["Essen ist fertig!", "Kommt mal bitte!", "Wir müssen los!", "Schlafenszeit!"];
const SENDER_TIPPS = ["MDR", "NDR", "radio SAW", "Radio Brocken", "Deutschlandfunk", "Rock Antenne", "80er", "Weihnachten"];
const MEDIEN_TEXT = { off: "Aus", standby: "Aus", idle: "Bereit", on: "An", playing: "Läuft", paused: "Pause", buffering: "Lädt …", unavailable: "Nicht verfügbar", unknown: "Unbekannt" };
const GONG_ID = "raum_gong";
const DURCHSAGE_ID = "raum_durchsage";
const GONG_FASSUNG = 3;
const PIPER = { thorsten: ["Thorsten", "Mann"], karlsson: ["Karlsson", "Mann"], pavoque: ["Pavoque", "Mann"], kerstin: ["Kerstin", "Frau"], ramona: ["Ramona", "Frau"], eva_k: ["Eva", "Frau"] };
const GUETE = { high: "beste Qualität", medium: "gute Qualität", low: "einfach", x_low: "sehr einfach" };
const LAUNEN = [["amused", "amüsiert"], ["whisper", "flüstert"], ["sleepy", "müde"], ["surprised", "überrascht"], ["angry", "wütend"], ["drunk", "betrunken"]];
const GONG_ORDNER = "media-source://media_source/local/raum_gong";
const ALTE_ANSAGE = /gong|st(u|ü|ue)nd|uhrzeit|ansage|glocke|hourly|chime/i;
const klangUrl = (k, n) => new URL(`klaenge/${k.id}${k.schlag ? `-${n}` : ""}.mp3`, import.meta.url).href;
const heute = () => {
  const d = /* @__PURE__ */ new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
};
const MESSWERTE = [
  { k: "temperature", name: "Temperatur", icon: "mdi:thermometer" },
  { k: "humidity", name: "Luftfeuchte", icon: "mdi:water-percent" },
  { k: "illuminance", name: "Helligkeit", icon: "mdi:brightness-5" },
  { k: "pm25", name: "Feinstaub", icon: "mdi:molecule" },
  { k: "carbon_dioxide", name: "CO₂", icon: "mdi:molecule-co2" },
  { k: "volatile_organic_compounds", name: "Luftqualität", icon: "mdi:air-filter" },
  { k: "wind_speed", name: "Wind", icon: "mdi:weather-windy" },
  { k: "power", name: "Leistung", icon: "mdi:flash" },
  { k: "pressure", name: "Luftdruck", icon: "mdi:gauge" }
];
const SENSOR_KLASSEN = [...MESSWERTE.map((m) => m.k), "energy", "pm10", "pm1", "aqi", "atmospheric_pressure", "water", "gas", "precipitation", "precipitation_intensity", "moisture", "volatile_organic_compounds_parts", "irradiance", "volume", "volume_storage"];
const RAUM_ICONS = [
  [/wohn|living/i, "mdi:sofa-outline"],
  [/küche|kueche|kochen/i, "mdi:silverware-fork-knife"],
  [/ess/i, "mdi:table-chair"],
  [/schlaf/i, "mdi:bed-outline"],
  [/bad|dusch/i, "mdi:shower"],
  [/wc|toilette/i, "mdi:toilet"],
  [/kind/i, "mdi:teddy-bear"],
  [/büro|buero|arbeit/i, "mdi:desk"],
  [/flur|diele|eingang/i, "mdi:door-open"],
  [/garage|carport/i, "mdi:garage"],
  [/pool/i, "mdi:pool"],
  [/garten|terrasse|außen|aussen|balkon/i, "mdi:tree-outline"],
  [/hwr|wirtschaft|wasch/i, "mdi:washing-machine"],
  [/keller|technik/i, "mdi:stairs-down"],
  [/dach/i, "mdi:home-roof"],
  [/gast|gäste/i, "mdi:bed-double-outline"]
];
const STANDARD_ICON = {
  light: "mdi:lightbulb",
  cover: "mdi:window-shutter",
  climate: "mdi:radiator",
  media_player: "mdi:speaker",
  lock: "mdi:lock",
  alarm_control_panel: "mdi:shield-home",
  camera: "mdi:cctv",
  switch: "mdi:power-socket-de",
  fan: "mdi:fan",
  scene: "mdi:palette",
  button: "mdi:garage",
  input_button: "mdi:garage",
  script: "mdi:play",
  binary_sensor: "mdi:shield-home",
  sensor: "mdi:eye",
  person: "mdi:account"
};
const KLASSEN_ICON = {
  motion: "mdi:motion-sensor",
  occupancy: "mdi:motion-sensor",
  presence: "mdi:motion-sensor",
  door: "mdi:door",
  window: "mdi:window-closed-variant",
  opening: "mdi:window-closed-variant",
  garage_door: "mdi:garage",
  garage: "mdi:garage",
  gate: "mdi:gate",
  smoke: "mdi:smoke-detector",
  moisture: "mdi:water-alert",
  tv: "mdi:television",
  speaker: "mdi:speaker",
  energy: "mdi:lightning-bolt"
};
MESSWERTE.forEach((m) => {
  KLASSEN_ICON[m.k] = m.icon;
});
const svg = (inhalt) => `<svg viewBox="0 0 120 120" aria-hidden="true">${inhalt}</svg>`;
const BILDER = {
  sofa: () => svg(`
    <defs><linearGradient id="sf" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#f1ece4"/><stop offset="1" stop-color="#bdb5a8"/></linearGradient></defs>
    <ellipse cx="60" cy="95" rx="50" ry="4" fill="#0003"/>
    <path d="M22 84v9M98 84v9M44 86v7M76 86v7" stroke="#8a6a4a" stroke-width="4" stroke-linecap="round"/>
    <rect x="18" y="38" width="42" height="34" rx="9" fill="url(#sf)"/><rect x="60" y="38" width="42" height="34" rx="9" fill="url(#sf)"/>
    <path d="M60 42v26" stroke="#a59c8e" stroke-width="1.5"/>
    <rect x="16" y="62" width="88" height="24" rx="7" fill="#d9d2c6"/><path d="M60 63v14" stroke="#a59c8e" stroke-width="1.5"/>
    <rect x="16" y="75" width="88" height="12" rx="6" fill="#b3aa9c"/>
    <rect x="8" y="53" width="17" height="34" rx="8" fill="#e6dfd4"/><rect x="95" y="53" width="17" height="34" rx="8" fill="#cbc3b6"/>
    <rect x="29" y="47" width="21" height="18" rx="5" fill="#7d8fb3" transform="rotate(-8 40 56)"/>`),
  lampen: (d) => {
    const an = d.an;
    const glas = an ? "url(#la)" : "url(#lo)";
    const sockel = (x, y, w) => `<path d="M${x} ${y}h${w}l-1 13q-${w / 2 - 1} 5-${w - 2} 0z" fill="url(#ls)"/><path d="M${x} ${y + 4}h${w}M${x} ${y + 8}h${w}" stroke="#6d6f75" stroke-width="1.3"/>`;
    return svg(`
    <defs>
      <radialGradient id="la" cx=".5" cy=".4" r=".7"><stop offset="0" stop-color="#fffdf2"/><stop offset=".6" stop-color="#ffeeb8"/><stop offset="1" stop-color="#ffd879"/></radialGradient>
      <radialGradient id="lo" cx=".4" cy=".3" r=".8"><stop offset="0" stop-color="#fbfbfd"/><stop offset="1" stop-color="#aab1c1"/></radialGradient>
      <linearGradient id="ls"><stop offset="0" stop-color="#8d8f96"/><stop offset=".45" stop-color="#f0f0f2"/><stop offset="1" stop-color="#85878e"/></linearGradient>
      <linearGradient id="lw"><stop offset="0" stop-color="#d2d5dd"/><stop offset=".4" stop-color="#fff"/><stop offset="1" stop-color="#bfc4cf"/></linearGradient>
      <radialGradient id="lg"><stop offset="0" stop-color="#ffe9a8" stop-opacity=".75"/><stop offset="1" stop-color="#ffe9a8" stop-opacity="0"/></radialGradient>
    </defs>
    ${an ? '<circle cx="60" cy="46" r="58" fill="url(#lg)"/>' : ""}
    <path d="M60 8c17 0 27 12 27 27 0 13-9 19-12 30H45c-3-11-12-17-12-30C33 20 43 8 60 8z" fill="${glas}"/>
    <path d="M45 63h30l-3 16H48z" fill="url(#lw)"/>${sockel(51, 79, 18)}
    <circle cx="26" cy="58" r="18" fill="${glas}"/><path d="M15 70h22l-4 14H19z" fill="url(#lw)"/>${sockel(20, 84, 12)}
    <path d="M95 34c9 11 13 22 11 33l-3 9H87l-3-9c-2-11 2-22 11-33z" fill="${glas}"/><path d="M87 74h16l-3 13H90z" fill="url(#lw)"/>${sockel(89, 87, 12)}`);
  },
  rollladen: (d) => {
    var _a;
    const zu = Math.max(0, Math.min(100, 100 - ((_a = d.pos) != null ? _a : 50)));
    const h = 8 + zu * 0.7;
    let lam = "";
    for (let y = 26; y < 24 + h; y += 7) lam += `<path d="M24 ${y + 5.5}h72" stroke="#9299a8" stroke-width="1.2"/>`;
    return svg(`
    <defs><linearGradient id="rh" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#8ec5ef"/><stop offset="1" stop-color="#e3f3fc"/></linearGradient>
    <linearGradient id="rl" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#d9dde5"/><stop offset="1" stop-color="#bfc5d1"/></linearGradient></defs>
    <rect x="16" y="14" width="88" height="94" rx="5" fill="#f4f5f8"/>
    <rect x="24" y="24" width="72" height="78" fill="url(#rh)"/>
    <circle cx="80" cy="58" r="7" fill="#fff3b8"/><path d="M24 90q18-16 36-5t36-7v24H24z" fill="#79a865"/>
    <path d="M60 24v78" stroke="#f4f5f8" stroke-width="5"/>
    <rect x="24" y="24" width="72" height="${h}" fill="url(#rl)"/>${lam}
    <rect x="22" y="${22 + h}" width="76" height="4" rx="2" fill="#7d8494"/>
    <rect x="13" y="10" width="94" height="15" rx="4" fill="#fff"/><path d="M13 21q0 4 4 4h86q4 0 4-4z" fill="#ccd1db"/>
    <rect x="11" y="103" width="98" height="7" rx="3" fill="#dfe2e9"/>`);
  },
  garage: (d) => {
    var _a;
    const auf = Math.max(0, Math.min(100, (_a = d.pos) != null ? _a : 0));
    const h = 54 * (1 - auf / 100);
    let sek = "";
    for (let y = 44 + h - 13.5; y > 44; y -= 13.5) sek += `<path d="M26 ${y}h68" stroke="#a3aaba" stroke-width="1.4"/>`;
    return svg(`
    <defs><linearGradient id="gw" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#f3f4f7"/><stop offset="1" stop-color="#cfd4de"/></linearGradient>
    <linearGradient id="gt" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#e4e7ed"/><stop offset="1" stop-color="#c3c9d5"/></linearGradient></defs>
    <ellipse cx="60" cy="101" rx="52" ry="4" fill="#0003"/>
    <path d="M14 38h92v62H14z" fill="url(#gw)"/><path d="M60 8L112 36v6H8v-6z" fill="#414a5e"/><path d="M8 38h104v4H8z" fill="#2f3646"/>
    <path d="M26 44h68v54H26z" fill="#1f2430"/>
    <path d="M36 92v-10q0-4 4-5l5-11q1-3 5-3h20q4 0 5 3l5 11q4 1 4 5v10z" fill="#c4574a"/><path d="M47 76l4-9h18l4 9z" fill="#a9c6dd"/>
    <circle cx="43" cy="83" r="3" fill="#ffeeb8"/><circle cx="77" cy="83" r="3" fill="#ffeeb8"/><path d="M39 92h8v5h-8zM73 92h8v5h-8z" fill="#101319"/>
    <rect x="26" y="44" width="68" height="${h}" fill="url(#gt)"/>${sek}
    ${h > 8 ? `<rect x="54" y="${44 + h - 6}" width="12" height="2.5" rx="1" fill="#5c6474"/>` : ""}`);
  },
  kamera: () => svg(`
    <defs><linearGradient id="kb" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#fff"/><stop offset=".6" stop-color="#e3e6ec"/><stop offset="1" stop-color="#b3bac8"/></linearGradient>
    <radialGradient id="kl" cx=".38" cy=".35" r=".75"><stop offset="0" stop-color="#6d8fc4"/><stop offset=".45" stop-color="#20304f"/><stop offset="1" stop-color="#070b14"/></radialGradient></defs>
    <rect x="92" y="60" width="14" height="46" rx="5" fill="#c3c9d5"/><path d="M96 88H70q-7 0-7-7V68h11v9h22z" fill="#9aa2b3"/>
    <g transform="rotate(-9 60 48)"><path d="M14 27h84q9 0 9 9v6H8v-9q0-6 6-6z" fill="#8b93a5"/>
    <rect x="16" y="32" width="82" height="38" rx="15" fill="url(#kb)"/><rect x="10" y="31" width="36" height="40" rx="17" fill="#262b37"/>
    <circle cx="28" cy="51" r="14" fill="#11151e"/><circle cx="28" cy="51" r="10.5" fill="url(#kl)"/><circle cx="24.5" cy="47" r="2.6" fill="#dfeaff"/>
    <circle cx="84" cy="51" r="3" fill="#5fd08a"/></g>`),
  thermostat: (d) => {
    var _a;
    return svg(`
    <defs><linearGradient id="tr" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#9a9da5"/><stop offset=".5" stop-color="#4b4d54"/><stop offset="1" stop-color="#85888f"/></linearGradient>
    <linearGradient id="tg" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#2b2e36"/><stop offset="1" stop-color="#0b0c10"/></linearGradient></defs>
    <rect x="12" y="14" width="96" height="96" rx="20" fill="#0003"/>
    <rect x="12" y="10" width="96" height="96" rx="20" fill="url(#tr)"/><rect x="17" y="15" width="86" height="86" rx="16" fill="url(#tg)"/>
    <path d="M37 82a31 31 0 1 1 46 0" fill="none" stroke="#3b3f4b" stroke-width="4" stroke-linecap="round"/>
    <path d="M37 82a31 31 0 0 1 14-50" fill="none" stroke="${d.heizt ? "#ff9a4d" : "#7fa8e8"}" stroke-width="4" stroke-linecap="round"/>
    <text x="60" y="68" text-anchor="middle" font-size="21" font-weight="500" fill="#fff" font-family="Roboto,sans-serif">${(_a = d.temp) != null ? _a : "--"}</text>
    <text x="60" y="88" text-anchor="middle" font-size="9" fill="#a9afbd" font-family="Roboto,sans-serif">${d.temp != null ? "°C" : ""}</text>`);
  },
  fernseher: (d) => svg(`
    <defs><linearGradient id="fh" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#2d6fa8"/><stop offset="1" stop-color="#bfe0ee"/></linearGradient></defs>
    <ellipse cx="60" cy="99" rx="38" ry="3" fill="#0003"/>
    <path d="M52 86h16l3 10H49z" fill="#24262c"/><rect x="34" y="95" width="52" height="4" rx="2" fill="#34373f"/>
    <rect x="4" y="22" width="112" height="66" rx="4" fill="#17191e"/>
    ${d.an ? `<rect x="7" y="25" width="106" height="60" fill="url(#fh)"/><circle cx="90" cy="38" r="6" fill="#fff6d0"/>
    <path d="M7 85V62l20-18 14 13 18-22 24 27 12-9 18 17v15z" fill="#38577a"/><path d="M59 35l24 27-10-3-7 6-6-10-8 6-6-10z" fill="#fff"/>
    <path d="M7 85V74q26-9 53 0t53-3v14z" fill="#1d3a52"/>` : `<rect x="7" y="25" width="106" height="60" fill="#0a0b0e"/><path d="M7 25h58L31 85H7z" fill="#fff" opacity=".06"/>`}`),
  lautsprecher: (d) => svg(`
    <defs><linearGradient id="lk" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#fbfbfd"/><stop offset="1" stop-color="#bcc3d0"/></linearGradient>
    <radialGradient id="lm" cx=".4" cy=".35" r=".8"><stop offset="0" stop-color="#5b6377"/><stop offset="1" stop-color="#171b26"/></radialGradient></defs>
    <ellipse cx="60" cy="110" rx="34" ry="4" fill="#0003"/>
    <rect x="29" y="12" width="62" height="96" rx="15" fill="url(#lk)"/><rect x="35" y="22" width="50" height="78" rx="10" fill="#2a3040"/>
    <circle cx="60" cy="39" r="9" fill="url(#lm)" stroke="#4a5266" stroke-width="2"/>
    <circle cx="60" cy="74" r="20" fill="url(#lm)" stroke="#4a5266" stroke-width="2.5"/><circle cx="60" cy="74" r="7" fill="#0e121b"/>
    <circle cx="60" cy="17" r="1.8" fill="${d.an ? "#5fd08a" : "#9aa1af"}"/>
    ${d.an ? '<path d="M19 48q-8 12 0 25M101 48q8 12 0 25M10 40q-12 20 0 41M110 40q12 20 0 41" fill="none" stroke="#ffe49a" stroke-width="3" stroke-linecap="round"/>' : ""}`),
  gong: (d) => svg(`
    <defs><linearGradient id="go"><stop offset="0" stop-color="${d.an ? "#c98a1f" : "#8d94a3"}"/><stop offset=".35" stop-color="${d.an ? "#ffe49a" : "#eef0f4"}"/><stop offset="1" stop-color="${d.an ? "#c07f17" : "#8a91a1"}"/></linearGradient></defs>
    <ellipse cx="60" cy="110" rx="34" ry="4" fill="#0003"/>
    <circle cx="60" cy="16" r="7" fill="none" stroke="${d.an ? "#d49a35" : "#a3aab8"}" stroke-width="5"/>
    <circle cx="60" cy="97" r="9" fill="${d.an ? "#a86d12" : "#7d8494"}"/>
    <path d="M60 22c20 0 27 15 28 34 1 17 5 24 13 31v6H19v-6c8-7 12-14 13-31 1-19 8-34 28-34z" fill="url(#go)"/>
    <path d="M19 87h82v6H19z" fill="${d.an ? "#a86d12" : "#7d8494"}"/><path d="M33 74h54" stroke="${d.an ? "#b87a1a" : "#939aa9"}" stroke-width="2"/>
    ${d.an ? '<path d="M16 44q-7 12-3 26M104 44q7 12 3 26M7 38q-10 17-4 38M113 38q10 17 4 38" fill="none" stroke="#ffe49a" stroke-width="3" stroke-linecap="round"/>' : ""}`),
  melder: (d) => svg(`
    <defs><linearGradient id="mk"><stop offset="0" stop-color="#fff"/><stop offset=".65" stop-color="#eceef2"/><stop offset="1" stop-color="#b4bac7"/></linearGradient>
    <radialGradient id="ml" cx=".35" cy=".3" r=".8"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#b7bdca"/></radialGradient></defs>
    <ellipse cx="62" cy="110" rx="26" ry="4" fill="#0003"/>
    <rect x="36" y="8" width="54" height="102" rx="27" fill="#a9b0be"/><rect x="30" y="8" width="54" height="102" rx="27" fill="url(#mk)"/>
    <circle cx="57" cy="37" r="20" fill="#cfd4dd"/><circle cx="57" cy="36" r="18" fill="url(#ml)"/>
    <path d="M42 30q15 7 30 0M40 38q17 7 34 0M43 46q14 5 28 0M57 18v36M48 21q-5 15 1 31M66 21q5 15-1 31" fill="none" stroke="#a5acba" stroke-width=".9"/>
    <circle cx="57" cy="72" r="3" fill="${d.aktiv ? "#ff7a4d" : "#b9bfcb"}"/>`),
  steckdose: () => svg(`
    <defs><linearGradient id="st" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#d0d4de"/></linearGradient>
    <radialGradient id="si"><stop offset="0" stop-color="#d4d8e1"/><stop offset="1" stop-color="#b3b9c6"/></radialGradient></defs>
    <rect x="14" y="17" width="92" height="92" rx="13" fill="#0003"/><rect x="14" y="13" width="92" height="92" rx="13" fill="url(#st)"/>
    <circle cx="60" cy="59" r="36" fill="#eef0f4"/><circle cx="60" cy="59" r="32" fill="url(#si)"/>
    <circle cx="46" cy="59" r="5" fill="#33363e"/><circle cx="74" cy="59" r="5" fill="#33363e"/>
    <rect x="55" y="25" width="10" height="11" rx="2" fill="#8d94a3"/><rect x="55" y="82" width="10" height="11" rx="2" fill="#8d94a3"/>`),
  sensor: () => svg(`
    <defs><linearGradient id="se" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#fff"/><stop offset="1" stop-color="#c9ceda"/></linearGradient></defs>
    <rect x="18" y="20" width="84" height="84" rx="22" fill="#0003"/><rect x="18" y="16" width="84" height="84" rx="22" fill="url(#se)"/>
    <rect x="30" y="29" width="60" height="42" rx="8" fill="#cdd8cf"/>
    <path d="M36 60l10-9 9 6 12-15 9 8 8-6" fill="none" stroke="#3b4a44" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/>
    <path d="M60 77c4 5 6 7 6 10a6 6 0 0 1-12 0c0-3 2-5 6-10z" fill="#5e9ad6"/>`)
};
const HANDY = "(max-width:699px),(max-height:500px)";
const OHNE_KOPF = `@media ${HANDY}{div:not(.edit-mode)>.header{display:none}div:not(.edit-mode)>hui-view-container{--header-height:0px;background:#242e42}}`;
const CSS = `
:host{display:block;--g:#242e42;--p:#4b5975;--k:#3c475e;--o:#37445c;--c:#717a92;--ck:#5b6275;--t:#fff;--t2:#cdd4e3;--an:#ffd479}
*{box-sizing:border-box;min-width:0}
.w{overflow-x:clip;touch-action:pan-y;background:var(--g);color:var(--t);min-height:calc(100vh - var(--header-height,56px));font-family:var(--ha-font-family-body,Roboto,system-ui,sans-serif);-webkit-font-smoothing:antialiased;-webkit-tap-highlight-color:transparent}
.i{max-width:860px;margin:0 auto;padding:0 14px calc(28px + env(safe-area-inset-bottom))}
button{font:inherit;color:inherit;background:none;border:0;padding:0;margin:0;cursor:pointer;touch-action:manipulation;-webkit-user-select:none;user-select:none}
button:focus-visible,input:focus-visible{outline:2px solid #fff;outline-offset:2px}
button:disabled{opacity:.4;cursor:default}
ha-icon{display:inline-flex;--mdc-icon-size:24px;pointer-events:none}
.s{display:flex;overflow-x:auto;scrollbar-width:none;overscroll-behavior-x:contain}.s::-webkit-scrollbar{display:none}
.v{display:flex;align-items:center;margin:0 -14px}
.r{flex:1;gap:22px;padding:0 18px}
.v>button{flex:none;width:52px;height:48px;display:grid;place-items:center;color:var(--t2);box-shadow:-10px 0 12px -4px var(--g);position:relative}
.r button{flex:none;height:48px;color:var(--t2);font-weight:500;font-size:15px;border-bottom:3px solid transparent}
.r button.on{color:#fff;border-color:#fff}
.h{display:flex;align-items:center;gap:18px;padding:20px 8px 22px}
.h>ha-icon{--mdc-icon-size:56px}
.h h1{margin:0;font-size:28px;line-height:1.1;font-weight:700;letter-spacing:-.02em;overflow-wrap:anywhere}
.h p{margin:3px 0 0;font-size:15px;color:var(--t2)}
.h div{flex:1}
.a{width:56px;height:56px;flex:none;border-radius:50%;border:2px solid #fff;background:var(--p) center/cover;font-weight:700;font-size:19px;display:grid;place-items:center}
.k{gap:13px;margin:0 -14px;padding:2px 14px 20px}
.k button{flex:none;width:68px;font-size:13px;font-weight:600;color:var(--t2);text-align:center}
.k span{display:grid;place-items:center;height:68px;margin-bottom:9px;border-radius:21px;background:var(--o);box-shadow:inset 0 -3px 0 #2e394e,0 3px 6px #0004}
.k svg{width:44px;height:44px;opacity:.55}
.k .on{color:#fff}.k .on span{background:var(--p);box-shadow:inset 0 -3px 0 var(--k),0 4px 8px #0006}.k .on svg{opacity:1}
.b{background:var(--p);border-radius:26px;box-shadow:inset 0 -4px 0 var(--k),0 4px 9px #0005}
.m{display:grid;grid-template-columns:1fr 1fr;gap:22px 10px;padding:22px 18px 26px;margin-bottom:18px}
.m button{display:flex;align-items:center;gap:13px;text-align:left}
.m ha-icon{--mdc-icon-size:42px}
.m b{display:block;font-size:20px;line-height:1.15;font-weight:700}.m small{font-size:14px;color:var(--t2)}
.hz,.hz span{min-width:0;overflow-wrap:anywhere}.hz.an ha-icon{color:var(--an)}.hz.wa ha-icon,.hz.wa b{color:#ff8f66}
.q{display:grid;grid-template-columns:1fr 1fr;gap:18px}
@media(min-width:700px){.q{grid-template-columns:repeat(auto-fill,minmax(210px,1fr))}.m{grid-template-columns:repeat(4,1fr)}}
.x{contain:layout paint;position:relative;overflow:hidden;min-height:212px;display:flex;justify-content:space-between;padding:12px 10px 16px 0}
.x::before{content:"";position:absolute;width:176px;height:176px;left:-29px;bottom:-34px;border-radius:50%;background:var(--c)}
.x::after{content:"";position:absolute;top:0;right:0;bottom:0;left:0;border-radius:26px;box-shadow:inset 0 -4px 0 #3c475e99;pointer-events:none}
.z{position:relative;flex:1;text-align:left;display:flex;flex-direction:column;justify-content:space-between;align-items:flex-start;padding:7px 0 0 16px;margin-bottom:-6px}
.z b{display:block;font-size:20px;line-height:1.15;font-weight:700;letter-spacing:-.02em;white-space:nowrap}
.z small{display:block;margin-top:3px;font-size:13px;line-height:1.25;color:#dde2ee}
.z svg{overflow:visible;width:96px;height:96px;margin:0 0 4px -4px}
.y{position:relative;display:flex;flex-direction:column;gap:10px;flex:none}
.o{width:52px;height:52px;border-radius:50%;background:var(--c);box-shadow:inset 0 -3px 0 var(--ck),0 3px 6px #0005;display:grid;place-items:center;flex:none;transition:transform .12s}
.o:active{transform:scale(.93)}
.o.an{background:var(--an);color:#2b2f3a;box-shadow:inset 0 -3px 0 #d9ab4a,0 3px 6px #0005}
.o.wa{background:#ff8f66;color:#2b1a14;box-shadow:inset 0 -3px 0 #cf6741,0 3px 6px #0005}
h2{font-size:18px;margin:26px 6px 12px;font-weight:700}
.n{display:flex;flex-wrap:wrap;gap:10px}
.n button{display:flex;align-items:center;gap:9px;min-height:48px;padding:8px 18px 10px 14px;border-radius:24px;background:var(--p);box-shadow:inset 0 -3px 0 var(--k),0 3px 6px #0004;font-weight:500;font-size:15px;text-align:left}
.n button:active{background:var(--c)}
.l{display:grid;gap:12px}
@media(min-width:700px){.l{grid-template-columns:1fr 1fr}}
.e{padding:12px 12px 15px;align-self:start;content-visibility:auto;contain-intrinsic-size:auto 76px}.e.M{content-visibility:visible}
.e>div{display:flex;align-items:center;gap:10px}
.e .f{flex:1;text-align:left;padding:4px 2px;min-height:44px}
.e b{display:block;font-size:16px;line-height:1.25;font-weight:600;overflow-wrap:anywhere}.e small{font-size:14px;color:var(--t2)}
.e .o{width:48px;height:48px}
.e .v{font-size:17px;font-weight:700;white-space:nowrap}
.e label{display:flex;align-items:center;gap:12px;padding:10px 4px 0;font-size:14px;font-variant-numeric:tabular-nums}
.e output{width:44px;text-align:right}
input[type=range]{-webkit-appearance:none;appearance:none;flex:1;height:34px;margin:0;background:none;touch-action:pan-y;cursor:pointer}
input::-webkit-slider-runnable-track{height:12px;border-radius:6px;background:linear-gradient(to right,var(--f,#fff) var(--w,50%),#33405a var(--w,50%))}
input::-moz-range-track{height:12px;border-radius:6px;background:linear-gradient(to right,var(--f,#fff) var(--w,50%),#33405a var(--w,50%))}
input::-webkit-slider-thumb{-webkit-appearance:none;width:26px;height:26px;margin-top:-7px;border-radius:50%;background:#fff;box-shadow:0 2px 5px #0006}
input::-moz-range-thumb{width:26px;height:26px;border:0;border-radius:50%;background:#fff;box-shadow:0 2px 5px #0006}
.d{padding:22px 18px 26px;line-height:1.5}
.c{padding:10px 10px 14px;text-align:left;width:100%;align-self:start}
.c>div{aspect-ratio:16/9;border-radius:18px;overflow:hidden;background:#1a2232;display:grid;place-items:center;color:var(--t2);font-size:14px}
.c>div>*{grid-area:1/1}.c img{width:100%;height:100%;object-fit:cover;display:block}.c img.weg{visibility:hidden}
.c b{display:block;margin:11px 8px 0;font-size:16px;line-height:1.25}.c small{display:block;margin:1px 8px 0;font-size:14px;color:var(--t2)}
.u{position:fixed;top:0;right:0;bottom:0;left:0;z-index:9;display:grid;place-items:center;padding:24px;background:#0b1120b3}
.u>div{width:100%;max-width:340px;padding:24px 20px 20px;text-align:center}
.u svg{width:92px;height:92px}.u b{display:block;margin:8px 0 6px;font-size:21px;line-height:1.2}.u p{margin:0 0 20px;font-size:15px;line-height:1.4;color:#dde2ee}
.u>div>span{display:grid;grid-template-columns:1fr 1fr;gap:12px}
.u button{min-height:54px;border-radius:27px;background:var(--c);font-weight:700;font-size:16px;box-shadow:inset 0 -3px 0 var(--ck)}
.u .j{text-align:left;padding:20px 14px 18px;max-width:420px;max-height:calc(100% - 16px);display:flex;flex-direction:column}
.u .j>b{margin:0 6px 2px}.u .j>p{margin:0 6px 14px}
.j ol{list-style:none;margin:0 0 16px;padding:0;overflow-y:auto;overscroll-behavior:contain;display:grid;gap:8px}
.j li{display:flex;align-items:center;gap:6px;height:56px;padding:0 6px 0 0;border-radius:18px;background:var(--o);font-size:16px;font-weight:600}
.j li.zieht{background:var(--an);color:#2b2f3a}
.j li i{flex:1;font-style:normal;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.j li .griff{width:48px;height:56px;display:grid;place-items:center;touch-action:none;cursor:grab;flex:none}
.j li button{width:44px;height:44px;min-height:0;display:grid;place-items:center;background:none;box-shadow:none;flex:none}
.u .ja{background:var(--an);color:#2b2f3a;box-shadow:inset 0 -3px 0 #d9ab4a}
.G{display:grid;gap:14px}.G .b{padding:16px 14px 20px}.M .mk{align-items:center}.M .cover{width:64px;height:64px;border-radius:16px;background:var(--o) center/cover;display:grid;place-items:center;flex:none;--mdc-icon-size:32px}
.M .tasten{justify-content:center;gap:16px;padding-top:12px}.M .tasten .o{width:54px;height:54px}.M .F{margin:12px 4px 0}.M .C{margin:12px 2px 0}.M .stat{margin:10px 6px 0;font-size:14px;color:#dde2ee}
.M label{flex:1}.M>.lz{padding-top:6px}
.mb ol li{height:auto;min-height:56px}.mb li>button:first-child{flex:1;display:flex;align-items:center;justify-content:flex-start;gap:12px;height:auto;min-height:56px;padding:6px 4px 6px 10px;text-align:left;font-weight:500;font-size:16px;line-height:1.25;overflow-wrap:anywhere}
.mb li img,.mb li .bi{width:40px;height:40px;border-radius:10px;flex:none;object-fit:cover;background:#2b374f;display:grid;place-items:center}.mb li .stern.on{color:var(--an)}
.mb .zu{display:flex;align-items:center;gap:8px;margin-bottom:10px}.mb .zu b{flex:1;margin:0;font-size:19px}.mb .zu button{width:44px;height:44px;min-height:0;display:grid;place-items:center;background:var(--o);box-shadow:none;flex:none}
.u .mb{height:min(720px,100%)}.mb ol{flex:1;align-content:start;margin:10px 0 0}.mb .C{grid-template-columns:1fr 1fr}.mb .C button{min-height:44px;border-radius:14px;background:var(--o);box-shadow:none;font-size:15px;font-weight:500}.mb .C button.on{background:var(--an)}.mb .tipps{display:flex;gap:8px;overflow-x:auto;scrollbar-width:none;margin-top:10px;flex:none}.mb .tipps button{flex:none;min-height:38px;padding:4px 14px 6px;border-radius:19px;background:var(--o);box-shadow:none;font-size:14px;font-weight:500}
.mb p{margin:10px 6px 0!important}.mb .F .o{width:48px;height:48px;min-height:0;border-radius:50%}
.G h3{margin:0 4px 10px;font-size:16px}.G .b>p{margin:10px 4px 0;font-size:14px;line-height:1.45;color:#dde2ee}
.G .kopf{display:flex;align-items:center;gap:14px}.G .kopf svg{width:74px;height:74px;flex:none;overflow:visible}.G .kopf div{flex:1}.G .kopf b{display:block;font-size:19px;line-height:1.2}.G .kopf small{font-size:14px;color:#dde2ee}
.C{display:grid;grid-template-columns:repeat(auto-fill,minmax(132px,1fr));gap:9px}
.C button,.T{min-height:48px;padding:7px 12px 9px;border-radius:16px;background:var(--o);font-size:15px;font-weight:500;line-height:1.2;display:flex;align-items:center;gap:9px;text-align:left;overflow-wrap:anywhere}
.C button.on{background:var(--an);color:#2b2f3a}.C ha-icon{flex:none;--mdc-icon-size:22px}
.C small{display:block;font-size:13px;font-weight:400;opacity:.85}.C.viele{max-height:392px;overflow-y:auto;overscroll-behavior:contain}
.C.d3{grid-template-columns:repeat(3,1fr)}.C.d3 button{justify-content:center;text-align:center;padding-left:6px;padding-right:6px}
.S{display:flex;width:100%;align-items:center;gap:12px;min-height:52px;padding:4px;text-align:left;font-size:16px;line-height:1.25}.S span{flex:1}.S small{display:block;font-size:13px;color:var(--t2)}
.S i,.kopf i{display:block;flex:none;width:56px;height:32px;border-radius:16px;background:#33405a;position:relative;transition:background .15s}.S i::after,.kopf i::after{content:"";position:absolute;left:4px;top:4px;width:24px;height:24px;border-radius:50%;background:#fff;transition:transform .15s}
[aria-checked=true] i{background:#f2b43c}[aria-checked=true] i::after{transform:translateX(24px)}
.kopf>button{padding:8px 0 8px 8px}
.F{display:flex;gap:9px;align-items:center;margin-top:10px;font-size:15px}.F select,.F input{flex:1;font:inherit;font-size:16px;color:#fff;background:var(--o);border:0;border-radius:14px;height:48px;padding:0 14px;color-scheme:dark}.F input::placeholder{color:#aab4c9}
.G label.lt{display:flex;align-items:center;gap:12px;font-size:15px;font-variant-numeric:tabular-nums}.G label output{width:44px;text-align:right}
.G .gross{width:100%;min-height:54px;border-radius:27px;background:var(--an);color:#2b2f3a;font-weight:700;font-size:16px;box-shadow:inset 0 -3px 0 #d9ab4a;margin-top:14px}
@media(min-width:900px){.G{grid-template-columns:1fr 1fr;align-items:start}}
/* Fernseher und große Bildschirme */
@media(min-width:1200px){.i{max-width:1500px;padding-left:40px;padding-right:40px}.i>main{font-size:18px}.v{margin-top:10px}.r button{font-size:19px;height:60px}.h h1{font-size:40px}.h p{font-size:19px}
.k button{width:96px;font-size:16px}.k span{height:96px;border-radius:28px}.k svg{width:64px;height:64px}
.q{grid-template-columns:repeat(auto-fill,minmax(270px,1fr));gap:24px}.x{min-height:266px}.x::before{width:226px;height:226px}.z b{font-size:25px}.z small{font-size:17px}.z svg{width:134px;height:134px}.o{width:66px;height:66px;--mdc-icon-size:30px}.y{gap:14px}
.m b{font-size:27px}.m small{font-size:18px}.m ha-icon{--mdc-icon-size:54px}.n button{font-size:19px;min-height:60px;border-radius:30px;padding:10px 26px 12px 20px}
.l{grid-template-columns:repeat(auto-fill,minmax(420px,1fr))}.e b,.c b{font-size:20px}.e small,.c small{font-size:17px}
button:hover{filter:brightness(1.12)}button:focus-visible{outline:4px solid #fff;outline-offset:3px}}
@media(max-width:350px){.z svg{width:78px;height:78px}.o{width:46px;height:46px}.m ha-icon{--mdc-icon-size:32px}.m b{font-size:17px}}
/* Handy: Räume größer zum Wischen, Menüknopf statt der Kopfleiste von Home Assistant */
.v>.mn,.v>.kn{display:none}
.v .kt{flex:1;margin:0;padding:0 8px;font-size:24px;line-height:60px;letter-spacing:-.02em}
.R{display:grid;grid-template-columns:repeat(auto-fill,minmax(150px,1fr));gap:14px;padding-top:8px}
.R button{display:flex;flex-direction:column;justify-content:space-between;align-items:flex-start;gap:12px;min-height:116px;padding:14px 14px 16px 16px;text-align:left}
.R button:active{background:var(--c)}
.R ha-icon{--mdc-icon-size:36px}.R .an ha-icon{color:var(--an)}
.R span{width:100%}.R b{display:block;font-size:18px;line-height:1.2;font-weight:700;overflow-wrap:anywhere;hyphens:auto}.R small{display:block;margin-top:3px;font-size:14px;color:var(--t2)}
@media ${HANDY}{.r{gap:28px}.r button{height:60px;font-size:20px;font-weight:600}.v>button{height:60px;width:50px}
.v>.kn{display:grid;box-shadow:none}.v>.so{display:none}.r{padding-left:6px}
:host([kopflos]) .v>.mn{display:grid;box-shadow:none}}
@media(prefers-reduced-motion:reduce){*{transition:none!important}}
`;
const SORT = new Intl.Collator("de", { numeric: true });
const FORMATE = /* @__PURE__ */ new Map();
const BILD_INHALT = /* @__PURE__ */ new Map();
const bild = (name, d = {}) => {
  const k = `${name} ${Object.values(d).join(" ")}`;
  if (!BILD_INHALT.has(k)) BILD_INHALT.set(k, BILDER[name](d).replace(/^<svg[^>]*>|<\/svg>$/g, ""));
  return `<svg viewBox="0 0 120 120" aria-hidden="true" data-s="${esc(k)}"></svg>`;
};
const angleichen = (a, b) => {
  var _a, _b, _c, _d;
  for (const { name, value } of b.attributes) if (a.getAttribute(name) !== value) a.setAttribute(name, value);
  for (const n of a.getAttributeNames()) if (!b.hasAttribute(n)) a.removeAttribute(n);
  const art = a.localName;
  if (art === "ha-icon") return;
  if (art === "svg") {
    bildEinsetzen(a);
    return;
  }
  if (art === "input") {
    const v = (_a = b.getAttribute("value")) != null ? _a : "";
    if (a.value !== v) a.value = v;
    return;
  }
  if (a.dataset.kam) {
    if (((_b = a.firstElementChild) == null ? void 0 : _b.localName) === "span") a.firstElementChild.textContent = b.textContent;
    return;
  }
  let x = a.firstChild;
  let y = b.firstChild;
  while (y) {
    const naechstes = y.nextSibling;
    if (!x) {
      a.appendChild(y);
      neuesEinrichten(y);
    } else if (x.nodeName !== y.nodeName || ((_c = x.dataset) == null ? void 0 : _c.kam) !== ((_d = y.dataset) == null ? void 0 : _d.kam)) {
      const danach = x.nextSibling;
      a.replaceChild(y, x);
      neuesEinrichten(y);
      x = danach;
    } else {
      if (x.nodeType === 3) {
        if (x.data !== y.data) x.data = y.data;
      } else if (x.nodeType === 1) angleichen(x, y);
      x = x.nextSibling;
    }
    y = naechstes;
  }
  while (x) {
    const danach = x.nextSibling;
    x.remove();
    x = danach;
  }
  if (art === "select") {
    const w = [...a.options].find((o) => o.hasAttribute("selected"));
    if (w && a.value !== w.value) a.value = w.value;
  }
};
const bildEinsetzen = (n) => {
  const k = n.dataset.s;
  if (k !== void 0 && n.bildFuer !== k) {
    n.innerHTML = BILD_INHALT.get(k) || "";
    n.bildFuer = k;
  }
};
const neuesEinrichten = (n) => {
  if (n.nodeType !== 1) return;
  if (n.localName === "svg") bildEinsetzen(n);
  else n.querySelectorAll("svg[data-s]").forEach(bildEinsetzen);
};
const esc = (s) => String(s != null ? s : "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[c]);
const dom = (id) => id.split(".")[0];
const weg = (s) => !s || s.state === "unavailable" || s.state === "unknown";
const fort = (s) => !s || s.state === "unavailable";
const num = (v) => v === null || v === "" || v === void 0 || Number.isNaN(Number(v)) ? null : Number(v);
class RaumDashboard extends HTMLElement {
  constructor() {
    super();
    this.attachShadow({ mode: "open" });
    this._raum = null;
    this._tab = "start";
    this._kacheln = window.matchMedia(HANDY).matches;
    this._ziel = {};
    this._ids = [];
    this._mLauf = {};
    this._vor = /* @__PURE__ */ new Map();
    try {
      this._zuletzt = JSON.parse(localStorage.getItem("raum-dashboard-zuletzt")) || {};
    } catch (_) {
      this._zuletzt = {};
    }
    this._sender = [];
    this._g = null;
    this._kamBild = {};
    this._ordnung = [];
    try {
      this._ordnung = JSON.parse(localStorage.getItem("raum-dashboard-ordnung")) || [];
    } catch (_) {
    }
    this._belegt = false;
    const r = this.shadowRoot;
    r.addEventListener("click", (e) => this._klick(e));
    r.addEventListener("input", (e) => this._schieben(e));
    r.addEventListener("change", (e) => this._gesetzt(e));
    r.addEventListener("pointerdown", (e) => this._druck(e));
    r.addEventListener("focusout", (e) => {
      if (e.target.matches("select, input[type=text]")) setTimeout(() => this._zeichnen(), 60);
    });
    r.addEventListener("keydown", (e) => {
      if (e.key === "Escape" && (this._frage || this._sort || this._mb)) {
        this._frage = null;
        this._sort = false;
        this._mb = null;
        this._zeichnen();
      }
    });
    r.addEventListener("contextmenu", (e) => {
      if (e.target.closest("button")) e.preventDefault();
    });
    r.addEventListener("touchstart", (e) => this._wischStart(e), { passive: true });
    r.addEventListener("touchmove", (e) => this._wischZug(e), { passive: true });
    r.addEventListener("touchend", () => this._wischEnde(true));
    r.addEventListener("touchcancel", () => this._wischEnde(false));
    this._los = () => {
      var _a;
      clearTimeout(this._halten);
      clearTimeout(this._frei);
      if (this._belegt && !((_a = this._wisch) == null ? void 0 : _a.quer)) this._frei = setTimeout(() => {
        this._belegt = false;
        this._zeichnen();
      }, 80);
    };
  }
  connectedCallback() {
    this._sichtbar = () => {
      if (!document.hidden && this._offen) {
        this._offen = false;
        this._zeichnen();
      }
    };
    document.addEventListener("visibilitychange", this._sichtbar);
    requestAnimationFrame(() => {
      this._mitte();
      this._kopfWeg();
    });
    for (const n of ["pointerup", "pointercancel"]) window.addEventListener(n, this._los);
  }
  /* Nur wenn das Dashboard eine einzige Ansicht hat, sonst fehlten die Reiter zum Umschalten */
  _kopfWeg() {
    var _a, _b, _c, _d;
    if (!this.isConnected || this._kopf) return;
    let n = this;
    while (n && n.localName !== "hui-root") n = n.parentNode || n.host;
    if (!(n == null ? void 0 : n.shadowRoot) || ((_d = (_c = (_b = (_a = n.lovelace) == null ? void 0 : _a.config) == null ? void 0 : _b.views) == null ? void 0 : _c.length) != null ? _d : 2) > 1) return;
    this._kopf = document.createElement("style");
    this._kopf.textContent = OHNE_KOPF;
    n.shadowRoot.append(this._kopf);
    this.setAttribute("kopflos", "");
  }
  disconnectedCallback() {
    var _a;
    (_a = this._kopf) == null ? void 0 : _a.remove();
    this._kopf = null;
    this.removeAttribute("kopflos");
    document.removeEventListener("visibilitychange", this._sichtbar);
    clearInterval(this._mTakt);
    this._mTakt = null;
    for (const n of ["pointerup", "pointercancel"]) window.removeEventListener(n, this._los);
    clearTimeout(this._halten);
    clearInterval(this._kamUhr);
    this._kamUhr = null;
  }
  setConfig(c) {
    for (const k of ["bereiche", "ausblenden", "tor", "kameras_in"]) {
      if (c[k] !== void 0 && !Array.isArray(c[k])) throw new Error(`„${k}“ muss eine Liste sein.`);
    }
    this._config = c;
    this._idx = null;
    this._zeichnen();
  }
  getCardSize() {
    return 12;
  }
  getGridOptions() {
    return { columns: "full" };
  }
  static getStubConfig() {
    return {};
  }
  set hass(h) {
    const alt = this._hass;
    const erstes = !alt;
    const gleich = !erstes && alt.areas === h.areas && alt.entities === h.entities && alt.devices === h.devices && this._zahl_st === Object.keys(h.states).length;
    if (!gleich) {
      this._nachDom = null;
      this._idx = null;
      this._zahl_st = Object.keys(h.states).length;
    }
    this._echt = h;
    this._hass = this._mitVorschau(h);
    if (erstes) {
      this._ordnungLaden();
      this._gongLaden();
      this._zeichnen();
      return;
    }
    if (!gleich || this._ids.some((i) => alt.states[i] !== this._hass.states[i])) this._planen();
  }
  /* Viele Meldungen kurz hintereinander zu einer Aktualisierung zusammenfassen */
  _planen() {
    if (this._geplant) return;
    const warten = Math.max(0, Math.max(150, (this._dauer || 0) * 8) - (Date.now() - (this._gezeichnet || 0)));
    this._geplant = setTimeout(() => {
      this._geplant = null;
      if (this.isConnected && !document.hidden) requestAnimationFrame(() => this._zeichnen());
      else this._offen = true;
    }, warten);
  }
  /* Tastendruck sofort anzeigen, bis das Gerät antwortet. Kommt nichts, gilt nach kurzer Zeit wieder die echte Meldung. */
  _mitVorschau(h) {
    var _a;
    if (!this._vor.size) return h;
    let states = null;
    for (const [id, v] of this._vor) {
      const e = h.states[id];
      const da = e && Date.now() > v.ab && (v.state === void 0 || e.state === v.state) && Object.entries(v.attr || {}).every(([k, w]) => {
        var _a2;
        return /^media_/.test(k) || (typeof w === "number" ? Math.abs(((_a2 = e.attributes[k]) != null ? _a2 : -99) - w) < 0.03 * Math.max(1, w) : e.attributes[k] === w);
      });
      if (!e || da || Date.now() >= v.bis) {
        this._vor.delete(id);
        continue;
      }
      if (v.basis !== e) {
        v.basis = e;
        v.obj = { ...e, state: (_a = v.state) != null ? _a : e.state, attributes: { ...e.attributes, ...v.attr } };
      }
      states || (states = { ...h.states });
      states[id] = v.obj;
    }
    return states ? Object.assign(Object.create(h), { states }) : h;
  }
  // ab: So lange gilt die Vorschau mindestens, auch wenn der Zustand schon passt (neuer Sendername)
  _vorweg(id, state, attr, ms = 5e3, ab = 0) {
    this._vor.set(id, { state, attr, bis: Date.now() + ms, ab: Date.now() + ab });
    this._neuMischen();
    setTimeout(() => this._neuMischen(), ms + 30);
  }
  _neuMischen() {
    this._hass = this._mitVorschau(this._echt);
    this._zeichnen();
  }
  /* Was ein Dienst bewirken wird */
  _erwarten(d, s, x) {
    var _a;
    for (const id of [].concat(x.entity_id || [])) {
      const jetzt = this._echt.states[id];
      if (!jetzt) continue;
      if (d === "media_player") {
        const w = {
          turn_on: ["idle", null, 9e3],
          turn_off: ["off", null, 9e3],
          media_pause: ["paused", null, 12e3],
          media_stop: ["idle", null, 12e3],
          media_play: ["playing", null, 12e3],
          play_media: ["playing", null, 16e3],
          volume_mute: [void 0, { is_volume_muted: x.is_volume_muted }, 8e3],
          select_source: [void 0, { source: x.source }, 12e3],
          select_sound_mode: [void 0, { sound_mode: x.sound_mode }, 8e3]
        }[s];
        const v = this._vor.get(id);
        if (!w || s === "turn_on" && (v == null ? void 0 : v.state) === "playing") continue;
        this._vorweg(id, (_a = w[0]) != null ? _a : v == null ? void 0 : v.state, s === "turn_off" ? void 0 : { ...v == null ? void 0 : v.attr, ...w[1] }, w[2], s === "play_media" ? 3500 : 0);
      } else if (["light", "switch", "fan", "automation", "input_boolean"].includes(d) && (s === "turn_on" || s === "turn_off")) {
        this._vorweg(id, s === "turn_on" ? "on" : "off", x.brightness_pct ? { brightness: Math.round(x.brightness_pct * 2.55) } : void 0);
      }
    }
  }
  /* Alle Entitäten einer Art, z. B. „person“ */
  _alle(d) {
    var _a, _b;
    if (!this._nachDom) {
      this._nachDom = {};
      for (const id of Object.keys(this._hass.states)) ((_a = this._nachDom)[_b = dom(id)] || (_a[_b] = [])).push(id);
    }
    return this._nachDom[d] || [];
  }
  get hass() {
    return this._hass;
  }
  /* ---------- Daten ---------- */
  _bereich(id) {
    var _a, _b, _c;
    const e = (_a = this._hass.entities) == null ? void 0 : _a[id];
    if (!e) return null;
    return e.area_id || ((_c = (_b = this._hass.devices) == null ? void 0 : _b[e.device_id]) == null ? void 0 : _c.area_id) || null;
  }
  _kategorie(id) {
    var _a;
    const s = this._hass.states[id];
    const k = s.attributes.device_class;
    if ((_a = this._config.tor) == null ? void 0 : _a.includes(id)) return "tor";
    if (["button", "input_button", "switch", "script"].includes(dom(id)) && istTor(s.attributes.friendly_name || id)) return "tor";
    switch (dom(id)) {
      case "light":
        return "licht";
      case "cover":
        return TORE.includes(k) || !k && istTor(s.attributes.friendly_name || id) ? "tor" : "rollladen";
      case "climate":
        return "klima";
      case "media_player":
        return "medien";
      case "camera":
        return "kameras";
      case "lock":
      case "alarm_control_panel":
        return "sicherheit";
      case "binary_sensor":
        return SICHER_KLASSEN.includes(k) ? "sicherheit" : null;
      case "switch":
      case "fan":
        return "geraete";
      case "sensor":
        return SENSOR_KLASSEN.includes(k) ? "sensoren" : null;
      case "scene":
      case "script":
        return id === `script.${DURCHSAGE_ID}` ? null : "szenen";
      default:
        return null;
    }
  }
  _einlesen() {
    var _a, _b;
    const merkmal = `${this._ordnung.join()}|${(_b = (_a = this._g) == null ? void 0 : _a.lautsprecher.join()) != null ? _b : ""}|${this._gongEnt() ? 1 : 0}|${Math.floor(Date.now() / 6e4)}`;
    if (this._idx !== merkmal) {
      this._idx = merkmal;
      this._indexBauen();
    }
    if (!this._raeume.some((r) => r.id === this._raum)) this._raum = this._raeume[0].id;
  }
  _indexBauen() {
    var _a, _b, _c, _d;
    const h = this._hass;
    const aus = new Set(this._config.ausblenden || []);
    const raeume = { [ALLE]: {} };
    const rein = (r, k, id) => {
      var _a2;
      ((_a2 = raeume[r] || (raeume[r] = {}))[k] || (_a2[k] = [])).push(id);
    };
    for (const id of Object.keys(h.states)) {
      const e = (_a = h.entities) == null ? void 0 : _a[id];
      if (aus.has(id) || ((e == null ? void 0 : e.hidden) || (e == null ? void 0 : e.entity_category)) && !((_b = this._config.tor) == null ? void 0 : _b.includes(id))) continue;
      const k = this._kategorie(id);
      if (!k) continue;
      const b = this._bereich(id);
      rein(ALLE, k, id);
      if (b) rein(b, k, id);
    }
    const kin = this._config.kameras_in;
    for (const a of Object.values(h.areas || {})) {
      if (!raeume[ALLE].kameras || !(kin ? kin.includes(a.name) || kin.includes(a.area_id) : KAMERA_RAUM.test(a.name))) continue;
      (raeume[_c = a.area_id] || (raeume[_c] = {})).kameras = [...raeume[ALLE].kameras];
    }
    const spieler = this._boxen().filter((i) => h.states[i].attributes.device_class !== "tv");
    if (spieler.length || this._gongEnt()) {
      raeume[ALLE].gong = ["gong"];
      for (const i of ((_d = this._g) == null ? void 0 : _d.lautsprecher) || spieler) {
        const b = this._bereich(i);
        if (b) (raeume[b] || (raeume[b] = {})).gong = ["gong"];
      }
    }
    for (const r of Object.values(raeume)) {
      for (const l of Object.values(r)) l.sort((a, b) => SORT.compare(this._name(a), this._name(b)));
    }
    const wunsch = this._config.bereiche;
    const alle = Object.values(h.areas || {});
    const liste = wunsch ? wunsch.map((w) => alle.find((a) => a.area_id === w || a.name === w)).filter(Boolean) : alle.filter((a) => raeume[a.area_id]).sort((a, b) => SORT.compare(a.name, b.name));
    const platz = (a) => {
      const i = this._ordnung.indexOf(a.area_id);
      return i < 0 ? 1e6 : i;
    };
    if (this._ordnung.length) liste.sort((a, b) => platz(a) - platz(b));
    this._raeume = [{ id: ALLE, name: "Haus", icon: "mdi:home-outline" }, ...liste.map((a) => ({
      id: a.area_id,
      name: a.name,
      temp: a.temperature_entity_id,
      feucht: a.humidity_entity_id,
      icon: a.icon || (RAUM_ICONS.find(([re]) => re.test(a.name)) || [])[1] || "mdi:floor-plan"
    }))];
    this._inhalt = raeume;
    if (this._raum === null) {
      let gemerkt = null;
      try {
        gemerkt = localStorage.getItem("raum-dashboard-raum");
      } catch (_) {
      }
      const s = this._config.start;
      const treffer = this._raeume.find((r) => s && (r.id === s || r.name === s)) || this._raeume.find((r) => r.id === gemerkt);
      this._raum = (treffer || this._raeume[1] || this._raeume[0]).id;
    }
  }
  _name(id, raum) {
    const s = this._hass.states[id];
    let n = (s == null ? void 0 : s.attributes.friendly_name) || id;
    if (raum && n.toLowerCase().startsWith(raum.toLowerCase())) {
      const rest = n.slice(raum.length).replace(/^[\s\-–:_/]+/, "");
      if (rest) n = rest[0].toUpperCase() + rest.slice(1);
    }
    return n;
  }
  _icon(id) {
    var _a, _b;
    const s = this._hass.states[id];
    const k = s.attributes.device_class;
    const eigen = s.attributes.icon || ((_b = (_a = this._hass.entities) == null ? void 0 : _a[id]) == null ? void 0 : _b.icon);
    if (eigen) return eigen;
    if (["door", "window", "opening"].includes(k) && s.state === "on") return k === "door" ? "mdi:door-open" : "mdi:window-open-variant";
    if (dom(id) === "lock" && s.state === "unlocked") return "mdi:lock-open-variant";
    return KLASSEN_ICON[k] || STANDARD_ICON[dom(id)] || "mdi:help-circle-outline";
  }
  _zahl(v, stellen) {
    var _a;
    const k = `${((_a = this._hass.locale) == null ? void 0 : _a.language) || "de"} ${stellen != null ? stellen : 1}`;
    if (!FORMATE.has(k)) FORMATE.set(k, new Intl.NumberFormat(k.split(" ")[0], { maximumFractionDigits: stellen != null ? stellen : 1, minimumFractionDigits: 0 }));
    return FORMATE.get(k).format(v);
  }
  _wert(id) {
    const s = this._hass.states[id];
    if (weg(s)) return "Nicht verfügbar";
    const n = num(s.state);
    if (dom(id) === "sensor" && n !== null) {
      const u = s.attributes.unit_of_measurement || "";
      return `${this._zahl(n, Math.abs(n) >= 100 ? 0 : 1)}${u ? `${u === "%" ? "" : " "}${u}` : ""}`;
    }
    return this._hass.formatEntityState ? this._hass.formatEntityState(s) : s.state;
  }
  _an(id) {
    const s = this._hass.states[id];
    if (weg(s)) return false;
    return !["off", "closed", "locked", "idle", "standby", "disarmed", "recording", "streaming"].includes(s.state);
  }
  _messung(k, raum, inh) {
    const st = this._hass.states;
    const haus = raum.id === ALLE;
    const gut = (id) => id && st[id] && num(st[id].state) !== null;
    if (!haus && k === "temperature" && gut(raum.temp)) return { id: raum.temp, wert: this._wert(raum.temp) };
    if (!haus && k === "humidity" && gut(raum.feucht)) return { id: raum.feucht, wert: this._wert(raum.feucht) };
    const ids = (inh.sensoren || []).filter((i) => st[i].attributes.device_class === k && gut(i));
    if (haus && (k === "temperature" || k === "humidity")) {
      const feld = k === "temperature" ? "current_temperature" : "current_humidity";
      let w = (inh.klima || []).map((i) => num(st[i].attributes[feld])).filter((v) => v !== null);
      if (!w.length) w = ids.filter((i) => this._bereich(i)).map((i) => num(st[i].state));
      if (!w.length) return null;
      const m = w.reduce((a, b) => a + b, 0) / w.length;
      return { tab: k === "temperature" && inh.klima ? "klima" : "sensoren", wert: `${this._zahl(m)}${k === "humidity" ? "%" : ` ${this._grad()}`}`, schnitt: true };
    }
    if (ids.length) return { id: ids[0], wert: this._wert(ids[0]) };
    if (k === "temperature" || k === "humidity") {
      const c = (inh.klima || []).find((i) => num(st[i].attributes[k === "temperature" ? "current_temperature" : "current_humidity"]) !== null);
      if (c) return { id: c, wert: k === "temperature" ? `${this._zahl(st[c].attributes.current_temperature)} ${this._grad()}` : `${this._zahl(st[c].attributes.current_humidity)}%` };
    }
    return null;
  }
  _grad() {
    var _a, _b;
    return ((_b = (_a = this._hass.config) == null ? void 0 : _a.unit_system) == null ? void 0 : _b.temperature) || "°C";
  }
  _soll(id) {
    var _a;
    const z = this._ziel[id];
    const t = num((_a = this._hass.states[id]) == null ? void 0 : _a.attributes.temperature);
    if (z && Date.now() - z.zeit < 4e3 && z.wert !== t) return z.wert;
    return t;
  }
  /* ---------- Anzeige ---------- */
  _zeichnen() {
    var _a;
    if (!this._hass || !this._config || this._belegt) return;
    if ((_a = this.shadowRoot.activeElement) == null ? void 0 : _a.matches("select, input[type=text]")) return;
    if (this._mb && !this._mbNeu && this.shadowRoot.querySelector(".mb")) return;
    this._mbNeu = false;
    if (this._sort && this.shadowRoot.querySelector(".j")) return;
    const beginn = performance.now();
    this._einlesen();
    const raum = this._raeume.find((r2) => r2.id === this._raum);
    const inh = this._inhalt[raum.id] || {};
    const kats = KATEGORIEN.filter((k) => {
      var _a2;
      return (_a2 = inh[k.id]) == null ? void 0 : _a2.length;
    }).map((k) => k.id === "medien" && !inh.medien.some((i) => this._istTv(i)) ? { ...k, bild: "lautsprecher" } : k);
    if (this._tab !== "start" && !kats.some((k) => k.id === this._tab)) this._tab = "start";
    const personen = this._alle("person");
    if (this._frage && !this._hass.states[this._frage.id]) this._frage = null;
    const kontakte = inh.tor ? this._alle("binary_sensor").filter((i) => {
      var _a2;
      return ((_a2 = this._hass.states[i]) == null ? void 0 : _a2.attributes.device_class) === "garage_door";
    }) : [];
    this._ids = [...Object.values(inh).flat(), ...inh.gong ? this._tab === "gong" ? [...this._alle("automation"), ...this._alle("tts")] : [this._gongEnt()].filter(Boolean) : [], ...kontakte, ...personen, ...[raum.temp, raum.feucht].filter(Boolean), ...this._anlage(raum).map((a) => a.id)];
    if (this._kacheln) this._ids.push(...this._raeume.flatMap((x) => {
      var _a2, _b, _c;
      return [x.temp, ...((_a2 = this._inhalt[x.id]) == null ? void 0 : _a2.licht) || [], ...((_b = this._inhalt[x.id]) == null ? void 0 : _b.klima) || [], ...((_c = this._inhalt[x.id]) == null ? void 0 : _c.sensoren) || []];
    }).filter(Boolean));
    const kat = kats.find((k) => k.id === this._tab);
    const tabs = [{ id: "start", name: "Übersicht", bild: "sofa" }, ...kats];
    const html = `<div class="w"><div class="i">
      ${this._kacheln ? this._kachelSeite() : `<div class="v"><button class="mn" data-a="menue" aria-label="Menü" title="Menü"><ha-icon icon="mdi:menu"></ha-icon></button><button class="kn" data-a="kacheln" aria-label="Alle Räume" title="Alle Räume"><ha-icon icon="mdi:view-grid"></ha-icon></button><nav class="s r" aria-label="Räume">${this._raeume.map((r2) => `<button data-a="raum" data-v="${esc(r2.id)}" class="${r2.id === raum.id ? "on" : ""}" ${r2.id === raum.id ? 'aria-current="true"' : ""}>${esc(r2.name)}</button>`).join("")}</nav>${this._raeume.length > 2 ? '<button class="so" data-a="sort" aria-label="Räume sortieren" title="Räume sortieren"><ha-icon icon="mdi:swap-vertical"></ha-icon></button>' : ""}</div>
      <header class="h"><ha-icon icon="${esc(raum.icon)}"></ha-icon><div><h1>${esc(raum.name)}</h1><p>${kat ? kat.name : "Übersicht"}</p></div>${this._person(personen)}</header>
      <nav class="s k" aria-label="Kategorien">${tabs.map((t) => `<button data-a="tab" data-v="${t.id}" class="${t.id === this._tab ? "on" : ""}" ${t.id === this._tab ? 'aria-current="true"' : ""}><span>${bild(t.bild, this._bilddaten(t.id, inh))}</span>${t.name}</button>`).join("")}</nav>
      <main>${(kat == null ? void 0 : kat.id) === "gong" ? this._gongSeite(raum) : kat ? this._liste(kat, inh[kat.id], raum) : this._uebersicht(kats, inh, raum)}</main>`}
    </div>${this._frage ? this._frageHtml() : ""}${this._sort ? this._sortHtml() : ""}${this._mb ? this._mbHtml() : ""}</div>`;
    this._gezeichnet = Date.now();
    const r = this.shadowRoot;
    if (!this._wurzel) {
      r.innerHTML = `<style>${CSS}</style>`;
      this._wurzel = r.appendChild(document.createElement("div"));
    }
    if (html !== this._html) {
      this._html = html;
      const neu = document.createElement("template");
      neu.innerHTML = `<div>${html}</div>`;
      angleichen(this._wurzel, neu.content.firstChild);
    }
    this._dauer = performance.now() - beginn;
    this._medienTakt();
    this._kameraBilder();
    if (this._zeigen) this._mitte();
  }
  /* Standbilder einsetzen und auffrischen, solange die Kamera-Seite offen ist. Das Livebild öffnet Home Assistant. */
  _kameraBilder() {
    const plaetze = [...this.shadowRoot.querySelectorAll("[data-kam]")];
    if (!plaetze.length) {
      clearInterval(this._kamUhr);
      this._kamUhr = null;
      return;
    }
    for (const n of plaetze) {
      const id = n.dataset.kam;
      let b = this._kamBild[id];
      if (!b) {
        b = this._kamBild[id] = new Image();
        b.alt = "";
        b.className = "weg";
        b.onload = () => {
          b.className = "";
        };
        b.onerror = () => {
          b.className = "weg";
        };
      }
      if (b.parentNode !== n) n.append(b);
      if (!b.src) this._kameraLaden(id);
    }
    if (!this._kamUhr) {
      plaetze.forEach((n) => this._kameraLaden(n.dataset.kam));
      this._kamUhr = setInterval(() => {
        if (document.hidden) return;
        this.shadowRoot.querySelectorAll("[data-kam]").forEach((n) => this._kameraLaden(n.dataset.kam));
      }, 1e4);
    }
  }
  _kameraLaden(id) {
    var _a;
    const u = (_a = this._hass.states[id]) == null ? void 0 : _a.attributes.entity_picture;
    if (!u) return;
    this._kamBild[id].src = u.startsWith("data:") ? u : `${u}${u.includes("?") ? "&" : "?"}zeit=${Date.now()}`;
  }
  _mitte() {
    this._zeigen = false;
    this.shadowRoot.querySelectorAll(".s .on").forEach((n) => {
      const s = n.parentElement;
      s.scrollLeft = n.offsetLeft - s.offsetLeft - (s.clientWidth - n.offsetWidth) / 2;
    });
  }
  _person(ids) {
    var _a;
    const uid = (_a = this._hass.user) == null ? void 0 : _a.id;
    const id = ids.find((i) => this._hass.states[i].attributes.user_id === uid) || ids[0];
    if (!id) return "";
    const a = this._hass.states[id].attributes;
    const n = a.friendly_name || id;
    const bild2 = a.entity_picture && !/["'()\\]/.test(a.entity_picture) ? `style="background-image:url('${esc(a.entity_picture)}')"` : "";
    return `<button class="a" data-a="info" data-e="${esc(id)}" aria-label="${esc(n)}" ${bild2}>${bild2 ? "" : esc(n.split(/\s+/).map((w) => w[0]).slice(0, 2).join(""))}</button>`;
  }
  _bilddaten(k, inh) {
    const ids = inh[k] || [];
    const st = this._hass.states;
    if (k === "gong") return { an: this._gongLaeuft() };
    if (k === "licht") return { an: ids.some((i) => this._an(i)) };
    if (k === "medien") return { an: ids.some((i) => this._mAn(i)) };
    if (k === "sicherheit") return { aktiv: ids.some((i) => this._an(i)) };
    if (k === "tor") return { pos: this._torStand(ids[0]).pos };
    if (k === "rollladen") {
      const p = ids.map((i) => {
        var _a;
        return (_a = num(st[i].attributes.current_position)) != null ? _a : st[i].state === "closed" ? 0 : st[i].state === "open" ? 100 : null;
      }).filter((v) => v !== null);
      return { pos: Math.round(p.length ? p.reduce((a, b) => a + b, 0) / p.length : 50) };
    }
    if (k === "klima") {
      const t = ids.map((i) => num(st[i].attributes.current_temperature)).filter((v) => v !== null);
      return { temp: t.length ? this._zahl(t.reduce((a, b) => a + b, 0) / t.length) : null, heizt: ids.some((i) => st[i].attributes.hvac_action === "heating") };
    }
    return {};
  }
  /* Stellung eines Tors: vom Antrieb selbst oder vom Torkontakt im selben Bereich */
  _torStand(id) {
    const st = this._hass.states;
    const s = st[id];
    if (!id || fort(s)) return { text: "Nicht verfügbar", pos: 0 };
    if (dom(id) === "cover" && s.state !== "unknown") {
      const p = num(s.attributes.current_position);
      const text = { opening: "Öffnet", closing: "Schließt", closed: "Geschlossen" }[s.state] || (p !== null && p < 100 ? `${p}% offen` : "Offen");
      return { text, pos: p != null ? p : s.state === "closed" ? 0 : 100, offen: s.state !== "closed" };
    }
    const b = this._bereich(id);
    const kontakt = b && this._alle("binary_sensor").find((i) => {
      var _a;
      return ((_a = st[i]) == null ? void 0 : _a.attributes.device_class) === "garage_door" && this._bereich(i) === b && !weg(st[i]);
    });
    if (kontakt) {
      const o = st[kontakt].state === "on";
      return { text: o ? "Offen" : "Geschlossen", pos: o ? 100 : 0, offen: o };
    }
    return { text: dom(id) === "cover" ? "Stellung unbekannt" : "Taster", pos: 0 };
  }
  _torKnoepfe(id) {
    var _a;
    const s = this._hass.states[id];
    const n = this._name(id);
    const dis = fort(s) ? "disabled" : "";
    if (dom(id) !== "cover") return this._knopf("tor", id, ["mdi:power-socket-de", "mdi:play"].includes(this._icon(id)) ? "mdi:garage" : this._icon(id), `${n} betätigen`, "an", `data-v="impuls" ${dis}`);
    const f = (_a = s.attributes.supported_features) != null ? _a : 11;
    return (f & 1 ? this._knopf("tor", id, "mdi:garage-open", `${n} öffnen`, "", `data-v="open_cover" ${dis}`) : "") + (f & 8 ? this._knopf("rolle", id, "mdi:stop", `${n} stoppen`, "", `data-v="stop_cover" ${dis}`) : "") + (f & 2 ? this._knopf("tor", id, "mdi:garage", `${n} schließen`, "", `data-v="close_cover" ${dis}`) : "");
  }
  _frageHtml() {
    const { id, v } = this._frage;
    const tun = { open_cover: "öffnen", close_cover: "schließen", impuls: "betätigen" }[v];
    return `<div class="u" role="alertdialog" aria-modal="true" aria-labelledby="ft"><div class="b">${bild("garage", { pos: this._torStand(id).pos })}<b id="ft">${esc(this._name(id))} ${tun}?</b><p>Achte darauf, dass niemand im Torbereich steht.</p><span><button data-a="nein">Abbrechen</button><button class="ja" data-a="ja">${tun[0].toUpperCase()}${tun.slice(1)}</button></span></div></div>`;
  }
  _unter(k, ids) {
    if (k === "gong") return this._gongText();
    const st = this._hass.states;
    const da = ids.filter((i) => !fort(st[i]));
    if (!da.length) return "Nicht verfügbar";
    const an = da.filter((i) => this._an(i)).length;
    switch (k) {
      case "licht":
      case "geraete":
        return an ? `${an} an` : "Alles aus";
      case "rollladen": {
        const auf = da.filter((i) => !["closed", "unknown"].includes(st[i].state)).length;
        return auf === da.length ? "Offen" : auf ? `${auf} offen` : "Geschlossen";
      }
      case "kameras":
        return ids.length === 1 ? "1 Kamera" : `${ids.length} Kameras`;
      case "tor": {
        if (ids.length === 1) return this._torStand(ids[0]).text;
        const o = da.filter((i) => this._torStand(i).offen).length;
        return o ? `${o} offen` : `${ids.length} Tore`;
      }
      case "klima": {
        const t = da.map((i) => this._soll(i)).filter((v) => v !== null);
        return t.length === 1 ? `Soll ${this._zahl(t[0])}°` : t.length ? `${t.length} Regler` : "Aus";
      }
      case "medien": {
        if (ids.length === 1) return this._mLage(ids[0]);
        const s = da.filter((i) => st[i].state === "playing").length;
        const m = da.filter((i) => this._mAn(i)).length;
        return s ? `${s} läuft` : m ? `${m} an` : "Aus";
      }
      case "sicherheit":
        return an ? `${an} aktiv` : "Alles ruhig";
      default:
        return `${da.length} Werte`;
    }
  }
  _knopf(a, id, icon, titel, kl = "", extra = "") {
    return `<button class="o ${kl}" data-a="${a}" ${id ? `data-e="${esc(id)}"` : ""} ${extra} aria-label="${esc(titel)}" title="${esc(titel)}"><ha-icon icon="${esc(icon)}"></ha-icon></button>`;
  }
  _knoepfe(k, ids, raum) {
    var _a, _b;
    const st = this._hass.states;
    const rn = raum.id === ALLE ? "" : raum.name;
    const haus = raum.id === ALLE;
    const schalt = (l, kl) => l.map((i) => this._knopf("schalten", i, this._icon(i), this._name(i, rn), this._an(i) ? kl : "", fort(st[i]) ? "disabled" : ""));
    const info = (l, kl) => l.map((i) => this._knopf("info", i, this._icon(i), this._name(i, rn), this._an(i) ? kl : ""));
    if (k === "geraete") return schalt(ids.slice(0, 3), "an").join("");
    if (k === "medien") {
      const mehr = this._knopf("tab", "", "mdi:tune-variant", "Medien bedienen", "", 'data-v="medien"');
      if (ids.length > 1) {
        const an = ids.some((i2) => this._mAn(i2));
        return (an ? this._knopf("alle", "", "mdi:power", "Alles aus", "an", 'data-v="medien"') : mehr) + ids.slice(0, 2).map((i2) => this._knopf("mpower", i2, this._icon(i2), `${this._name(i2, rn)} ${this._mAn(i2) ? "ausschalten" : "einschalten"}`, this._mAn(i2) ? "an" : "", fort(st[i2]) ? "disabled" : "")).join("");
      }
      const i = ids[0];
      const dis = fort(st[i]) ? "disabled" : "";
      const f = st[i].attributes.supported_features || 0;
      const spielt = ["playing", "buffering"].includes(st[i].state);
      const bekannt = st[i].state === "paused" || ((_a = this._zuletzt[i]) == null ? void 0 : _a.id) || ((_b = this._zuletzt[i]) == null ? void 0 : _b.pause) || this._sender.length;
      return this._knopf("mpower", i, "mdi:power", this._mAn(i) ? "Ausschalten" : "Einschalten", this._mAn(i) ? "an" : "", dis) + (spielt && f & 4097 ? this._knopf("mpause", i, "mdi:pause", "Pause") : bekannt && f & 16896 ? this._knopf("mweiter", i, "mdi:play", "Abspielen", "", dis) : f & 512 ? this._knopf("mb", i, "mdi:radio", "Radiosender wählen", "", dis) : "") + mehr;
    }
    if (k === "licht") {
      const an = ids.some((i) => this._an(i));
      const zu = haus;
      const oben = this._knopf("alle", "", "mdi:power", an || zu ? "Alles aus" : "Alles an", an ? "an" : "", `data-v="${k}" ${!an && zu ? "disabled" : ""}`);
      return [oben, ...schalt(ids.slice(0, 2), "an")].join("");
    }
    if (k === "rollladen") {
      return this._knopf("rollen", "", "mdi:arrow-up", "Alle öffnen", "", 'data-v="open_cover"') + this._knopf("rollen", "", "mdi:stop", "Alle stoppen", "", 'data-v="stop_cover"') + this._knopf("rollen", "", "mdi:arrow-down", "Alle schließen", "", 'data-v="close_cover"');
    }
    if (k === "gong") {
      const e = this._gongEnt();
      const mehr = this._knopf("tab", "", "mdi:tune-variant", "Gong einstellen", "", 'data-v="gong"');
      if (!e) return mehr;
      return this._knopf("schalten", e, "mdi:power", this._an(e) ? "Gong ausschalten" : "Gong einschalten", this._an(e) ? "an" : "") + this._knopf("gtest", "", "mdi:play", "Gong jetzt anhören") + mehr;
    }
    if (k === "tor") {
      if (ids.length === 1) return this._torKnoepfe(ids[0]);
      return this._knopf("tab", "", "mdi:garage", "Tore anzeigen", "", 'data-v="tor"');
    }
    if (k === "klima" && ids.length === 1) {
      const aus = this._soll(ids[0]) === null ? "disabled" : "";
      return this._knopf("grad", ids[0], "mdi:plus", "Wärmer", "", `data-v="1" ${aus}`) + this._knopf("grad", ids[0], "mdi:minus", "Kälter", "", `data-v="-1" ${aus}`) + this._knopf("info", ids[0], this._icon(ids[0]), "Heizung einstellen", st[ids[0]].attributes.hvac_action === "heating" ? "wa" : "");
    }
    if (k === "sicherheit") {
      const reihe = [...ids].sort((a, b) => this._an(b) - this._an(a));
      return info(reihe.slice(0, 3), "wa").join("");
    }
    return info(ids.slice(0, 3), "").join("");
  }
  /* Heizung und Warmwasser: reine Anzeige, Antippen öffnet nur die Details.
     „Haus“ zeigt Pumpe, Störung und alle Ventile, ein Raum nur sein eigenes Ventil. */
  _anlage(raum) {
    const st = this._hass.states;
    const ent = this._hass.entities || {};
    const aus = this._config.ausblenden || [];
    const alle = (d, re) => this._alle(d).filter((i) => re.test(i) && st[i] && !aus.includes(i) && !(ent[i] && ent[i].hidden));
    const text = (i, an, ab) => st[i].state === "unknown" ? "Unbekannt" : weg(st[i]) ? "Nicht verfügbar" : st[i].state === "on" ? an : st[i].state === "off" ? ab : this._wert(i);
    const ventile = alle("sensor", /_heizung_ventil$/).map((id) => ({ id, art: "", icon: "mdi:valve", name: this._name(id).replace(/\s*Heizung Ventil$/, ""), wert: text(id) }));
    if (raum.id !== ALLE) return ventile.filter((v) => v.name === raum.name).map((v) => ({ ...v, name: "Heizungs­ventil" }));
    return [
      ...alle("binary_sensor", /zirkulationspumpe$/).map((id) => ({ id, art: st[id].state === "on" ? "an" : "", icon: "mdi:pump", name: "Zirkulations­pumpe", wert: text(id, "In Betrieb", "Aus") })),
      ...alle("binary_sensor", /heizungsaktor_storung$/).map((id) => ({ id, art: st[id].state === "on" ? "wa" : "", icon: st[id].state === "on" ? "mdi:alert-circle" : "mdi:radiator", name: "Heizungs­aktor", wert: text(id, "Störung", "OK") })),
      ...ventile.sort((a, b) => SORT.compare(a.name, b.name)).map((v) => ({ ...v, name: `Ventil ${v.name}` }))
    ];
  }
  /* Alle Räume als Kacheln: ein Tipp öffnet den Raum */
  _kachelSeite() {
    const kachel = (r) => {
      var _a;
      const inh = this._inhalt[r.id] || {};
      const an = (inh.licht || []).filter((i) => this._an(i)).length;
      const text = [(_a = this._messung("temperature", r, inh)) == null ? void 0 : _a.wert, an ? "Licht an" : ""].filter(Boolean).join(" · ");
      return `<button class="b ${an ? "an" : ""}" data-a="raum" data-v="${esc(r.id)}"><ha-icon icon="${esc(r.icon)}"></ha-icon><span><b>${esc(r.name)}</b><small>${esc(text)}</small></span></button>`;
    };
    return `<div class="v"><button class="mn" data-a="menue" aria-label="Menü" title="Menü"><ha-icon icon="mdi:menu"></ha-icon></button><h1 class="kt">Räume</h1>${this._raeume.length > 2 ? '<button data-a="sort" aria-label="Räume sortieren" title="Räume sortieren"><ha-icon icon="mdi:swap-vertical"></ha-icon></button>' : ""}</div>
      <main class="R" lang="de">${this._raeume.map(kachel).join("")}</main>`;
  }
  _uebersicht(kats, inh, raum) {
    const werte = MESSWERTE.map((m) => ({ ...m, ...this._messung(m.k, raum, inh) })).filter((m) => m.wert).slice(0, 4);
    const karten = kats.filter((k) => k.id !== "sensoren");
    const haus = raum.id === ALLE;
    const anlage = this._anlage(raum).map((a) => `<button class="hz ${a.art}" data-a="info" data-e="${esc(a.id)}"><ha-icon icon="${a.icon}"></ha-icon><span><b>${esc(a.wert)}</b><small>${esc(a.name)}</small></span></button>`).join("");
    if (!karten.length && !werte.length && !anlage) {
      return `<div class="b d"><b>Hier ist noch nichts zu sehen.</b><br>Ordne deine Geräte in Home Assistant einem Bereich zu: Einstellungen → Bereiche. Danach erscheinen sie hier von allein.</div>`;
    }
    return `${werte.length || !haus && anlage ? `<section class="b m">${werte.map((m) => `<button ${m.id ? `data-a="info" data-e="${esc(m.id)}"` : `data-a="tab" data-v="${m.tab}"`}><ha-icon icon="${m.icon}"></ha-icon><span><b>${esc(m.wert)}</b><small>${m.schnitt ? "Ø " : ""}${m.name}</small></span></button>`).join("")}${haus ? "" : anlage}</section>` : ""}
      ${haus && anlage ? `<h2>Heizung &amp; Warmwasser</h2><section class="b m">${anlage}</section>` : ""}
      <section class="q">${karten.map((k) => `<div class="b x"><button class="z" data-a="tab" data-v="${k.id}" aria-label="${k.name} öffnen"><span><b>${k.name}</b><small>${esc(this._unter(k.id, inh[k.id]))}</small></span>${bild(k.bild, this._bilddaten(k.id, inh))}</button><div class="y">${this._knoepfe(k.id, inh[k.id], raum)}</div></div>`).join("")}</section>
      ${inh.szenen ? `<h2>Szenen</h2><section class="n">${inh.szenen.map((i) => `<button data-a="szene" data-e="${esc(i)}"><ha-icon icon="${esc(this._icon(i))}"></ha-icon>${esc(this._name(i, raum.id === ALLE ? "" : raum.name))}</button>`).join("")}</section>` : ""}`;
  }
  _regler(a, id, ist, titel, farbe) {
    const z = this._ziel[a + id];
    const wert = z && Date.now() - z.zeit < (a === "laut" ? 8e3 : 3e3) ? z.wert : ist;
    return `<label><input type="range" min="0" max="100" value="${wert}" data-a="${a}" data-e="${esc(id)}" aria-label="${esc(titel)}" style="--w:${wert}%;--f:${farbe}"><output>${wert}%</output></label>`;
  }
  _liste(kat, ids, raum) {
    const st = this._hass.states;
    const haus = raum.id === ALLE;
    return `<section class="l">${ids.map((id) => {
      var _a, _b, _c;
      const s = st[id];
      const a = s.attributes;
      const aus = fort(s);
      const an = this._an(id);
      const dis = aus ? "disabled" : "";
      const n = this._name(id, haus ? "" : raum.name);
      const ort = haus ? (_b = (_a = this._hass.areas) == null ? void 0 : _a[this._bereich(id)]) == null ? void 0 : _b.name : "";
      const kopf = (unter) => `<button class="f" data-a="info" data-e="${esc(id)}"><b>${esc(n)}</b><small>${esc([ort, aus ? "Nicht verfügbar" : unter].filter(Boolean).join(" · "))}</small></button>`;
      const symbol = (kl) => this._knopf("info", id, this._icon(id), `${n}: Details`, kl);
      const zeile = (inhalt, mehr = "") => `<article class="b e"><div>${inhalt}</div>${mehr}</article>`;
      if (kat.id === "licht" || kat.id === "geraete") {
        const dimmbar = kat.id === "licht" && (a.supported_color_modes || []).some((m) => m !== "onoff");
        const h = an && a.brightness ? Math.max(1, Math.round(a.brightness / 2.55)) : 0;
        return zeile(
          this._knopf("schalten", id, this._icon(id), `${n} ${an ? "ausschalten" : "einschalten"}`, an ? "an" : "", dis) + kopf(an ? "An" : s.state === "unknown" ? "Zustand unbekannt" : "Aus"),
          dimmbar && !aus ? this._regler("hell", id, h, `${n}: Helligkeit`, "#ffd479") : ""
        );
      }
      if (kat.id === "kameras") return `<button class="b c" data-a="info" data-e="${esc(id)}"><div data-kam="${esc(id)}"><span>${aus ? "Kamera nicht erreichbar" : "Kein Bild"}</span></div><b>${esc(n)}</b><small>${esc(aus ? "Nicht verfügbar" : "Antippen für das Livebild")}</small></button>`;
      if (kat.id === "tor") return zeile(kopf(this._torStand(id).text) + this._torKnoepfe(id));
      if (kat.id === "rollladen") {
        const p = num(a.current_position);
        const f = (_c = a.supported_features) != null ? _c : 15;
        const b = (bit, dienst, icon, t) => f & bit ? this._knopf("rolle", id, icon, `${n} ${t}`, "", `data-v="${dienst}" ${dis}`) : "";
        const text = s.state === "opening" ? "Fährt hoch" : s.state === "closing" ? "Fährt runter" : s.state === "closed" ? "Geschlossen" : s.state === "unknown" ? "Stellung unbekannt" : p !== null && p < 100 ? `${p}% offen` : "Offen";
        return zeile(
          kopf(text) + b(1, "open_cover", "mdi:arrow-up", "öffnen") + b(8, "stop_cover", "mdi:stop", "stoppen") + b(2, "close_cover", "mdi:arrow-down", "schließen"),
          p !== null && f & 4 && !aus ? this._regler("position", id, p, `${n}: Position`, "#a9cdf0") : ""
        );
      }
      if (kat.id === "klima") {
        const ist = num(a.current_temperature);
        const soll = this._soll(id);
        const t = [ist !== null ? `Ist ${this._zahl(ist)}°` : "", a.hvac_action === "heating" ? "heizt" : s.state === "off" ? "aus" : ""].filter(Boolean).join(", ");
        return zeile(symbol(a.hvac_action === "heating" ? "wa" : "") + kopf(t || "Bereit") + (soll !== null ? `${this._knopf("grad", id, "mdi:minus", `${n} kälter`, "", `data-v="-1" ${dis}`)}<span class="v">${this._zahl(soll)}°</span>${this._knopf("grad", id, "mdi:plus", `${n} wärmer`, "", `data-v="1" ${dis}`)}` : ""));
      }
      if (kat.id === "medien") return this._spielerHtml(id, n, ort);
      return zeile(symbol(kat.id === "sicherheit" && an ? "wa" : "") + (kat.id === "sensoren" ? kopf("") + `<span class="v">${esc(weg(s) ? "–" : this._wert(id))}</span>` : kopf(this._wert(id))));
    }).join("")}</section>`;
  }
  /* ---------- Medien ---------- */
  _istTv(i) {
    const x = this._hass.states[i];
    return x.attributes.device_class === "tv" || /(^|[^a-z])tv([^a-z]|$)|fernseh/i.test(`${x.attributes.friendly_name} ${i}`);
  }
  _mEcht(i) {
    var _a, _b;
    return !["off", "standby", "unavailable", "unknown"].includes((_b = (_a = this._echt.states[i]) == null ? void 0 : _a.state) != null ? _b : "off");
  }
  _mAn(i) {
    var _a, _b;
    return !["off", "standby", "unavailable", "unknown"].includes((_b = (_a = this._hass.states[i]) == null ? void 0 : _a.state) != null ? _b : "off");
  }
  /* Erst einschalten, dann weiter: Aus dem Ruhezustand nehmen viele Lautsprecher sonst nichts an */
  async _mEin(i) {
    if (this._mEcht(i) || !(this._echt.states[i].attributes.supported_features & 128)) return;
    this._mNachfragen(i, 1200);
    this._erwarten("media_player", "turn_on", { entity_id: i });
    await this._mBefehl(i, "turn_on");
    await this._mWarten(() => this._mEcht(i), 5);
  }
  async _mWarten(ob, mal) {
    for (let n = 0; n < mal && !ob(); n++) await new Promise((f) => setTimeout(f, 300));
  }
  _mFertig() {
    clearTimeout(this._mUhr);
    this._mText = null;
    if (this._mb) this._mbNeu = true;
    this._zeichnen();
  }
  /* Zustand gleich abfragen: Manche Integrationen (z. B. MusicCast) schauen sonst nur jede Minute nach */
  _mNachfragen(i, ms) {
    setTimeout(() => {
      Promise.resolve(this._echt.callService("homeassistant", "update_entity", { entity_id: i }, void 0, false)).catch(() => {
      });
    }, ms);
  }
  /* Solange die Medien-Seite offen ist, eingeschaltete Geräte alle 10 Sekunden abfragen */
  _medienTakt() {
    const offen = this._tab === "medien";
    if (!offen) {
      clearInterval(this._mTakt);
      this._mTakt = null;
      return;
    }
    this._mTakt || (this._mTakt = setInterval(() => {
      var _a;
      if (!document.hidden) (((_a = this._inhalt[this._raum]) == null ? void 0 : _a.medien) || []).filter((i) => this._mEcht(i)).slice(0, 4).forEach((i) => this._mNachfragen(i, 0));
    }, 1e4));
  }
  /* Befehle an ein Gerät nacheinander ausführen. Drückt man schnell mehrmals, zählt der letzte Wunsch. */
  async _mReihe(i, fn) {
    if (this._mLauf[i]) {
      this._mLauf[i].danach = fn;
      return void 0;
    }
    this._mLauf[i] = {};
    try {
      return await fn();
    } finally {
      const { danach } = this._mLauf[i];
      delete this._mLauf[i];
      if (danach) this._mReihe(i, danach);
    }
  }
  _mBefehl(i, s, daten = {}) {
    return this._dienst("media_player", s, { entity_id: i, ...daten }, true);
  }
  _mPause(i) {
    var _a, _b, _c;
    const a = this._echt.states[i].attributes;
    const live = !(a.media_duration > 0);
    const stopp = a.supported_features & 4096;
    this._mNr = (this._mNr || 0) + 1;
    this._mText = null;
    const z = this._zuletzt[i];
    const fremd = (z == null ? void 0 : z.id) && ((_b = (_a = this._vor.get(i)) == null ? void 0 : _a.attr) == null ? void 0 : _b.media_title) !== z.name && a.source && !/server/i.test(a.source) && a.media_title && !["HomeAssistant", z.name].includes(a.media_title);
    this._zuletzt[i] = { ...fremd ? {} : z, pause: true };
    this._vorweg(i, "paused", (_c = this._vor.get(i)) == null ? void 0 : _c.attr, 12e3);
    return this._mReihe(i, async () => {
      await this._mBefehl(i, live && stopp ? "media_stop" : "media_pause");
      this._mNachfragen(i, 900);
    });
  }
  _mWeiter(i) {
    var _a;
    const s = this._echt.states[i];
    const z = this._zuletzt[i];
    if (s.state !== "paused") {
      if ((z == null ? void 0 : z.id) && (z.pause || !this._mEcht(i) || !s.attributes.source || /server/i.test(s.attributes.source))) return this._mSpielen(i, z);
      if (!this._mEcht(i) && this._sender.length) return this._mSpielen(i, this._sender[0]);
    }
    if (z) z.pause = false;
    this._vorweg(i, "playing", (_a = this._vor.get(i)) == null ? void 0 : _a.attr, 12e3);
    return this._mReihe(i, async () => {
      await this._mEin(i);
      await this._mBefehl(i, "media_play");
      this._mNachfragen(i, 1500);
    });
  }
  _mLage(i) {
    var _a;
    const s = this._hass.states[i];
    return s.state === "idle" && ((_a = this._zuletzt[i]) == null ? void 0 : _a.pause) ? "Pause" : MEDIEN_TEXT[s.state] || s.state;
  }
  _mMeldung(i, text) {
    this._mText = { i, text };
    if (this._mb) this._mbNeu = true;
    this._zeichnen();
    clearTimeout(this._mUhr);
    this._mUhr = setTimeout(() => this._mFertig(), 15e3);
  }
  async _mSpielen(i, m) {
    var _a;
    this._zuletzt[i] = { id: m.id, typ: m.typ, name: m.name };
    try {
      localStorage.setItem("raum-dashboard-zuletzt", JSON.stringify(this._zuletzt));
    } catch (_) {
    }
    this._vorweg(i, "playing", { media_title: m.name, media_artist: "" }, 16e3, 3500);
    this._mMeldung(i, `${m.name} wird gestartet …`);
    const nr = this._mNr = (this._mNr || 0) + 1;
    const geklappt = await this._mReihe(i, async () => {
      await this._mEin(i);
      const g = await this._mBefehl(i, "play_media", { media_content_id: m.id, media_content_type: m.typ || "music" });
      this._mNachfragen(i, 2500);
      return g;
    });
    if (nr !== this._mNr) return;
    if (geklappt === false) {
      this._mMeldung(i, `${m.name} lässt sich auf diesem Gerät nicht abspielen. Probier einen anderen Sender.`);
      return;
    }
    await new Promise((f) => setTimeout(f, 1e3));
    await this._mWarten(() => {
      var _a2;
      return ((_a2 = this._echt.states[i]) == null ? void 0 : _a2.state) === "playing";
    }, 45);
    if (nr !== this._mNr) return;
    if (((_a = this._echt.states[i]) == null ? void 0 : _a.state) === "playing") this._mFertig();
    else if (this._vor.has(i)) this._mMeldung(i, `${m.name} startet nicht. Manche Sender kann dieses Gerät nicht abspielen, probier einen anderen.`);
  }
  _spielerHtml(id, n, ort) {
    var _a, _b;
    const s = this._hass.states[id];
    const a = s.attributes;
    const f = a.supported_features || 0;
    const weg_ = fort(s);
    const an = this._mAn(id);
    const v = num(a.volume_level);
    const titel = !an ? "" : a.media_title === "HomeAssistant" ? ((_a = this._zuletzt[id]) == null ? void 0 : _a.name) || "" : [a.media_title, a.media_artist].filter(Boolean).join(" – ");
    const lage = [ort, this._mLage(id), an && a.source].filter(Boolean).join(" · ");
    const bild2 = an && a.entity_picture && !/["'()\\]/.test(a.entity_picture) ? `style="background-image:url('${esc(a.entity_picture)}')"` : "";
    const taste = (bit, dienst, icon, t, kl = "") => f & bit ? this._knopf("dienst", id, icon, t, kl, `data-v="media_player.${dienst}"`) : "";
    const spielt = s.state === "playing" || s.state === "buffering";
    const tasten = an ? taste(16, "media_previous_track", "mdi:skip-previous", "Zurück") + (f & 4097 && spielt ? this._knopf("mpause", id, "mdi:pause", "Pause", "an") : f & 16896 ? this._knopf("mweiter", id, "mdi:play", "Abspielen") : "") + taste(32, "media_next_track", "mdi:skip-next", "Weiter") : "";
    const auswahl = (key, liste, jetzt, t) => (liste == null ? void 0 : liste.length) > 1 ? `<div class="F">${t}<select data-a="${key}" data-e="${esc(id)}" aria-label="${t}">${liste.includes(jetzt) ? "" : '<option value="" selected>Bitte wählen</option>'}${liste.map((x) => `<option ${x === jetzt ? "selected" : ""}>${esc(x)}</option>`).join("")}</select></div>` : "";
    return `<article class="b e M"><div class="mk"><button class="cover" data-a="info" data-e="${esc(id)}" aria-label="${esc(n)}: Details" ${bild2}>${bild2 ? "" : `<ha-icon icon="${esc(this._icon(id))}"></ha-icon>`}</button>
      <button class="f" data-a="info" data-e="${esc(id)}"><b>${esc(titel || n)}</b><small>${esc(titel ? `${n} · ${lage}` : lage)}</small></button>
      ${f & 384 ? this._knopf("mpower", id, "mdi:power", `${n} ${an ? "ausschalten" : "einschalten"}`, an ? "an" : "", weg_ ? "disabled" : "") : ""}</div>
      ${weg_ ? '<p class="stat">Das Gerät antwortet nicht. Prüfe Strom und WLAN.</p>' : ""}
      ${tasten ? `<div class="tasten">${tasten}</div>` : ""}
      ${an && v !== null && f & 4 ? `<div class="lz">${f & 8 ? this._knopf("mstumm", id, a.is_volume_muted ? "mdi:volume-off" : "mdi:volume-high", a.is_volume_muted ? "Ton an" : "Stumm", a.is_volume_muted ? "wa" : "") : ""}${this._regler("laut", id, Math.round(v * 100), `${n}: Lautstärke`, "#fff")}</div>` : an && f & 1024 ? `<div class="tasten">${this._knopf("dienst", id, "mdi:volume-minus", "Leiser", "", 'data-v="media_player.volume_down"')}${this._knopf("dienst", id, "mdi:volume-plus", "Lauter", "", 'data-v="media_player.volume_up"')}</div>` : ""}
      ${weg_ ? "" : (f & 2048 ? auswahl("mquelle", a.source_list, a.source, "Quelle") : "") + (an && f & 65536 ? auswahl("mklang", a.sound_mode_list, a.sound_mode, "Klang") : "")}
      ${!weg_ && f & 512 && !this._istTv(id) ? `<div class="C">${this._sender.map((x, i) => `<button data-a="msender" data-e="${esc(id)}" data-v="${i}"><ha-icon icon="mdi:star"></ha-icon>${esc(x.name)}</button>`).join("")}<button data-a="mb" data-e="${esc(id)}"><ha-icon icon="mdi:radio"></ha-icon>Radio &amp; Musik wählen</button></div>` : ""}
      ${((_b = this._mText) == null ? void 0 : _b.i) === id ? `<p class="stat" role="status">${esc(this._mText.text)}</p>` : ""}</article>`;
  }
  /* Auswahlfenster für Radiosender und Musik */
  _mbHtml() {
    var _a, _b, _c;
    const m = this._mb;
    const radio = m.art === "radio";
    const teile = ((_a = this._hass.config) == null ? void 0 : _a.components) || [];
    const geht = !!(this._hass.states[m.i].attributes.supported_features & 131072);
    const zeilen = m.liste.slice(0, 150).map((x, i) => {
      const fav = this._sender.some((y) => y.id === x.media_content_id);
      const bild2 = /^(https?:|\/)/.test(x.thumbnail || "") ? `<img src="${esc(x.thumbnail)}" alt="" loading="lazy" referrerpolicy="no-referrer">` : `<span class="bi"><ha-icon icon="${x.can_expand && !x.can_play ? "mdi:folder-outline" : "mdi:music"}"></ha-icon></span>`;
      return `<li><button data-a="mbw" data-v="${i}">${bild2}${esc(x.title)}</button>${x.can_play && !/^list:/.test(x.media_content_id) ? `<button class="stern ${fav ? "on" : ""}" data-a="mbstern" data-v="${i}" aria-pressed="${fav}" aria-label="${esc(x.title)} ${fav ? "aus Favoriten entfernen" : "als Favorit merken"}"><ha-icon icon="${fav ? "mdi:star" : "mdi:star-outline"}"></ha-icon></button>` : ""}${x.can_play && x.can_expand ? `<button data-a="mbauf" data-v="${i}" aria-label="${esc(x.title)} öffnen"><ha-icon icon="mdi:chevron-right"></ha-icon></button>` : ""}</li>`;
    }).join("");
    const fehlt = radio && !teile.includes("radio_browser");
    return `<div class="u" role="dialog" aria-modal="true" aria-labelledby="mbt"><div class="b j mb">
      <div class="zu">${m.pfad.length > 1 ? '<button data-a="mbzurueck" aria-label="Zurück"><ha-icon icon="mdi:arrow-left"></ha-icon></button>' : ""}<b id="mbt">${esc(m.pfad.length > 1 ? m.pfad[m.pfad.length - 1].titel : "Radio & Musik")}</b><button data-a="mbzu" aria-label="Schließen"><ha-icon icon="mdi:close"></ha-icon></button></div>
      ${geht && m.pfad.length < 2 ? `<div class="C"><button data-a="mbart" data-v="radio" class="${radio ? "on" : ""}">Radiosender</button><button data-a="mbart" data-v="geraet" class="${radio ? "" : "on"}">Vom Gerät</button></div>` : ""}
      ${fehlt ? '<p>Für die Sendersuche fehlt in Home Assistant noch „Radio Browser“ (kostenlos).</p><div class="C" style="margin-top:10px"><button data-a="gehe" data-v="/_my_redirect/config_flow_start?domain=radio_browser">Hinzufügen</button></div>' : radio ? `<div class="F"><input type="text" data-a="mbsuche" value="${esc(m.suche)}" placeholder="Sender suchen" aria-label="Sender suchen" enterkeyhint="search">${this._knopf("mbsuchen", "", "mdi:magnify", "Suchen", "an")}</div><div class="tipps">${SENDER_TIPPS.map((t) => `<button data-a="mbtipp" data-v="${esc(t)}">${esc(t)}</button>`).join("")}</div>` : ""}
      ${m.text || ((_b = this._mText) == null ? void 0 : _b.i) === m.i ? `<p role="status">${esc(((_c = this._mText) == null ? void 0 : _c.i) === m.i ? this._mText.text : m.text)}</p>` : ""}<ol>${zeilen}</ol></div></div>`;
  }
  _mbZeigen(neu) {
    if (!this._mb) return;
    Object.assign(this._mb, neu);
    this._mbNeu = true;
    this._zeichnen();
  }
  async _mbSuchen(text) {
    const m = this._mb;
    if (!text) return;
    this._mbZeigen({ suche: text, liste: [], text: "Suche läuft …" });
    let l = [];
    try {
      const a = await this._hass.callWS({ type: "media_source/search_media", media_content_id: "media-source://radio_browser", search_query: text });
      l = a.result || [];
    } catch (_) {
      try {
        this._deutsch || (this._deutsch = (await this._hass.callWS({ type: "media_source/browse_media", media_content_id: "media-source://radio_browser/country/DE" })).children || []);
        l = this._deutsch.filter((x) => x.title.toLowerCase().includes(text.toLowerCase()));
      } catch (e) {
        if (this._mb === m) this._mbZeigen({ text: `Die Suche klappt gerade nicht: ${(e == null ? void 0 : e.message) || "keine Verbindung"}` });
        return;
      }
    }
    if (this._mb === m && m.suche === text) this._mbZeigen({ liste: l, text: l.length ? "" : "Kein Sender gefunden." });
  }
  async _mbOeffnen(ziel, zurueck) {
    var _a;
    const m = this._mb;
    if (!zurueck) m.pfad.push(ziel);
    this._mbZeigen({ liste: [], text: "Wird geladen …" });
    try {
      if (!/^media-source:/.test(ziel.id || "")) await this._mEin(m.i);
      const a = await this._hass.callWS({ type: "media_player/browse_media", entity_id: m.i, ...ziel.id ? { media_content_id: ziel.id, media_content_type: ziel.typ || "" } : {} });
      if (this._mb === m && m.pfad[m.pfad.length - 1] === ziel) this._mbZeigen({ liste: a.children || [], text: ((_a = a.children) == null ? void 0 : _a.length) ? "" : "Hier ist nichts." });
    } catch (e) {
      if (this._mb === m) this._mbZeigen({ text: `Das ließ sich nicht öffnen: ${(e == null ? void 0 : e.message) || "unbekannter Fehler"}` });
    }
  }
  /* ---------- Gong & Ansage ---------- */
  _gongEnt() {
    const st = this._hass.states;
    return this._alle("automation").find((i) => {
      var _a;
      return ((_a = st[i]) == null ? void 0 : _a.attributes.id) === GONG_ID && !st[i].attributes.restored;
    }) || null;
  }
  _gongLaeuft() {
    var _a;
    const e = this._gongEnt();
    return !!e && this._an(e) && ((_a = this._g) == null ? void 0 : _a.pause) !== heute();
  }
  // Nur Geräte, die eine Tondatei abspielen können (PLAY_MEDIA = 512)
  _boxen() {
    const st = this._hass.states;
    return this._alle("media_player").filter((i) => {
      var _a, _b, _c;
      return st[i] && !((_b = (_a = this._hass.entities) == null ? void 0 : _a[i]) == null ? void 0 : _b.hidden) && (st[i].attributes.supported_features & 512 || ((_c = this._g) == null ? void 0 : _c.lautsprecher.includes(i)));
    });
  }
  _stimmen() {
    return this._alle("tts");
  }
  async _gongLaden() {
    var _a, _b, _c;
    const e = this._gongEnt();
    if (!e) return;
    try {
      const c = await this._hass.callWS({ type: "automation/config", entity_id: e });
      const g = (_b = (_a = c == null ? void 0 : c.config) == null ? void 0 : _a.variables) == null ? void 0 : _b.gong;
      if (!g) return;
      this._g = { alt: [], ...g };
      if (g.fassung !== GONG_FASSUNG && ((_c = this._hass.user) == null ? void 0 : _c.is_admin) !== false) this._gongMerken(true);
      else this._zeichnen();
    } catch (_) {
    }
  }
  _gongNeu(raum) {
    const st = this._hass.states;
    const alle = this._boxen();
    const kein_tv = alle.filter((i) => st[i].attributes.device_class !== "tv");
    const hier = kein_tv.filter((i) => this._bereich(i) === raum.id);
    const stimmen = this._stimmen();
    return {
      lautsprecher: [hier[0] || kein_tv[0] || alle[0]].filter(Boolean),
      klang: "kirche",
      zaehlen: true,
      art: stimmen.length ? "beides" : "gong",
      text: ANSAGEN[0][1],
      stimme: "",
      sprecher: "",
      weise: "",
      sprache: "",
      takt: 60,
      von: 7,
      bis: 22,
      laut: 40,
      still: true,
      pause: "",
      alt: []
    };
  }
  _gongZeit(d) {
    return `${d.getHours()} Uhr${d.getMinutes() ? ` ${d.getMinutes()}` : ""}`;
  }
  _gongNaechster() {
    const g = this._g;
    const d = /* @__PURE__ */ new Date();
    d.setSeconds(0, 0);
    d.setMinutes(Math.floor(d.getMinutes() / 15) * 15);
    for (let i = 0; i < 200; i++) {
      d.setMinutes(d.getMinutes() + 15);
      const t = d.getHours() * 60 + d.getMinutes();
      const drin = g.von <= g.bis ? t >= g.von * 60 && t <= g.bis * 60 : t >= g.von * 60 || t <= g.bis * 60;
      const tag = `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
      if (d.getMinutes() % g.takt === 0 && drin && tag !== g.pause) return `${tag === heute() ? "Nächster" : "Morgen"} ${d.getHours()}:${String(d.getMinutes()).padStart(2, "0")}`;
    }
    return null;
  }
  _gongText() {
    const e = this._gongEnt();
    if (!e) return "Einrichten";
    if (!this._an(e)) return "Aus";
    if (!this._g) return "An";
    if (this._g.pause === heute()) return "Heute stumm";
    const n = this._gongNaechster();
    return n || "An";
  }
  /* Adresse des Klangs: am liebsten die Kopie auf dem eigenen Server, sonst aus dem Internet. {n} = Zahl der Schläge */
  _klangQuelle(k) {
    var _a;
    return ((_a = this._g.lokal) == null ? void 0 : _a.includes(k.id)) ? `${GONG_ORDNER}/${k.id}${k.schlag ? "-{n}" : ""}.mp3` : klangUrl(k, "{n}").replace("%7Bn%7D", "{n}");
  }
  /* Klang in den Medienordner von Home Assistant kopieren: Viele Lautsprecher spielen nur Adressen aus dem Heimnetz */
  async _klangKopieren(k) {
    var _a;
    if (((_a = this._g.lokal) == null ? void 0 : _a.includes(k.id)) || !this._hass.fetchWithAuth) return;
    for (const n of k.schlag ? [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12] : [1]) {
      const url = klangUrl(k, n);
      const ton = await fetch(url);
      if (!ton.ok) throw new Error("Klang nicht erreichbar");
      const f = new FormData();
      f.append("media_content_id", GONG_ORDNER);
      f.append("file", new File([await ton.blob()], url.split("/").pop(), { type: "audio/mpeg" }));
      const a = await this._hass.fetchWithAuth("/api/media_source/local_source/upload", { method: "POST", body: f });
      if (!a.ok) throw new Error(`Kopieren abgelehnt (${a.status})`);
    }
    this._g.lokal = [...this._g.lokal || [], k.id];
  }
  /* Gemeinsamer Ablauf für Gong und Durchsage. Danach ist der Lautsprecher wieder wie vorher: Lautstärke, Quelle, Ein/Aus. */
  _gongAblauf() {
    const alle = { entity_id: "{{ gong.lautsprecher }}" };
    const einer = { entity_id: "{{ repeat.item.i }}" };
    const spielt = "gong.lautsprecher | select('is_state', ['playing', 'buffering']) | list | count";
    const fuerJeden = (filter, action, data) => ({ repeat: { for_each: `{{ ${filter} | list }}`, sequence: [{ action, continue_on_error: true, target: einer, ...data ? { data } : {} }] } });
    return [
      { variables: {
        vorher: "{% set ns = namespace(l=[]) %}{% for i in gong.lautsprecher %}{% set f = state_attr(i, 'supported_features') | int(0) %}{% set ns.l = ns.l + [{'i': i, 'aus': is_state(i, ['off', 'standby']), 'an_geht': f | bitwise_and(128) > 0, 'aus_geht': f | bitwise_and(256) > 0, 'quelle': (state_attr(i, 'source') or '') if is_state(i, 'playing') and f | bitwise_and(2048) > 0 else ''}] %}{% endfor %}{{ ns.l }}",
        // Lautsprecher mit eigener Ansagefunktion (z. B. Sonos) melden währenddessen nicht „playing“
        eigene_ansage: "{{ gong.lautsprecher | map('state_attr', 'supported_features') | map('int', 0) | map('bitwise_and', 1048576) | select('eq', 0) | list | count == 0 }}"
      } },
      { if: "{{ vorher | selectattr('aus') | selectattr('an_geht') | list | count > 0 }}", then: [
        fuerJeden("vorher | selectattr('aus') | selectattr('an_geht')", "media_player.turn_on"),
        { wait_template: "{{ gong.lautsprecher | select('is_state', ['off', 'standby']) | list | count == 0 }}", timeout: { seconds: 8 }, continue_on_timeout: true },
        { delay: { seconds: 1 } }
      ] },
      // Die Lautstärke ist erst bekannt, wenn der Lautsprecher an ist
      { variables: { pegel: "{% set ns = namespace(l=[]) %}{% for i in gong.lautsprecher %}{% set v = state_attr(i, 'volume_level') %}{% if v is number %}{% set ns.l = ns.l + [{'i': i, 'v': v}] %}{% endif %}{% endfor %}{{ ns.l }}" } },
      { action: "media_player.volume_set", continue_on_error: true, target: alle, data: { volume_level: "{{ gong.laut / 100 }}" } },
      // Manche Lautsprecher melden während des Gongs nie „playing“: Darauf nur kurz warten, sonst entsteht eine lange Pause vor der Ansage
      { if: "{{ art != 'ansage' }}", then: [
        { action: "media_player.play_media", continue_on_error: true, target: alle, data: { media_content_id: "{{ gong.datei | replace('{n}', n | string) }}", media_content_type: "music", announce: true } },
        { if: "{{ not eigene_ansage }}", then: [{ wait_template: `{{ ${spielt} > 0 }}`, timeout: { seconds: 0.3 }, continue_on_timeout: true }] },
        { delay: { seconds: "{{ gong.fest + gong.schlag * n }}" } },
        { if: "{{ eigene_ansage }}", then: [{ delay: { seconds: 1 } }], else: [{ wait_template: `{{ ${spielt} == 0 }}`, timeout: { seconds: 0.05 }, continue_on_timeout: true }] }
      ] },
      { if: "{{ art != 'gong' and gong.stimme != '' }}", then: [
        { action: "tts.speak", continue_on_error: true, target: { entity_id: "{{ gong.stimme }}" }, data: { media_player_entity_id: "{{ gong.lautsprecher }}", message: "{{ nachricht }}", cache: true, ...this._stimmWahl(this._g) } },
        { if: "{{ eigene_ansage }}", then: [{ delay: { seconds: 6 } }], else: [
          { wait_template: `{{ ${spielt} > 0 }}`, timeout: { seconds: 10 }, continue_on_timeout: true },
          { wait_template: `{{ ${spielt} == 0 }}`, timeout: { seconds: 25 }, continue_on_timeout: true }
        ] },
        { delay: { seconds: 1 } }
      ] },
      fuerJeden("pegel", "media_player.volume_set", { volume_level: "{{ repeat.item.v }}" }),
      fuerJeden("vorher | selectattr('quelle')", "media_player.select_source", { source: "{{ repeat.item.quelle }}" }),
      fuerJeden("vorher | selectattr('aus') | selectattr('aus_geht')", "media_player.turn_off")
    ];
  }
  /* Die Automation, die in Home Assistant angelegt wird. Alle Einstellungen stehen in „variables“. */
  _gongAutomation() {
    const g = this._g;
    const k = KLAENGE.find((x) => x.id === g.klang) || KLAENGE[0];
    const test = "trigger.platform is not defined or not trigger.platform";
    return {
      alias: "Gong & Ansage",
      description: "Wird im Raum-Dashboard unter „Gong“ eingestellt. Änderungen hier werden dort überschrieben.",
      mode: "single",
      max_exceeded: "silent",
      variables: { gong: { ...g, datei: this._klangQuelle(k), zaehlt: !!(k.schlag && g.zaehlen), fest: k.fest, schlag: k.schlag } },
      triggers: [{ trigger: "time_pattern", minutes: "/15" }],
      conditions: [{
        condition: "template",
        value_template: "{% set t = now().hour * 60 + now().minute %}{% set von = gong.von * 60 %}{% set bis = gong.bis * 60 %}{{ now().minute % gong.takt == 0 and gong.pause != now().date() | string and ((von <= t <= bis) if von <= bis else (t >= von or t <= bis)) and not (gong.still and gong.lautsprecher | select('is_state', 'playing') | list | count > 0) }}"
      }],
      actions: [
        { variables: {
          art: "{{ gong.art }}",
          n: `{{ ((now().hour + 11) % 12 + 1) if gong.zaehlt and (now().minute == 0 or ${test}) else 1 }}`,
          uhrzeit: "{{ now().hour }} Uhr{{ ' ' ~ now().minute if now().minute > 0 }}",
          gruss: "{% set h = now().hour %}{{ 'Guten Morgen' if 4 <= h < 11 else 'Guten Tag' if 11 <= h < 18 else 'Guten Abend' }}",
          temperatur: "{% set t = states.weather | map(attribute='attributes.temperature') | select('number') | list %}{{ ('minus ' if t[0] | round(0) < 0 else '') ~ (t[0] | round(0) | int | abs) if t else 'unbekannt viele' }}"
        } },
        { variables: { nachricht: "{{ gong.text | replace('{uhrzeit}', uhrzeit) | replace('{gruss}', gruss) | replace('{temperatur}', temperatur) }}" } },
        ...this._gongAblauf()
      ]
    };
  }
  /* Skript „Durchsage“: lässt sich auch in eigenen Automationen verwenden (Feld „text“) */
  _durchsageSkript() {
    const g = this._g;
    const k = this._durchsageKlang();
    return {
      alias: "Durchsage",
      description: "Vom Raum-Dashboard angelegt. Sagt den Text nach einem kurzen Gong an.",
      icon: "mdi:bullhorn",
      mode: "queued",
      fields: { text: { name: "Text", required: true, selector: { text: null } } },
      variables: { gong: { lautsprecher: g.lautsprecher, stimme: g.stimme, laut: g.laut, datei: this._klangQuelle(k), fest: k.fest, schlag: k.schlag }, art: "beides", n: 1, nachricht: "{{ text | default('Achtung') }}" },
      sequence: this._gongAblauf()
    };
  }
  _durchsageKlang() {
    const k = KLAENGE.find((x) => x.id === this._g.klang);
    return k && !k.schlag ? k : KLAENGE.find((x) => x.id === "bahnhof");
  }
  _gongMerken(sofort) {
    clearTimeout(this._gUhr);
    this._gStatus = "Wird gespeichert …";
    this._gUhr = setTimeout(() => this._gongSpeichern(), sofort ? 0 : 700);
    this._zeichnen();
  }
  _gongSpeichern() {
    clearTimeout(this._gUhr);
    this._gUhr = null;
    this._gKette = (this._gKette || Promise.resolve()).then(() => this._gongSchreiben());
    return this._gKette;
  }
  /* Alle deutschen Stimmen aller Sprachdienste: e = Dienst, l = Sprache, v = Stimme, sp = Sprechweise */
  _stimmenLaden() {
    const dienste = this._stimmen().join();
    if (this._sFuer !== dienste) {
      this._sFuer = dienste;
      this._sLauf = this._stimmenHolen();
    }
    return this._sLauf;
  }
  async _stimmenHolen() {
    var _a, _b;
    const liste = [];
    try {
      const a = await this._hass.callWS({ type: "tts/engine/list", language: "de", country: "DE" });
      for (const p of (a == null ? void 0 : a.providers) || []) {
        if (!this._hass.states[p.engine_id] || !((_a = p.supported_languages) == null ? void 0 : _a.length)) continue;
        const dienst = /google_(translate|uebersetzer|ubersetzer)/.test(p.engine_id) ? "Google" : this._name(p.engine_id);
        for (const l of p.supported_languages) {
          const w = await this._hass.callWS({ type: "tts/engine/voices", engine_id: p.engine_id, language: l }).catch(() => null);
          if (!((_b = w == null ? void 0 : w.voices) == null ? void 0 : _b.length)) {
            if (l === p.supported_languages[0]) liste.push({ e: p.engine_id, l, v: "", sp: "", name: dienst, info: dienst === "Google" ? "Frau, braucht Internet" : l });
            continue;
          }
          for (const x of w.voices) {
            const m = /^de_DE-(.+)-(high|medium|low|x_low)$/.exec(x.voice_id);
            if ((m == null ? void 0 : m[1]) === "mls") continue;
            if ((m == null ? void 0 : m[1]) === "thorsten_emotional") {
              for (const [sp, t] of LAUNEN) liste.push({ e: p.engine_id, l, v: x.voice_id, sp, name: `Thorsten ${t}`, info: "Mann, mit Gefühl", rang: 5 });
              continue;
            }
            const n = m && PIPER[m[1]];
            liste.push({ e: p.engine_id, l, v: x.voice_id, sp: "", name: n ? n[0] : x.name, info: n ? `${n[1]}, ${GUETE[m[2]]}` : `${dienst}${/AT$/i.test(l) ? ", Österreich" : /CH$/i.test(l) ? ", Schweiz" : ""}`, rang: m ? ["high", "medium", "low", "x_low"].indexOf(m[2]) : 0 });
          }
        }
      }
      this._sListe = liste.sort((a1, b1) => (a1.rang || 0) - (b1.rang || 0));
    } catch (_) {
      this._sListe = [];
    }
    this._zeichnen();
    return this._sListe;
  }
  _istStimme(x, g) {
    return x.e === g.stimme && x.v === (g.sprecher || "") && x.sp === (g.weise || "");
  }
  /* Angaben für tts.speak: Sprache immer festlegen, sonst spricht der Dienst in seiner Voreinstellung (oft Englisch) */
  _stimmWahl(g) {
    const o = { ...g.sprecher ? { voice: g.sprecher } : {}, ...g.weise ? { speaker: g.weise } : {} };
    return { ...g.sprache ? { language: g.sprache } : {}, ...Object.keys(o).length ? { options: o } : {} };
  }
  /* Gewählte Stimme prüfen. Kann sie kein Deutsch oder gibt es sie nicht mehr, eine deutsche nehmen. */
  async _spracheWaehlen() {
    const g = this._g;
    const l = await this._stimmenLaden();
    if (!l) return;
    const x = l.find((y) => this._istStimme(y, g) && (!g.sprache || y.l === g.sprache)) || l.find((y) => y.e === g.stimme) || l[0];
    if (x) Object.assign(g, { stimme: x.e, sprecher: x.v, weise: x.sp, sprache: x.l });
    else g.sprache = "";
  }
  /* Hörprobe auf diesem Gerät */
  async _stimmProbe(x) {
    var _a;
    (_a = this._ton) == null ? void 0 : _a.pause();
    this._probeText = `${x.name}: Hörprobe wird geladen …`;
    this._zeichnen();
    const fertig = (t) => {
      this._probeText = t;
      this._zeichnen();
    };
    try {
      const g = { stimme: x.e, sprache: x.l, sprecher: x.v, weise: x.sp };
      const { language, options } = this._stimmWahl(g);
      const a = await this._hass.callApi("POST", "tts_get_url", { engine_id: x.e, message: this._probeSatz || "Hallo! So klingt meine Stimme.", cache: true, language, options });
      const ton = this._ton = new Audio(a.path || a.url);
      ton.dataset.k = "stimme";
      ton.onplaying = () => fertig("");
      ton.onerror = () => fertig(`${x.name} ließ sich nicht abspielen. Beim ersten Mal muss die Stimme erst geladen werden, versuch es in einer Minute noch einmal.`);
      await ton.play();
    } catch (e) {
      if ((e == null ? void 0 : e.name) !== "AbortError" && this._probeText) fertig(`${x.name} ließ sich nicht abspielen.`);
    }
  }
  _gehe(pfad) {
    history.pushState(null, "", pfad);
    window.dispatchEvent(new CustomEvent("location-changed", { detail: { replace: false } }));
  }
  /* Auswahl der Stimmen samt Hinweis, wie man weitere bekommt */
  _stimmenHtml(g) {
    var _a;
    this._stimmenLaden();
    const l = this._sListe;
    const viele = l == null ? void 0 : l.some((x) => /^de_DE-/.test(x.v));
    const teile = ((_a = this._hass.config) == null ? void 0 : _a.components) || [];
    const liste = !l ? "<p>Stimmen werden geladen …</p>" : l.length ? `<div class="C ${l.length > 12 ? "viele" : ""}">${l.map((x, i) => `<button data-a="stimme" data-v="${i}" class="${this._istStimme(x, g) ? "on" : ""}" aria-pressed="${this._istStimme(x, g)}"><ha-icon icon="${/fluest|flüst/.test(x.name) ? "mdi:volume-low" : "mdi:account-voice"}"></ha-icon><span>${esc(x.name)}<small>${esc(x.info)}</small></span></button>`).join("")}</div><p role="status">${esc(this._probeText || "Antippen wählt die Stimme und spielt sie auf diesem Gerät vor.")}</p>` : "<p>Es ist noch keine deutsche Stimme eingerichtet.</p>";
    const mehr = !l || viele ? "" : teile.includes("hassio") ? '<p>Mehr deutsche Stimmen gibt es kostenlos mit „Piper“: 1. installieren und starten, 2. unter Geräte &amp; Dienste bei „Piper“ auf Hinzufügen tippen. Danach stehen sie hier.</p><div class="C" style="margin-top:10px"><button data-a="gehe" data-v="/_my_redirect/supervisor_addon?addon=core_piper"><ha-icon icon="mdi:download"></ha-icon>1. Piper installieren</button><button data-a="gehe" data-v="/config/integrations/dashboard"><ha-icon icon="mdi:plus"></ha-icon>2. Piper hinzufügen</button></div>' : '<p>Mehr deutsche Stimmen gibt es kostenlos mit „Piper“. Bei deiner Installation läuft Piper als eigener Docker-Container (rhasspy/wyoming-piper, Port 10200). Danach hier mit der Adresse des Servers verbinden.</p><div class="C" style="margin-top:10px"><button data-a="gehe" data-v="/_my_redirect/config_flow_start?domain=wyoming"><ha-icon icon="mdi:plus"></ha-icon>Piper verbinden</button></div>';
    const google = l && !l.some((x) => x.name === "Google") && !viele ? '<div class="C" style="margin-top:10px"><button data-a="gehe" data-v="/_my_redirect/config_flow_start?domain=google_translate"><ha-icon icon="mdi:plus"></ha-icon>Google-Stimme hinzufügen</button></div>' : "";
    return `${liste}${mehr}${google}`;
  }
  async _gongSchreiben() {
    var _a, _b;
    let hinweis = "";
    await this._spracheWaehlen();
    this._g.fassung = GONG_FASSUNG;
    try {
      for (const k of /* @__PURE__ */ new Set([KLAENGE.find((x) => x.id === this._g.klang) || KLAENGE[0], this._durchsageKlang()])) {
        if (!((_a = this._g.lokal) == null ? void 0 : _a.includes(k.id)) && this._hass.fetchWithAuth) {
          this._gStatus = "Klang wird kopiert …";
          this._zeichnen();
        }
        await this._klangKopieren(k);
      }
    } catch (_) {
      hinweis = " (Klang kommt aus dem Internet)";
    }
    try {
      await this._hass.callApi("POST", `config/automation/config/${GONG_ID}`, this._gongAutomation());
      if (this._g.stimme) await this._hass.callApi("POST", `config/script/config/${DURCHSAGE_ID}`, this._durchsageSkript());
      this._gStatus = `Gespeichert${hinweis}`;
    } catch (e) {
      this._gStatus = `Nicht gespeichert: ${((_b = e == null ? void 0 : e.body) == null ? void 0 : _b.message) || (e == null ? void 0 : e.message) || "unbekannter Fehler"}`;
    }
    this._zeichnen();
  }
  async _gongTest() {
    if (this._gUhr) await this._gongSpeichern();
    const e = this._gongEnt();
    if (e) this._dienst("automation", "trigger", { entity_id: e, skip_condition: true });
  }
  _vorhoeren(id) {
    var _a;
    const k = KLAENGE.find((x) => x.id === id);
    const lief = this._ton && !this._ton.paused && this._ton.dataset.k === id;
    (_a = this._ton) == null ? void 0 : _a.pause();
    if (lief || !k) return;
    this._ton = new Audio(klangUrl(k, 1));
    this._ton.dataset.k = id;
    this._ton.play().catch(() => {
    });
  }
  async _durchsage(text) {
    var _a;
    if (!text || !((_a = this._g) == null ? void 0 : _a.stimme)) return;
    const skript = this._hass.states[`script.${DURCHSAGE_ID}`];
    if (this._gUhr || !skript || skript.attributes.restored) await this._gongSpeichern();
    this._dienst("script", DURCHSAGE_ID, { text });
  }
  /* Lautsprecher holen den Ton bei Home Assistant ab. Kennt HA seine eigene Adresse nicht richtig, bleibt es still. */
  async _netzPruefen() {
    if (this._netz !== void 0) return;
    this._netz = "";
    if (!/^(192\.168\.|10\.|172\.(1[6-9]|2\d|3[01])\.)/.test(location.hostname)) return;
    try {
      const u = await this._hass.callWS({ type: "network/url" });
      if (!(u == null ? void 0 : u.internal) || new URL(u.internal).host !== location.host) {
        this._netz = (u == null ? void 0 : u.internal) || "unbekannt";
        this._zeichnen();
      }
    } catch (_) {
    }
  }
  _gongSeite(raum) {
    var _a;
    const st = this._hass.states;
    const e = this._gongEnt();
    const admin = ((_a = this._hass.user) == null ? void 0 : _a.is_admin) !== false;
    if (!this._g && !e) {
      this._gEntwurf || (this._gEntwurf = this._gongNeu(raum));
      this._stimmenLaden();
    }
    const g = this._g || this._gEntwurf;
    const wahl = (k2, liste, kl = "") => `<div class="C ${kl}">${liste.map(([v, t, icon]) => `<button data-a="g" data-e="${k2}" data-v="${esc(JSON.stringify(v))}" class="${g[k2] === v ? "on" : ""}" aria-pressed="${g[k2] === v}">${icon ? `<ha-icon icon="${icon}"></ha-icon>` : ""}${esc(t)}</button>`).join("")}</div>`;
    const schalter = (k2, t, klein = "") => `<button class="S" role="switch" aria-checked="${!!g[k2]}" data-a="g" data-e="${k2}" data-v="${!g[k2]}"><span>${t}${klein ? `<small>${klein}</small>` : ""}</span><i></i></button>`;
    const spieler = this._boxen().sort((a, b) => SORT.compare(this._name(a), this._name(b)));
    const boxen = `<div class="b"><h3>Lautsprecher</h3><div class="C">${spieler.map((i) => `<button data-a="gbox" data-e="${esc(i)}" class="${(g == null ? void 0 : g.lautsprecher.includes(i)) ? "on" : ""}" aria-pressed="${!!(g == null ? void 0 : g.lautsprecher.includes(i))}"><ha-icon icon="${esc(this._icon(i))}"></ha-icon>${esc(this._name(i))}</button>`).join("")}</div></div>`;
    const alt = this._alle("automation").filter((i) => st[i] && i !== e && !st[i].attributes.restored);
    const gefunden = alt.filter((i) => {
      var _a2;
      return ALTE_ANSAGE.test(`${st[i].attributes.friendly_name} ${i}`) || ((_a2 = g == null ? void 0 : g.alt) == null ? void 0 : _a2.includes(i));
    });
    const bisher = !alt.length ? "" : `<div class="b"><h3>Bisherige Ansage</h3>${gefunden.map((i) => `<button class="S" role="switch" aria-checked="${this._an(i)}" data-a="schalten" data-e="${esc(i)}"><span>${esc(this._name(i))}<small>${this._an(i) ? "Läuft noch" : "Abgeschaltet"}</small></span><i></i></button>`).join("")}
      <div class="F"><select data-a="galt" aria-label="Andere Automation hinzufügen"><option value="">${gefunden.length ? "Weitere Automation zeigen …" : "Welche Automation sagt bisher an?"}</option>${alt.filter((i) => !gefunden.includes(i)).map((i) => `<option value="${esc(i)}">${esc(this._name(i))}</option>`).join("")}</select></div>
      <p>Schalte die alte Ansage hier ab, sonst hörst du beide.</p></div>`;
    if (!e) {
      return `<section class="G"><div class="b"><div class="kopf">${bild("gong", { an: true })}<div><b>Gong &amp; Ansage</b><small>Klang, Text und Zeiten selbst bestimmen</small></div></div>
        <p>${admin ? "Wähle deinen Lautsprecher und tippe auf „Einrichten“. Dabei wird in Home Assistant eine Automation „Gong &amp; Ansage“ angelegt." : "Zum Einrichten muss sich ein Administrator anmelden."}</p>
        ${admin ? `<button class="gross" data-a="gneu" ${g.lautsprecher.length ? "" : "disabled"}>Einrichten</button>` : ""}${this._gStatus ? `<p role="status">${esc(this._gStatus)}</p>` : ""}</div>${boxen}${bisher}</section>`;
    }
    this._netzPruefen();
    const netz = this._netz ? `<p role="alert"><b>Achtung:</b> Home Assistant nennt den Lautsprechern die Adresse ${esc(this._netz)}. Bleibt es still, trage unter Einstellungen → System → Netzwerk als lokale Adresse ${esc(location.origin)} ein.</p>` : "";
    const kopf = `<div class="b"><div class="kopf">${bild("gong", { an: this._gongLaeuft() })}<div><b>Gong &amp; Ansage</b><small role="status">${esc(this._gongText())}${this._gStatus ? ` · ${esc(this._gStatus)}` : ""}</small></div><button role="switch" aria-checked="${this._an(e)}" aria-label="Gong und Ansage" data-a="schalten" data-e="${esc(e)}"><i></i></button></div>
      <div class="C" style="margin-top:12px"><button data-a="gtest"><ha-icon icon="mdi:play"></ha-icon>Jetzt anhören</button>${g && admin ? `<button data-a="g" data-e="pause" data-v="${esc(JSON.stringify(g.pause === heute() ? "" : heute()))}" class="${g.pause === heute() ? "on" : ""}" aria-pressed="${g.pause === heute()}"><ha-icon icon="mdi:sleep"></ha-icon>Heute stumm</button>` : ""}</div>${netz}</div>`;
    if (!g || !admin) return `<section class="G">${kopf}</section>`;
    const k = KLAENGE.find((x) => x.id === g.klang) || KLAENGE[0];
    const stimmen = this._stimmen();
    const wetter = this._alle("weather").map((i) => st[i]).find((x) => x && num(x.attributes.temperature) !== null);
    const vorlagen = ANSAGEN.filter(([, t]) => wetter || !t.includes("{temperatur}"));
    const eigen = !ANSAGEN.some(([, t]) => t === g.text);
    const d = /* @__PURE__ */ new Date();
    d.setMinutes(0);
    const h = d.getHours();
    const probe = g.text.replace(/{uhrzeit}/g, this._gongZeit(d)).replace(/{gruss}/g, h >= 4 && h < 11 ? "Guten Morgen" : h >= 11 && h < 18 ? "Guten Tag" : "Guten Abend").replace(/{temperatur}/g, wetter ? this._zahl(wetter.attributes.temperature, 0) : "–");
    const stunden = (key) => `<select data-a="gsel" data-e="${key}" aria-label="${key === "von" ? "Von" : "Bis"}">${[...Array(24)].map((_, i) => `<option value="${i}" ${g[key] === i ? "selected" : ""}>${i} Uhr</option>`).join("")}</select>`;
    this._probeSatz = probe;
    const ansage = g.art === "gong" ? "" : `<div class="C" style="margin-top:12px">${vorlagen.map(([n, t]) => `<button data-a="g" data-e="text" data-v="${esc(JSON.stringify(t))}" class="${g.text === t ? "on" : ""}" aria-pressed="${g.text === t}">${n}</button>`).join("")}<button data-a="geigen" class="${eigen ? "on" : ""}" aria-pressed="${eigen}">Eigener Text</button></div>
        ${eigen ? `<div class="F"><input type="text" maxlength="200" data-a="gtext" value="${esc(g.text)}" aria-label="Eigener Ansagetext"></div><p>Platzhalter: {uhrzeit}, {gruss}, {temperatur}</p>` : ""}<p>Klingt so: „${esc(probe)}“</p>`;
    return `<section class="G">${kopf}
      <div class="b"><h3>Klang</h3>${wahl("klang", KLAENGE.map((x) => [x.id, x.name, x.icon]))}<p>Antippen spielt den Klang auf diesem Gerät vor.</p>${k.schlag ? schalter("zaehlen", "Stunden mitzählen", "Um 3 Uhr drei Schläge, um 4 Uhr vier") : ""}</div>
      <div class="b"><h3>Was soll kommen?</h3>${wahl("art", [["gong", "Nur Gong"], ["beides", "Gong + Ansage"], ["ansage", "Nur Ansage"]], "d3")}${ansage}</div>
      <div class="b"><h3>Stimme</h3>${this._stimmenHtml(g)}</div>
      <div class="b"><h3>Wann?</h3>${wahl("takt", [[60, "Jede Stunde"], [30, "Alle 30 Min"], [15, "Alle 15 Min"]], "d3")}<div class="F">Von${stunden("von")}bis${stunden("bis")}</div>${schalter("still", "Musik nicht unterbrechen", "Fällt aus, wenn der Lautsprecher gerade spielt")}</div>
      <div class="b"><h3>Lautstärke</h3>${this._regler("glaut", "gong", g.laut, "Lautstärke des Gongs", "#ffd479").replace("<label>", '<label class="lt">')}<p>Danach ist der Lautsprecher wieder wie vorher: Lautstärke, Quelle, Ein oder Aus.</p></div>
      ${boxen}
      ${stimmen.length ? `<div class="b"><h3>Durchsage jetzt</h3><div class="C">${DURCHSAGEN.map((t) => `<button data-a="durchsage" data-v="${esc(t)}"><ha-icon icon="mdi:bullhorn"></ha-icon>${esc(t)}</button>`).join("")}</div><div class="F"><input type="text" maxlength="200" data-a="dtext" placeholder="Eigene Durchsage" aria-label="Eigene Durchsage" value="${esc(this._dText || "")}">${this._knopf("dsenden", "", "mdi:send", "Durchsage senden", "an")}</div></div>` : ""}
      ${bisher}</section>`;
  }
  /* ---------- Räume sortieren ---------- */
  async _ordnungLaden() {
    try {
      const d = await this._hass.callWS({ type: "frontend/get_user_data", key: "raum_dashboard" });
      this._daten = (d == null ? void 0 : d.value) || {};
      if (Array.isArray(this._daten.sender)) {
        this._sender = this._daten.sender;
        this._zeichnen();
      }
      const o = this._daten.reihenfolge;
      if (!Array.isArray(o) || o.join() === this._ordnung.join()) return;
      this._ordnung = o;
      this._zeigen = true;
      this._zeichnen();
    } catch (_) {
    }
  }
  async _ordnungSpeichern(ids) {
    this._ordnung = ids;
    try {
      localStorage.setItem("raum-dashboard-ordnung", JSON.stringify(ids));
    } catch (_) {
    }
    if (!await this._datenSpeichern({ reihenfolge: ids })) {
      this.dispatchEvent(new CustomEvent("hass-notification", { detail: { message: "Die Reihenfolge ist nur auf diesem Gerät gespeichert." }, bubbles: true, composed: true }));
    }
  }
  async _datenSpeichern(neu) {
    this._daten = { ...this._daten || {}, ...neu };
    try {
      await this._hass.callWS({ type: "frontend/set_user_data", key: "raum_dashboard", value: this._daten });
      return true;
    } catch (_) {
      return false;
    }
  }
  _sortHtml() {
    return `<div class="u" role="dialog" aria-modal="true" aria-labelledby="so"><div class="b j"><b id="so">Räume sortieren</b><p>Am Griff ziehen oder die Pfeile antippen.</p>
      <ol>${this._raeume.slice(1).map((r) => `<li data-id="${esc(r.id)}"><span class="griff"><ha-icon icon="mdi:drag"></ha-icon></span><i>${esc(r.name)}</i><button data-a="hoch" aria-label="${esc(r.name)} nach oben"><ha-icon icon="mdi:arrow-up"></ha-icon></button><button data-a="runter" aria-label="${esc(r.name)} nach unten"><ha-icon icon="mdi:arrow-down"></ha-icon></button></li>`).join("")}</ol>
      <span><button data-a="sortnein">Abbrechen</button><button class="ja" data-a="sortok">Speichern</button></span></div></div>`;
  }
  // Verschoben werden immer die Nachbarn, nie die gezogene Zeile: sonst verliert sie den Finger
  _ziehen(e) {
    const li = e.target.closest("li");
    const ol = li.parentElement;
    li.classList.add("zieht");
    let y = e.clientY;
    let lauf;
    const pruefen = () => {
      const vor = li.previousElementSibling;
      const nach = li.nextElementSibling;
      if (vor && y < vor.getBoundingClientRect().bottom - 14) li.after(vor);
      else if (nach && y > nach.getBoundingClientRect().top + 14) li.before(nach);
      const k = ol.getBoundingClientRect();
      if (y < k.top + 36) ol.scrollTop -= 7;
      else if (y > k.bottom - 36) ol.scrollTop += 7;
      lauf = requestAnimationFrame(pruefen);
    };
    const zug = (ev) => {
      y = ev.clientY;
    };
    const ende = () => {
      cancelAnimationFrame(lauf);
      li.classList.remove("zieht");
      window.removeEventListener("pointermove", zug);
      for (const n of ["pointerup", "pointercancel"]) window.removeEventListener(n, ende);
    };
    window.addEventListener("pointermove", zug);
    for (const n of ["pointerup", "pointercancel"]) window.addEventListener(n, ende);
    pruefen();
  }
  /* ---------- Räume wechseln ---------- */
  _wechsel(id) {
    var _a;
    (_a = this.shadowRoot.activeElement) == null ? void 0 : _a.blur();
    this._raum = id;
    this._zeigen = true;
    try {
      localStorage.setItem("raum-dashboard-raum", id);
    } catch (_) {
    }
    this._zeichnen();
  }
  _wischTeile() {
    return [...this.shadowRoot.querySelectorAll(".h, main")];
  }
  _wischStart(e) {
    const t = e.touches[0];
    const rand = t.clientX < 24 || t.clientX > window.innerWidth - 24;
    if (e.touches.length > 1) {
      this._wischEnde(false);
      return;
    }
    this._wisch = rand || this._kacheln || this._frage || this._sort || this._mb || e.target.closest(".s, input") ? null : { x: t.clientX, y: t.clientY, dx: 0, zeit: Date.now(), quer: false };
  }
  _wischZug(e) {
    const w = this._wisch;
    if (!w) return;
    const t = e.touches[0];
    w.dx = t.clientX - w.x;
    const dy = Math.abs(t.clientY - w.y);
    if (!w.quer) {
      if (dy > 12 && dy > Math.abs(w.dx)) {
        this._wisch = null;
        return;
      }
      if (Math.abs(w.dx) < 14 || Math.abs(w.dx) < dy * 1.4) return;
      w.quer = true;
      this._belegt = true;
      clearTimeout(this._halten);
      clearTimeout(this._frei);
    }
    const i = this._raeume.findIndex((r) => r.id === this._raum);
    w.ziel = this._raeume[i + (w.dx < 0 ? 1 : -1)];
    const zug = w.ziel ? w.dx : w.dx / 4;
    this._wischTeile().forEach((n) => {
      n.style.willChange = "transform, opacity";
      n.style.transform = `translateX(${zug}px)`;
      n.style.opacity = 1 - Math.min(0.6, Math.abs(zug) / 400);
    });
  }
  _wischEnde(fertig) {
    const w = this._wisch;
    this._wisch = null;
    if (!(w == null ? void 0 : w.quer)) return;
    const teile = this._wischTeile();
    teile.forEach((n) => n.removeAttribute("style"));
    this._gewischt = Date.now();
    this._belegt = false;
    clearTimeout(this._frei);
    const weit = Math.abs(w.dx) > 80 || Math.abs(w.dx) > 35 && Date.now() - w.zeit < 250;
    const los = fertig && weit && w.ziel;
    let von = w.ziel ? w.dx : w.dx / 4;
    if (los) {
      von = w.dx < 0 ? 140 : -140;
      this._wechsel(w.ziel.id);
    } else this._zeichnen();
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    this._wischTeile().forEach((n) => n.animate([{ transform: `translateX(${von}px)`, opacity: los ? 0 : 0.8 }, { transform: "none", opacity: 1 }], { duration: 220, easing: "cubic-bezier(.2,.8,.3,1)" }));
  }
  /* ---------- Bedienung ---------- */
  _dienst(d, s, daten, ohneVorschau) {
    this.dispatchEvent(new CustomEvent("haptic", { detail: "light", bubbles: true, composed: true }));
    if (!ohneVorschau) this._erwarten(d, s, daten);
    return Promise.resolve(this._echt.callService(d, s, daten)).catch((e) => {
      for (const id of [].concat(daten.entity_id || [])) this._vor.delete(id);
      this._neuMischen();
      this.dispatchEvent(new CustomEvent("hass-notification", { detail: { message: `Das hat nicht geklappt: ${(e == null ? void 0 : e.message) || e}` }, bubbles: true, composed: true }));
      return false;
    });
  }
  _info(id) {
    this.dispatchEvent(new CustomEvent("hass-more-info", { detail: { entityId: id }, bubbles: true, composed: true }));
  }
  _druck(e) {
    if (e.target.closest(".griff")) {
      e.preventDefault();
      this._ziehen(e);
      return;
    }
    clearTimeout(this._frei);
    this._lang = false;
    if (e.target.closest("button,input[type=range]")) this._belegt = true;
    const b = e.target.closest(".o[data-e]");
    clearTimeout(this._halten);
    if (b) this._halten = setTimeout(() => {
      this._lang = true;
      this._info(b.dataset.e);
    }, 600);
  }
  _klick(e) {
    var _a, _b, _c, _d, _e, _f, _g, _h, _i, _j, _k;
    const b = e.target.closest("button[data-a]");
    clearTimeout(this._halten);
    this._belegt = false;
    if (!b || b.disabled) return;
    if (this._lang) {
      this._lang = false;
      return;
    }
    if (Date.now() - (this._gewischt || 0) < 350) return;
    const { a, e: id, v } = b.dataset;
    const inh = this._inhalt[this._raum] || {};
    const da = (k) => (inh[k] || []).filter((i) => !fort(this._hass.states[i]));
    switch (a) {
      case "tor":
        this._frage = { id, v };
        this._zeichnen();
        (_a = this.shadowRoot.querySelector("[data-a=nein]")) == null ? void 0 : _a.focus({ preventScroll: true });
        break;
      case "g":
        this._g[id] = JSON.parse(v);
        if (id === "klang") this._vorhoeren(this._g.klang);
        this._gongMerken(id === "pause");
        break;
      case "mpower":
        if (this._mAn(id)) {
          this._mNr = (this._mNr || 0) + 1;
          this._mText = null;
          if (this._zuletzt[id]) this._zuletzt[id].pause = false;
          this._erwarten("media_player", "turn_off", { entity_id: id });
          this._mReihe(id, async () => {
            await this._mBefehl(id, "turn_off");
            this._mNachfragen(id, 1500);
          });
        } else this._mReihe(id, () => this._mEin(id));
        break;
      case "mstumm":
        this._dienst("media_player", "volume_mute", { entity_id: id, is_volume_muted: !this._hass.states[id].attributes.is_volume_muted });
        break;
      case "mpause":
        this._mPause(id);
        break;
      case "mweiter":
        this._mWeiter(id);
        break;
      case "mb":
        this._mb = { i: id, art: "radio", pfad: [{ titel: "Radio" }], liste: [], suche: "", text: "Tippe einen Vorschlag an oder suche deinen Sender." };
        this._mbNeu = true;
        this._zeichnen();
        break;
      case "msender":
        this._mSpielen(id, this._sender[Number(v)]);
        break;
      case "mbzu":
        this._mb = null;
        this._zeichnen();
        break;
      case "mbart":
        this._mb.art = v;
        this._mb.pfad = [];
        if (v === "radio") {
          this._mb.pfad = [{ titel: "Radio" }];
          this._mbZeigen({ liste: [], suche: "", text: "Tippe einen Vorschlag an oder suche deinen Sender." });
        } else this._mbOeffnen({ titel: "Vom Gerät" });
        break;
      case "mbzurueck":
        this._mb.pfad.pop();
        this._mbOeffnen(this._mb.pfad[this._mb.pfad.length - 1], true);
        break;
      case "mbtipp":
        this._mbSuchen(v);
        break;
      case "mbsuchen":
        this._mbSuchen((_b = this.shadowRoot.querySelector("[data-a=mbsuche]")) == null ? void 0 : _b.value.trim());
        break;
      case "mbauf": {
        const x = this._mb.liste[Number(v)];
        this._mbOeffnen({ id: x.media_content_id, typ: x.media_content_type, titel: x.title });
        break;
      }
      case "mbw": {
        const x = this._mb.liste[Number(v)];
        if (x.can_play) this._mSpielen(this._mb.i, { id: x.media_content_id, typ: x.media_content_type, name: x.title });
        else if (x.can_expand) this._mbOeffnen({ id: x.media_content_id, typ: x.media_content_type, titel: x.title });
        break;
      }
      case "mbstern": {
        const x = this._mb.liste[Number(v)];
        const da_ = this._sender.some((y) => y.id === x.media_content_id);
        this._sender = da_ ? this._sender.filter((y) => y.id !== x.media_content_id) : [...this._sender, { id: x.media_content_id, typ: x.media_content_type, name: x.title.slice(0, 60) }].slice(-12);
        this._datenSpeichern({ sender: this._sender });
        this._mbNeu = true;
        this._zeichnen();
        break;
      }
      case "stimme": {
        const x = (_c = this._sListe) == null ? void 0 : _c[Number(v)];
        if (!x) break;
        Object.assign(this._g, { stimme: x.e, sprecher: x.v, weise: x.sp, sprache: x.l });
        this._stimmProbe(x);
        this._gongMerken();
        break;
      }
      case "gehe":
        this._gehe(v);
        break;
      case "geigen":
        this._g.text = `${this._g.text} `;
        this._zeichnen();
        (_d = this.shadowRoot.querySelector("[data-a=gtext]")) == null ? void 0 : _d.focus();
        break;
      case "gbox": {
        const g = this._g || this._gEntwurf;
        const l = g.lautsprecher.includes(id) ? g.lautsprecher.filter((i) => i !== id) : [...g.lautsprecher, id];
        if (this._g && !l.length) break;
        g.lautsprecher = l;
        if (this._g) this._gongMerken();
        else this._zeichnen();
        break;
      }
      case "gneu":
        this._g = this._gEntwurf;
        this._gEntwurf = null;
        this._gongMerken(true);
        break;
      case "gtest":
        this._gongTest();
        break;
      case "durchsage":
        this._durchsage(v);
        break;
      case "dsenden":
        this._durchsage((this._dText || "").trim());
        this._dText = "";
        this._zeichnen();
        break;
      case "menue":
        this.dispatchEvent(new CustomEvent("hass-toggle-menu", { bubbles: true, composed: true }));
        break;
      case "sort":
        this._sort = true;
        this._zeichnen();
        break;
      case "sortnein":
        this._sort = false;
        this._zeichnen();
        break;
      case "sortok": {
        const ids = [...this.shadowRoot.querySelectorAll(".j li")].map((n) => n.dataset.id);
        this._sort = false;
        this._zeigen = true;
        this._ordnungSpeichern(ids);
        this._zeichnen();
        break;
      }
      case "hoch":
      case "runter": {
        const li = b.closest("li");
        if (a === "hoch") (_e = li.previousElementSibling) == null ? void 0 : _e.before(li);
        else (_f = li.nextElementSibling) == null ? void 0 : _f.after(li);
        li.scrollIntoView({ block: "nearest" });
        b.focus({ preventScroll: true });
        break;
      }
      case "nein":
        this._frage = null;
        this._zeichnen();
        break;
      case "ja": {
        const f = this._frage;
        this._frage = null;
        this._zeichnen();
        if (!f) break;
        if (f.v !== "impuls") this._dienst("cover", f.v, { entity_id: f.id });
        else this._dienst(dom(f.id), /button$/.test(dom(f.id)) ? "press" : "turn_on", { entity_id: f.id });
        break;
      }
      case "raum": {
        const neu = this._kacheln;
        this._kacheln = false;
        this._tab = "start";
        this._wechsel(v);
        if (neu) window.scrollTo(0, 0);
        break;
      }
      case "kacheln":
        (_g = this.shadowRoot.activeElement) == null ? void 0 : _g.blur();
        this._kacheln = true;
        this._zeichnen();
        window.scrollTo(0, 0);
        break;
      case "tab":
        (_h = this.shadowRoot.activeElement) == null ? void 0 : _h.blur();
        this._tab = v;
        this._zeigen = true;
        this._zeichnen();
        break;
      case "info":
        this._info(id);
        break;
      case "schalten":
        this._dienst(dom(id), this._an(id) ? "turn_off" : "turn_on", { entity_id: id });
        break;
      case "szene":
        this._dienst(dom(id), "turn_on", { entity_id: id });
        break;
      case "dienst":
        this._dienst(...v.split("."), { entity_id: id });
        break;
      case "rolle":
        this._dienst("cover", v, { entity_id: id });
        break;
      case "rollen": {
        const l = da("rollladen");
        if (l.length) this._dienst("cover", v, { entity_id: l });
        break;
      }
      case "alle": {
        const an = da(v).filter((i) => v === "medien" ? this._mAn(i) : this._an(i));
        const l = an.length ? an : da(v);
        for (const d of new Set(l.map(dom))) this._dienst(d, an.length ? "turn_off" : "turn_on", { entity_id: l.filter((i) => dom(i) === d) });
        break;
      }
      case "grad": {
        const at = this._hass.states[id].attributes;
        const schritt = num(at.target_temp_step) || 0.5;
        const roh = this._soll(id) + Number(v) * schritt;
        const wert = Math.min((_i = at.max_temp) != null ? _i : 35, Math.max((_j = at.min_temp) != null ? _j : 5, Math.round(roh * 100) / 100));
        this._ziel[id] = { wert, zeit: Date.now() };
        clearTimeout((_k = this._senden) == null ? void 0 : _k[id]);
        (this._senden || (this._senden = {}))[id] = setTimeout(() => this._dienst("climate", "set_temperature", { entity_id: id, temperature: wert }), 500);
        setTimeout(() => this._zeichnen(), 4200);
        this._zeichnen();
        break;
      }
      default:
    }
  }
  _schieben(e) {
    const n = e.target;
    if (n.dataset.a === "dtext") this._dText = n.value;
    if (n.type !== "range") return;
    this._belegt = true;
    n.style.setProperty("--w", `${n.value}%`);
    n.parentElement.querySelector("output").textContent = `${n.value}%`;
    if (n.dataset.a === "laut" && !this._lUhr) this._lUhr = setTimeout(() => {
      this._lUhr = null;
      if (this._belegt) Promise.resolve(this._echt.callService("media_player", "volume_set", { entity_id: n.dataset.e, volume_level: n.value / 100 })).catch(() => {
      });
    }, 250);
  }
  _gesetzt(e) {
    const { a, e: id } = e.target.dataset;
    if (a === "dtext") return;
    if (a === "mquelle" || a === "mklang") {
      const v = e.target.value;
      e.target.blur();
      this._html = null;
      if (v) this._mEin(id).then(() => a === "mquelle" ? this._dienst("media_player", "select_source", { entity_id: id, source: v }) : this._dienst("media_player", "select_sound_mode", { entity_id: id, sound_mode: v }));
      return;
    }
    if (a === "mbsuche") {
      const v = e.target.value.trim();
      e.target.blur();
      this._mbSuchen(v);
      return;
    }
    if (a === "gsel" || a === "gtext" || a === "galt") {
      const v = e.target.value;
      if (a === "gsel") this._g[id] = Number(v);
      if (a === "gtext") this._g.text = v.trim() || ANSAGEN[0][1];
      if (a === "galt") {
        if (!v) return;
        const g = this._g || this._gEntwurf;
        g.alt = [...g.alt || [], v];
      }
      e.target.blur();
      if (this._g) this._gongMerken();
      else this._zeichnen();
      return;
    }
    const w = Number(e.target.value);
    this._belegt = false;
    this._ziel[a + id] = { wert: w, zeit: Date.now() };
    setTimeout(() => this._zeichnen(), a === "laut" ? 8100 : 3100);
    if (a === "hell") this._dienst("light", w ? "turn_on" : "turn_off", w ? { entity_id: id, brightness_pct: w } : { entity_id: id });
    if (a === "position") this._dienst("cover", "set_cover_position", { entity_id: id, position: w });
    if (a === "glaut") {
      this._g.laut = w;
      this._gongMerken();
    }
    if (a === "laut") {
      clearTimeout(this._lUhr);
      this._lUhr = null;
      this._dienst("media_player", "volume_set", { entity_id: id, volume_level: w / 100 });
      this._mNachfragen(id, 1200);
    }
  }
}
if (!customElements.get("raum-dashboard")) customElements.define("raum-dashboard", RaumDashboard);
window.customCards = window.customCards || [];
if (!window.customCards.some((c) => c.type === "raum-dashboard")) {
  window.customCards.push({ type: "raum-dashboard", name: "Raum-Dashboard", description: "Räume, Licht, Rollläden, Klima, Medien und Sicherheit auf einer Seite.", preview: false });
}
