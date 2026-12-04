# syntax=docker/dockerfile:1

# ---------------------------------------------------------------- build stage
FROM node:22-alpine AS build
WORKDIR /build

# Install from the lockfile first, so dependencies are cached independently of
# the source.
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci

COPY . .
RUN npm run build

# -------------------------------------------------------------- runtime stage
FROM nginx:1.27-alpine AS runtime

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /build/dist/frontend/browser /usr/share/nginx/html

# Run unprivileged: listen on 8080 (no privileged port needed) and move every
# path nginx writes to somewhere the nginx user owns. Matching the `pid`
# directive itself rather than a hardcoded path, because the location differs
# between base images.
RUN sed -i -E 's|^pid\s+.*|pid /tmp/nginx.pid;|' /etc/nginx/nginx.conf \
    && sed -i -E '/^user\s+/d' /etc/nginx/nginx.conf \
    && chown -R nginx:nginx /usr/share/nginx/html /var/cache/nginx /etc/nginx/conf.d \
    && grep -q 'pid /tmp/nginx.pid;' /etc/nginx/nginx.conf

USER nginx
EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=3s --start-period=10s --retries=3 \
    CMD wget -qO- http://127.0.0.1:8080/index.html > /dev/null || exit 1

CMD ["nginx", "-g", "daemon off;"]
