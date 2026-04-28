import argparse
import json
import ssl
import sys
from urllib import request


HARDCODED_USER_ID = "12345671111"
HARDCODED_PASSWORD = "123"
HARDCODED_MESSAGE = "How is greenhouse number one doing?"


def parse_args():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base-url", default="http://127.0.0.1:8080")
    parser.add_argument("--token", default=None)
    parser.add_argument("--conversation-id", default=None)
    parser.add_argument("--chat-path", default="/api/ai/v1/chat/completions")
    parser.add_argument("--login-path", default="/api/user/login")
    parser.add_argument("--mode", choices=["frontend", "raw"], default="frontend")
    parser.add_argument("--insecure", action="store_true")
    return parser.parse_args()


def build_context(insecure):
    if not insecure:
        return None
    context = ssl.create_default_context()
    context.check_hostname = False
    context.verify_mode = ssl.CERT_NONE
    return context


def call_json(base_url, path, payload, context):
    body = json.dumps(payload).encode("utf-8")
    req = request.Request(
        url=f"{base_url}{path}",
        data=body,
        headers={"Content-Type": "application/json"},
        method="POST"
    )
    with request.urlopen(req, context=context) as resp:
        text = resp.read().decode("utf-8", errors="replace")
    return json.loads(text)


def login(base_url, login_path, user_id, password, context):
    result = call_json(
        base_url,
        login_path,
        {"userId": user_id, "password": password},
        context
    )
    if result.get("code") != 1:
        raise RuntimeError(f"login failed: {result}")
    token = ((result.get("data") or {}).get("token") or "").strip()
    if not token:
        raise RuntimeError(f"login succeeded but token missing: {result}")
    return token


def parse_sse_block(block):
    if not block:
        return None
    event_name = "message"
    data_lines = []
    for line in block.split("\n"):
        line = line.rstrip("\r")
        if not line or line.startswith(":"):
            continue
        if line.startswith("event:"):
            event_name = line[6:].strip() or "message"
        elif line.startswith("data:"):
            data_lines.append(line[5:].lstrip())
    if not data_lines:
        return None
    return event_name, "\n".join(data_lines)


def decode_ai_stream_event(event_name, raw_data):
    text = str(raw_data or "").strip()
    if not text:
        return None
    if text == "[DONE]":
        return {"type": "done", "text": text}

    payload = None
    try:
        payload = json.loads(text)
    except Exception:
        payload = None

    if payload and payload.get("object") == "chat.completion.chunk":
        choice = (payload.get("choices") or [{}])[0]
        delta = choice.get("delta") or {}
        return {
            "type": "chunk",
            "payload": payload,
            "conversation_id": payload.get("conversation_id"),
            "title": payload.get("title"),
            "content": delta.get("content") or "",
            "reasoning": delta.get("reasoning") or "",
            "finish_reason": choice.get("finish_reason")
        }

    if payload and payload.get("error"):
        return {
            "type": "error",
            "payload": payload,
            "content": ((payload.get("error") or {}).get("message") or "")
        }

    event_type = (payload or {}).get("type") or event_name or "message"
    return {"type": event_type, "payload": payload, "text": text}


def consume_as_frontend(event_name, raw_data, state):
    event = decode_ai_stream_event(event_name, raw_data)
    if not event:
        return

    if event["type"] == "chunk":
        conversation_id = event.get("conversation_id")
        if conversation_id:
            state["conversation_id"] = conversation_id
        if event.get("title"):
            print(f"[title] {event['title']}")
        if event.get("reasoning"):
            print(f"[thinking] {event['reasoning']}")
        if event.get("content"):
            state["answer"] += event["content"]
            sys.stdout.write(event["content"])
            sys.stdout.flush()
        if event.get("finish_reason"):
            print(f"\n[finish] {event['finish_reason']}")
        return

    if event["type"] == "error":
        msg = event.get("content") or "stream error"
        state["answer"] += f"\n\n[Error] {msg}"
        print(f"\n[error] {msg}")
        return

    if event["type"] == "done":
        print("\n[done]")
        return

    print(f"[legacy] {event}")


def print_raw_block(event_name, raw_data):
    print("\n" + "=" * 60)
    print("EVENT:", event_name)
    print("DATA :", raw_data)
    try:
        obj = json.loads(raw_data)
        print("JSON :")
        print(json.dumps(obj, ensure_ascii=False, indent=2))
    except Exception:
        pass
    print("=" * 60)


def stream_chat(base_url, chat_path, token, message, conversation_id, context, mode):
    payload = {
        "model": "smartag-assistant",
        "stream": True,
        "conversation_id": conversation_id,
        "messages": [
            {
                "role": "user",
                "content": message
            }
        ]
    }

    req = request.Request(
        url=f"{base_url}{chat_path}",
        data=json.dumps(payload).encode("utf-8"),
        headers={
            "Content-Type": "application/json",
            "Accept": "text/event-stream",
            "Cache-Control": "no-cache",
            "Pragma": "no-cache",
            "User-Agent": "Mozilla/5.0",
            "token": token
        },
        method="POST"
    )

    with request.urlopen(req, context=context, timeout=600) as resp:
        print(f"HTTP: {resp.status} {resp.reason}")
        print(f"Content-Type: {resp.headers.get('Content-Type')}")
        print("-" * 60)
        buffer = ""
        state = {"conversation_id": conversation_id, "answer": ""}
        while True:
            chunk = resp.read(128)
            if not chunk:
                break
            decoded = chunk.decode("utf-8", errors="replace")
            if mode == "raw":
                sys.stdout.write(decoded)
                sys.stdout.flush()
            buffer += decoded.replace("\r\n", "\n").replace("\r", "\n")
            while "\n\n" in buffer:
                block, buffer = buffer.split("\n\n", 1)
                parsed = parse_sse_block(block)
                if not parsed:
                    continue
                event_name, raw_data = parsed
                if mode == "raw":
                    print_raw_block(event_name, raw_data)
                else:
                    consume_as_frontend(event_name, raw_data, state)

        if buffer.strip():
            print("\n" + "=" * 60)
            print("TAIL")
            print(buffer)
            print("=" * 60)

        if mode == "frontend":
            print("\n" + "-" * 60)
            print(f"conversation_id: {state['conversation_id']}")
            print(f"answer_length: {len(state['answer'])}")
            print("-" * 60)


def main():
    args = parse_args()
    context = build_context(args.insecure)
    token = (args.token or "").strip()

    if not token:
        if not HARDCODED_USER_ID or not HARDCODED_PASSWORD:
            raise RuntimeError("token missing and hardcoded credentials are empty")
        print("logging in with hardcoded credentials...")
        token = login(args.base_url, args.login_path, HARDCODED_USER_ID, HARDCODED_PASSWORD, context)
        print("login successful, token acquired")

    message = HARDCODED_MESSAGE
    print(f"sending message: {message}")
    print(f"requesting: {args.chat_path}, mode: {args.mode}")

    stream_chat(
        args.base_url,
        args.chat_path,
        token,
        message,
        args.conversation_id,
        context,
        args.mode
    )


if __name__ == "__main__":
    main()
