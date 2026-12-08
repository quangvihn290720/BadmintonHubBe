# Build Angular SPA rồi phục vụ bằng Nginx (non-root image).
FROM node:22-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npx ng build --configuration production

FROM nginx:1.29-alpine
RUN rm -f /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/ /tmp/dist/
RUN set -e; src=$(dirname "$(find /tmp/dist -name index.html | head -1)"); \
    mkdir -p /usr/share/nginx/html && cp -r "$src"/. /usr/share/nginx/html/ && rm -rf /tmp/dist && rm -f /usr/share/nginx/html/env.js
EXPOSE 3000 8080
