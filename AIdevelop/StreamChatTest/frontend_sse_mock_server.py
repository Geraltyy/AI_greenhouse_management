import argparse
import json
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer


def parse_args():
    parser = argparse.ArgumentParser()
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=18081)
    parser.add_argument("--path", default="/api/ai/v1/chat/completions")
    parser.add_argument("--chunk-delay", type=float, default=0.15)
    return parser.parse_args()


def extract_prompt(body):
    messages = body.get("messages") or []
    for item in reversed(messages):
        if str(item.get("role") or "").lower() != "user":
            continue
        content = item.get("content")
        if isinstance(content, str) and content.strip():
            return content.strip()
        if isinstance(content, list):
            texts = []
            for part in content:
                if isinstance(part, dict):
                    text = str(part.get("text") or "").strip()
                    if text:
                        texts.append(text)
            if texts:
                return "\n".join(texts)
    return str(body.get("message") or "Please give me a greenhouse suggestion").strip()


class SseHandler(BaseHTTPRequestHandler):
    server_version = "OpenAIChunkMock/1.0"

    def do_OPTIONS(self):
        self.send_response(204)
        self.send_header("Access-Control-Allow-Origin", "*")
        self.send_header("Access-Control-Allow-Headers", "Content-Type, token, Authorization")
        self.send_header("Access-Control-Allow-Methods", "POST, OPTIONS")
        self.end_headers()

    def do_POST(self):
        if self.path != self.server.stream_path:
            self.send_error(404, "Not Found")
            return

        length = int(self.headers.get("Content-Length", "0"))
        raw_body = self.rfile.read(length).decode("utf-8", errors="replace") if length > 0 else "{}"
        try:
            body = json.loads(raw_body)
        except Exception:
            body = {}

        prompt = extract_prompt(body)
        conv_id = str(body.get("conversation_id") or body.get("conversationId") or f"mock-{int(time.time())}")
        completion_id = f"chatcmpl-mock-{int(time.time())}"
        model = str(body.get("model") or "smartag-assistant")

        self.send_response(200)
        self.send_header("Content-Type", "text/event-stream; charset=utf-8")
        self.send_header("Cache-Control", "no-cache")
        self.send_header("Connection", "keep-alive")
        self.send_header("Access-Control-Allow-Origin", "*")
        self.end_headers()

        def send_data(payload):
            if isinstance(payload, str):
                packet = f"data: {payload}\n\n".encode("utf-8")
                printable = payload
            else:
                text = json.dumps(payload, ensure_ascii=False)
                packet = f"data: {text}\n\n".encode("utf-8")
                printable = text
            self.wfile.write(packet)
            self.wfile.flush()
            print(f"[OUT] {printable}")

        def chunk(delta=None, finish_reason=None, title=None):
            return {
                "id": completion_id,
                "object": "chat.completion.chunk",
                "created": int(time.time()),
                "model": model,
                "conversation_id": conv_id,
                "title": title,
                "choices": [
                    {
                        "index": 0,
                        "delta": delta or {},
                        "finish_reason": finish_reason
                    }
                ]
            }

        text = f"You asked: {prompt}. This is a mock OpenAI-style streaming response for frontend integration."
        chunks = [text[i:i + 10] for i in range(0, len(text), 10)]

        try:
            send_data(chunk(delta={"role": "assistant"}, title="Mock Conversation"))
            time.sleep(self.server.chunk_delay)
            send_data(chunk(delta={"reasoning": "Starting analysis..."}))
            time.sleep(self.server.chunk_delay)
            send_data(chunk(delta={"reasoning": "Calling greenhouse tools..."}))
            time.sleep(self.server.chunk_delay)
            send_data(chunk(delta={"reasoning": "Preparing final response..."}))
            time.sleep(self.server.chunk_delay)
            for piece in chunks:
                send_data(chunk(delta={"content": piece}))
                time.sleep(self.server.chunk_delay)
            send_data(chunk(delta={}, finish_reason="stop"))
            send_data("[DONE]")
        except (BrokenPipeError, ConnectionResetError):
            print("[INFO] client disconnected")

    def log_message(self, format, *args):
        return


def main():
    args = parse_args()
    httpd = ThreadingHTTPServer((args.host, args.port), SseHandler)
    httpd.stream_path = args.path
    httpd.chunk_delay = args.chunk_delay
    print(f"Mock SSE server: http://{args.host}:{args.port}{args.path}")
    print("Point the frontend AI request URL to this address for local stream testing.")
    httpd.serve_forever()


if __name__ == "__main__":
    main()
