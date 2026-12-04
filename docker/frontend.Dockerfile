# Stage 1: Compile React + TypeScript + Vite static bundle
FROM node:20-alpine AS builder
WORKDIR /app

COPY hcm-frontend/package*.json ./
RUN npm ci

COPY hcm-frontend/ ./
ARG VITE_API_BASE_URL=/api/v1
ENV VITE_API_BASE_URL=${VITE_API_BASE_URL}
RUN npx tsc -b && npx vite build

# Stage 2: Serve static assets & reverse-proxy /api to Spring Boot via Nginx
FROM nginx:1.27-alpine AS runtime
RUN rm -rf /usr/share/nginx/html/*
COPY docker/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /app/dist /usr/share/nginx/html

EXPOSE 80

HEALTHCHECK --interval=30s --timeout=5s --retries=3 \
  CMD wget -qO- http://localhost/health || exit 1

CMD ["nginx", "-g", "daemon off;"]
