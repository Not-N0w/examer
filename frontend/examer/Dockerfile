FROM node:24-alpine AS build
WORKDIR /app

COPY package.json package-lock.json ./
RUN npm ci
COPY angular.json tsconfig.json ./
COPY src/ src/
RUN npm run build

FROM caddy:2-alpine
COPY --from=build /app/dist/examer/browser/ /srv/
