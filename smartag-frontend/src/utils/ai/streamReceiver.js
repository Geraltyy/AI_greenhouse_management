export const parseSseBlock = (block) => {
  if (!block) return null

  const lines = block.split('\n')
  let eventName = 'message'
  const dataLines = []

  for (const rawLine of lines) {
    const line = rawLine.replace(/\r$/, '')
    if (!line || line.startsWith(':')) continue

    if (line.startsWith('event:')) {
      eventName = line.slice(6).trim() || 'message'
      continue
    }

    if (line.startsWith('data:')) {
      dataLines.push(line.slice(5).replace(/^\s/, ''))
    }
  }

  if (!dataLines.length) return null

  return {
    eventName,
    rawData: dataLines.join('\n')
  }
}

const normalizeLegacyEvent = (eventName, text, payload) => {
  const normalizedPayload = payload?.data ?? payload
  const eventType = normalizedPayload?.type || eventName || 'message'
  const nestedData = normalizedPayload?.data
  const normalizedContent =
    normalizedPayload?.content ??
    normalizedPayload?.message ??
    normalizedPayload?.delta ??
    nestedData?.content ??
    nestedData?.message ??
    nestedData?.delta ??
    text
  const normalizedPhase =
    normalizedPayload?.phase ??
    nestedData?.phase ??
    ''
  const normalizedConversationId =
    normalizedPayload?.conversationId ??
    nestedData?.conversationId ??
    null
  const normalizedTitle =
    normalizedPayload?.title ??
    nestedData?.title ??
    ''

  return {
    type: eventType,
    payload: normalizedPayload,
    text,
    eventName,
    content: normalizedContent,
    phase: normalizedPhase,
    conversationId: normalizedConversationId,
    title: normalizedTitle,
    code: normalizedPayload?.code ?? nestedData?.code ?? '',
    data: nestedData ?? null,
    reasoning: normalizedPayload?.reasoning ?? nestedData?.reasoning ?? ''
  }
}

export const decodeAiStreamEvent = (eventName, rawData) => {
  if (rawData == null) return null

  const rawText = String(rawData)
  const text = rawText.trim()
  if (!text) return null

  if (text === '[DONE]') {
    return { type: 'done', payload: null, text: '', eventName }
  }

  let payload = null
  try {
    payload = JSON.parse(text)
  } catch (_) {
    payload = null
  }

  if (payload?.object === 'chat.completion.chunk') {
    const choice = payload?.choices?.[0] || {}
    const delta = choice?.delta || {}

    return {
      type: 'chunk',
      payload,
      text,
      eventName,
      content: delta?.content || '',
      reasoning: delta?.reasoning || '',
      role: delta?.role || '',
      finishReason: choice?.finish_reason || null,
      conversationId: payload?.conversation_id || payload?.conversationId || null,
      title: payload?.title || '',
      data: payload
    }
  }

  if (payload?.error) {
    return {
      type: 'error',
      payload,
      text,
      eventName,
      content: payload.error?.message || '',
      conversationId: payload?.conversation_id || payload?.conversationId || null,
      code: payload.error?.code || '',
      errorType: payload.error?.type || ''
    }
  }

  return normalizeLegacyEvent(eventName, text, payload)
}

export const createFastRender = (appendText, scrollToBottom, options = {}) => {
  const maxChunkSize = options.maxChunkSize ?? 80
  let pending = ''
  let rafId = null

  const flushPending = () => {
    if (!pending) return
    appendText(pending)
    scrollToBottom()
    pending = ''
    rafId = null
  }

  const schedule = () => {
    const runner = typeof requestAnimationFrame === 'function'
      ? requestAnimationFrame
      : (cb) => setTimeout(cb, options.minIntervalMs ?? 8)

    rafId = runner(() => {
      while (pending.length > maxChunkSize) {
        appendText(pending.slice(0, maxChunkSize))
        pending = pending.slice(maxChunkSize)
        scrollToBottom()
      }
      flushPending()
    })
  }

  const enqueue = (text) => {
    if (!text) return
    pending += text
    if (rafId != null) return
    schedule()
  }

  const stop = () => {
    if (rafId != null && typeof cancelAnimationFrame === 'function') {
      cancelAnimationFrame(rafId)
    } else if (rafId != null) {
      clearTimeout(rafId)
    }

    const remain = pending
    pending = ''
    rafId = null
    return remain
  }

  return {
    enqueue,
    flush: flushPending,
    stop
  }
}

export const consumeSseStream = async (response, onEvent) => {
  if (!response?.body) throw new Error('无响应流')

  const reader = response.body.getReader()
  const decoder = new TextDecoder()
  let buffer = ''

  try {
    while (true) {
      const { value, done } = await reader.read()

      if (value) {
        buffer += decoder.decode(value, { stream: true }).replace(/\r\n/g, '\n').replace(/\r/g, '\n')
      }

      let separatorIndex = buffer.indexOf('\n\n')
      while (separatorIndex !== -1) {
        const block = buffer.slice(0, separatorIndex)
        buffer = buffer.slice(separatorIndex + 2)

        if (block.trim()) {
          const parsed = parseSseBlock(block)
          if (parsed) onEvent(parsed.eventName, parsed.rawData)
        }

        separatorIndex = buffer.indexOf('\n\n')
      }

      if (done) {
        const tail = buffer.trim()
        if (tail) {
          const parsed = parseSseBlock(tail)
          if (parsed) onEvent(parsed.eventName, parsed.rawData)
        }
        break
      }
    }
  } finally {
    reader.releaseLock()
  }
}
