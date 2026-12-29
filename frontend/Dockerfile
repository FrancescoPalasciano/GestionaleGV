FROM node:22-alpine

WORKDIR /workspace

RUN apk add --no-cache curl wget

# Installazione dipendenze
COPY package*.json ./
RUN npm ci

# Copia del codice sorgente
COPY . .

# Il processo non gira come root: può scrivere solo nella cartella del progetto
RUN chown -R node:node /workspace
USER node

EXPOSE 3000

HEALTHCHECK --interval=20s --timeout=5s --start-period=40s --retries=3 \
  CMD wget -q --spider http://127.0.0.1:3000/ || exit 1

# Versione pubblicata: compila e serve solo i file statici (la build avviene all'avvio per leggere VITE_API_URL).
# Il server di sviluppo di Vite NON va esposto in rete: dà accesso ai file del container.
CMD ["npm", "start"]
