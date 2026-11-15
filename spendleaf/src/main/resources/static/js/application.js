// Leave empty fields out of the query string of a GET request that htmx sends,
// so a search asks for /expenses?q=hotel instead of /expenses?q=hotel&category=&status=&from=&to=
document.addEventListener('htmx:config:request', (event) => {
    const request = event.detail.ctx.request;
    if (request.method !== 'GET' || !(request.body instanceof FormData)) {
        return;
    }
    for (const [name, value] of [...request.body]) {
        if (value === '') {
            request.body.delete(name);
        }
    }
});
