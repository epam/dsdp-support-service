"""Minimal Keycloak stand-in for local runs: issues a token and lists the members of any role."""
import json
from http.server import BaseHTTPRequestHandler, HTTPServer

MEMBERS = [
    {"id": "11111111-1111-1111-1111-111111111111", "username": "kate", "enabled": True,
     "attributes": {"fullName": ["Kate Admin"]}},
    {"id": "22222222-2222-2222-2222-222222222222", "username": "john", "enabled": True,
     "attributes": {"fullName": ["John Admin"]}},
]


class Handler(BaseHTTPRequestHandler):
    def _reply(self, body):
        data = json.dumps(body).encode()
        self.send_response(200)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def do_POST(self):
        self.rfile.read(int(self.headers.get("Content-Length", 0)))
        self._reply({"access_token": "local-token", "token_type": "Bearer", "expires_in": 3600})

    def do_GET(self):
        self._reply(MEMBERS if "/roles/" in self.path else [])


HTTPServer(("0.0.0.0", 8080), Handler).serve_forever()
