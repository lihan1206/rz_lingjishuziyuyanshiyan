const http = require('http');
const fs = require('fs');
const path = require('path');
const url = require('url');

const PORT = 3000;
const ROOT = __dirname;
const BACKEND = { hostname: 'backend', port: 8080 };

const mimeTypes = {
    '.html': 'text/html; charset=utf-8',
    '.css': 'text/css; charset=utf-8',
    '.js': 'application/javascript; charset=utf-8',
    '.png': 'image/png',
    '.jpg': 'image/jpeg',
    '.jpeg': 'image/jpeg',
    '.svg': 'image/svg+xml',
    '.ico': 'image/x-icon',
    '.wav': 'audio/wav',
    '.json': 'application/json; charset=utf-8',
};

function sendFile(res, filePath) {
    fs.readFile(filePath, (err, data) => {
        if (err) {
            res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
            res.end('文件不存在');
            return;
        }
        const ext = path.extname(filePath).toLowerCase();
        res.writeHead(200, { 'Content-Type': mimeTypes[ext] || 'application/octet-stream' });
        res.end(data);
    });
}

function proxy(req, res) {
    const target = req.url;
    const proxyReq = http.request({
        hostname: BACKEND.hostname,
        port: BACKEND.port,
        path: target,
        method: req.method,
        headers: {
            ...req.headers,
            host: `${BACKEND.hostname}:${BACKEND.port}`,
        },
    }, (proxyRes) => {
        res.writeHead(proxyRes.statusCode || 500, proxyRes.headers);
        proxyRes.pipe(res, { end: true });
    });

    proxyReq.on('error', () => {
        res.writeHead(502, { 'Content-Type': 'application/json; charset=utf-8' });
        res.end(JSON.stringify({ message: '后端服务暂时不可用' }));
    });

    req.pipe(proxyReq, { end: true });
}

const server = http.createServer((req, res) => {
    const parsed = url.parse(req.url);
    if (parsed.pathname.startsWith('/api/') || parsed.pathname.startsWith('/files/')) {
        proxy(req, res);
        return;
    }
    const filePath = parsed.pathname === '/' ? path.join(ROOT, 'index.html') : path.join(ROOT, parsed.pathname);
    if (!filePath.startsWith(ROOT)) {
        res.writeHead(403, { 'Content-Type': 'text/plain; charset=utf-8' });
        res.end('禁止访问');
        return;
    }
    fs.stat(filePath, (err, stats) => {
        if (!err && stats.isFile()) {
            sendFile(res, filePath);
            return;
        }
        sendFile(res, path.join(ROOT, 'index.html'));
    });
});

server.listen(PORT, '0.0.0.0', () => {
    console.log(`前端服务已启动: http://localhost:${PORT}`);
});
