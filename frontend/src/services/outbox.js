/**
 * Operazioni inviate ma non ancora confermate dal server.
 * Ogni operazione viene scritta qui PRIMA di partire e tolta solo quando il server risponde: se cade la rete
 * o si chiude la pagina, viene reinviata appena torna la connessione. La chiave (Idempotency-Key) evita doppioni
 * quando la prima richiesta era arrivata ma si era persa solo la risposta.
 */
const STORAGE_KEY = 'gv_outbox';

// Copia in memoria: se il browser nega localStorage la coda vale almeno finché la pagina è aperta
let memory = null;

function read() {
  try {
    const items = JSON.parse(localStorage.getItem(STORAGE_KEY) || '[]');
    return Array.isArray(items) ? items : [];
  } catch {
    return memory || [];
  }
}

function write(items) {
  memory = items;
  try {
    if (items.length) localStorage.setItem(STORAGE_KEY, JSON.stringify(items));
    else localStorage.removeItem(STORAGE_KEY);
  } catch {
    // Spazio esaurito o storage bloccato: resta la copia in memoria
  }
}

function newKey() {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) return crypto.randomUUID();
  // randomUUID manca sulle pagine http: getRandomValues c'è sempre
  return Array.from(crypto.getRandomValues(new Uint8Array(16)), (b) => b.toString(16).padStart(2, '0')).join('');
}

export const outbox = {
  add(owner, endpoint, body, label) {
    const item = { key: newKey(), owner, endpoint, body, label, createdAt: Date.now() };
    write([...read(), item]);
    return item;
  },
  remove(key) {
    write(read().filter((item) => item.key !== key));
  },
  list(owner) {
    return read().filter((item) => item.owner === owner);
  },
};
