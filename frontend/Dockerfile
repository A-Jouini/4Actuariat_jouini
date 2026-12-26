# Etape 1 : construction du site Angular
FROM node:24.24.0-alpine AS build
WORKDIR /build
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build

# Etape 2 : fichiers statiques servis par nginx
FROM nginx:1.30.9-alpine
# Adresse du backend, modifiable au lancement : la meme image sert en Compose et en Kubernetes
ENV BACKEND_URL=http://backend:8080
COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /build/dist/frontend/browser /usr/share/nginx/html
EXPOSE 80
