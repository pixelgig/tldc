import {pagesFetch} from './pages-entry.js';

// Pages serves HTML at clean URLs. Resolve those internally so browser URLs
// and the admin app's relative asset paths stay intact.
export default {
  fetch(request, env) {
    const assets = {
      fetch(assetRequest) {
        const url = new URL(assetRequest.url);
        if (url.pathname === '/customer.html') url.pathname = '/customer';
        if (url.pathname === '/track.html') url.pathname = '/track';
        if (url.pathname === '/index.html') url.pathname = '/';
        return env.ASSETS.fetch(new Request(url, assetRequest));
      }
    };
    return pagesFetch(request, env, assets);
  }
};
