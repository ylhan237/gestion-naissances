# syntax=docker/dockerfile:1

# 1. Construire le site, avec Node.js
FROM node:24-alpine AS construction
WORKDIR /source
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund
COPY . .
RUN npx vite build

# 2. L'image finale : seulement nginx et des fichiers statiques. Partir d'Alpine évite des composants inutiles,
# donc des failles à corriger
FROM alpine:3.25
# Corrige les failles connues des paquets Alpine. La CI donne la date du jour,
# sinon le cache garderait d'anciens paquets
ARG DATE_MAJ=
RUN echo "Mise à jour ${DATE_MAJ}" && apk upgrade --no-cache && apk add --no-cache nginx
COPY nginx.conf /etc/nginx/nginx.conf
COPY --from=construction /source/dist /usr/share/nginx/html
USER 10001:10001
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --retries=3 CMD ["wget", "-q", "-O", "/dev/null", "http://127.0.0.1:8080/sante"]
STOPSIGNAL SIGQUIT
# Au premier plan, erreurs sur la sortie du conteneur
CMD ["nginx", "-e", "/dev/stderr", "-g", "daemon off;"]
