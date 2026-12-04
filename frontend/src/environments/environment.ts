/**
 * Production build: the API is reached through a same-origin /api path, which
 * nginx proxies to the api container. That keeps the browser free of CORS and
 * means the image needs no rebuild to change hosts.
 */
export const environment = {
  production: true,
  apiUrl: '/api',
};
