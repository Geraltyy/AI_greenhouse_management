<template>
  <div :class="['advisor-page', `theme-${theme}`]" :style="pageStyle">
    <div class="page-mask"></div>

    <button v-if="sidebarCollapsed" class="expand-btn-fixed" @click="sidebarCollapsed = false">
      <el-icon><Expand /></el-icon>
    </button>

    <aside :class="['history-sidebar', { collapsed: sidebarCollapsed }]">
      <div class="sidebar-top">
        <button
          v-if="!sidebarCollapsed"
          class="theme-toggle-btn"
          :title="theme === 'dark' ? '切换到浅色模式' : '切换到深色模式'"
          @click="toggleTheme"
        >
          <span v-if="theme === 'dark'">☀</span>
          <span v-else>☾</span>
        </button>
        <div v-if="!sidebarCollapsed" class="brand-title">
          农业智答
          <span class="brand-subtitle">智能农事顾问</span>
        </div>
        <button class="collapse-btn" @click="sidebarCollapsed = !sidebarCollapsed">
          <el-icon><Fold v-if="!sidebarCollapsed" /><Expand v-else /></el-icon>
        </button>
      </div>

      <div class="sidebar-content">
        <button class="new-chat-btn" :disabled="loading || loadingHistory" @click="newChat">+ 新对话</button>

        <div class="history-list" v-loading="historyLoading">
          <div
            v-for="conv in conversations"
            :key="conv.conversationId"
            :class="['history-item', { active: conv.conversationId === currentConversationId }]"
            @click="selectConversation(conv.conversationId)"
          >
            <div class="history-item-main">
              <div class="history-title">{{ conv.title || defaultTitle }}</div>
              <el-popconfirm
                title="确认删除该对话吗？"
                confirm-button-text="删除"
                cancel-button-text="取消"
                @confirm="deleteConversation(conv)"
              >
                <template #reference>
                  <button
                    class="history-delete"
                    :disabled="loading || loadingHistory || deletingConversationId === conv.conversationId"
                    @click.stop
                  >
                    ×
                  </button>
                </template>
              </el-popconfirm>
            </div>
            <div class="history-time">{{ formatDate(conv.createdAt) }}</div>
          </div>
          <div v-if="!historyLoading && !conversations.length" class="history-empty">暂无历史对话</div>
        </div>

        <div class="sidebar-bottom">
          <button class="secondary-btn" @click="$router.push('/smartag')">返回首页</button>
        </div>
      </div>
    </aside>

    <main class="chat-shell">
      <header v-if="hasStartedConversation" class="chat-header">
        <div class="chat-header-inner">
          <div class="chat-logo icon-only">
            <el-icon><Cpu /></el-icon>
          </div>
          <div class="chat-header-text">
            <div class="chat-title">AI 农事顾问</div>
            <div class="chat-subtitle">{{ currentConversationTitle }}</div>
          </div>
        </div>
      </header>

      <section ref="messagesRef" :class="['chat-body', { centered: !hasStartedConversation }]">
        <template v-if="!hasStartedConversation">
          <div class="hero-panel">
            <h2>你好，{{ displayName }}</h2>
            <p>你可以直接提问大棚环境、作物状态、种植建议、病虫害分析等农业问题。</p>
          </div>
          <div class="composer-card composer-card-start">
            <textarea
              v-model="inputQuestion"
              class="composer-textarea"
              rows="2"
              :placeholder="loading ? '正在思考中...' : '输入你的农业问题...'"
              :disabled="loading || loadingHistory"
              @keydown.enter.exact="handleSendKey"
            />
            <div class="composer-actions">
              <span class="composer-hint">Enter 发送，Shift + Enter 换行</span>
              <button
                :class="['send-btn', { active: inputQuestion.trim() && !loading }]"
                :disabled="loading || loadingHistory || !inputQuestion.trim()"
                @click="handleSend"
              >
                <svg width="16" height="16" viewBox="0 0 16 16" fill="none">
                  <path
                    d="M1 8h14M9 2l6 6-6 6"
                    stroke="currentColor"
                    stroke-width="2"
                    stroke-linecap="round"
                    stroke-linejoin="round"
                  />
                </svg>
              </button>
            </div>
          </div>
        </template>

        <template v-else>
          <div
            v-for="msg in messages"
            :key="msg.id"
            :class="['message-block', msg.role === 'user' ? 'user-block' : 'assistant-block']"
          >
            <div v-if="msg.role === 'user'" class="message user-message">{{ msg.content }}</div>

            <div v-else class="assistant-card">
              <div class="assistant-avatar">
                <el-icon><Cpu /></el-icon>
              </div>
              <div class="assistant-body">
                <div v-if="msg.thinking?.length" class="thinking-panel">
                  <div class="thinking-title">
                    <span class="thinking-dot"></span>
                    <span>{{ msg.status === 'done' ? '处理过程' : '正在分析' }}</span>
                  </div>
                  <div
                    v-for="(line, idx) in msg.thinking"
                    :key="`${msg.id}-thinking-${idx}`"
                    class="thinking-line"
                  >
                    {{ line }}
                  </div>
                </div>

                <div v-if="msg.loading && !msg.content" class="answer-loading">
                  <span></span><span></span><span></span>
                </div>
                <div
                  v-if="msg.content"
                  class="message assistant-message markdown-body"
                  v-html="formatContent(msg.content)"
                ></div>

                <div v-if="msg.sources?.length && msg.status === 'done'" class="sources-panel">
                  <div class="sources-title">参考来源</div>
                  <div class="sources-list">
                    <a
                      v-for="(src, idx) in msg.sources"
                      :key="`${msg.id}-src-${idx}`"
                      :href="src.url"
                      target="_blank"
                      rel="noopener noreferrer"
                      class="source-link"
                    >
                      {{ src.title || src.url }}
                    </a>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </template>
      </section>

      <footer v-if="hasStartedConversation" class="composer-wrap">
        <div class="composer-card">
          <textarea
            v-model="inputQuestion"
            class="composer-textarea"
            :rows="hasStartedConversation ? 3 : 4"
            :placeholder="loading ? '正在思考中...' : '继续输入农业问题...'"
            :disabled="loading || loadingHistory"
            @keydown.enter.exact="handleSendKey"
          />
          <div class="composer-actions">
            <span class="composer-hint">Enter 发送，Shift + Enter 换行</span>
            <button
              :class="['send-btn', { active: inputQuestion.trim() && !loading }]"
              :disabled="loading || loadingHistory || !inputQuestion.trim()"
              @click="handleSend"
            >
              <svg width="16" height="16" viewBox="0 0 16 16" fill="none">
                <path
                  d="M1 8h14M9 2l6 6-6 6"
                  stroke="currentColor"
                  stroke-width="2"
                  stroke-linecap="round"
                  stroke-linejoin="round"
                />
              </svg>
            </button>
          </div>
        </div>
      </footer>
    </main>
  </div>
</template>

<script>
import { Cpu, Expand, Fold } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { marked } from 'marked'
import backgroundImage from '@/assets/img/greenhouse.webp'
import { authFetch } from '@/utils/authFetch'
import { consumeSseStream, createFastRender, decodeAiStreamEvent } from '@/utils/ai/streamReceiver'

marked.setOptions({ breaks: true })

const DEFAULT_TITLE = '新对话'
const EMPTY_REPLY = 'AI 暂未返回有效内容，请稍后重试。'
const ERROR_REPLY = 'AI 服务暂时不可用，请稍后重试。'

export default {
  name: 'AiAdvisor',
  components: { Cpu, Expand, Fold },
  data() {
    return {
      defaultTitle: DEFAULT_TITLE,
      theme: localStorage.getItem('smartag-ai-theme') || 'dark',
      pageStyle: {
        backgroundImage: `linear-gradient(180deg, rgba(4, 17, 11, 0.46), rgba(11, 36, 26, 0.28)), url(${backgroundImage})`
      },
      inputQuestion: '',
      loading: false,
      loadingHistory: false,
      historyLoading: false,
      deletingConversationId: null,
      sidebarCollapsed: false,
      messages: [],
      currentConversationId: null,
      conversations: [],
      userInfo: {}
    }
  },
  computed: {
    displayName() {
      return this.userInfo.userName || this.userInfo.userId || '用户'
    },
    hasStartedConversation() {
      return this.messages.length > 0
    },
    currentConversationTitle() {
      if (!this.currentConversationId) return DEFAULT_TITLE
      return this.conversations.find(item => item.conversationId === this.currentConversationId)?.title || '当前会话'
    }
  },
  mounted() {
    this.loadUserInfo()
    this.loadHistory()
  },
  methods: {
    createId(prefix = 'msg') {
      return `${prefix}-${Date.now()}-${Math.random().toString(16).slice(2, 8)}`
    },
    toggleTheme() {
      this.theme = this.theme === 'dark' ? 'light' : 'dark'
      localStorage.setItem('smartag-ai-theme', this.theme)
    },
    loadUserInfo() {
      try {
        this.userInfo = JSON.parse(localStorage.getItem('userInfo') || '{}')
      } catch (_) {
        this.userInfo = {}
      }
    },
    formatDate(time) {
      if (!time) return ''
      return new Date(time).toLocaleString('zh-CN', { hour12: false })
    },
    formatContent(content) {
      return marked.parse(content || '')
    },
    syncMessages() {
      this.messages = [...this.messages]
    },
    updateAssistantMessage(msg, updater) {
      updater(msg)
      this.syncMessages()
    },
    scrollToBottom(force = false) {
      this.$nextTick(() => {
        const container = this.$refs.messagesRef
        if (!container) return
        container.scrollTo({ top: container.scrollHeight, behavior: force ? 'smooth' : 'auto' })
      })
    },
    buildUserMessage(content) {
      return {
        id: this.createId('user'),
        role: 'user',
        content
      }
    },
    buildAssistantMessage() {
      return {
        id: this.createId('assistant'),
        role: 'assistant',
        content: '',
        thinking: [],
        loading: true,
        status: 'loading',
        sources: []
      }
    },
    appendAnswer(message, chunk) {
      if (!chunk) return
      this.updateAssistantMessage(message, target => {
        target.content += chunk
      })
      this.scrollToBottom()
    },
    appendThinking(message, line) {
      if (!line) return
      this.updateAssistantMessage(message, target => {
        if (!Array.isArray(target.thinking)) target.thinking = []
        if (target.thinking[target.thinking.length - 1] === line) return
        target.thinking.push(line)
      })
      this.scrollToBottom()
    },
    finishAssistantMessage(message, fallbackText = '') {
      this.updateAssistantMessage(message, target => {
        target.loading = false
        target.status = 'done'
        if (!target.content.trim() && fallbackText) {
          target.content = fallbackText
        }
      })
    },
    normalizeHistoryMessage(item) {
      return {
        id: this.createId(item.role === 'user' ? 'user' : 'assistant'),
        role: item.role === 'user' ? 'user' : 'assistant',
        content: item.content || '',
        thinking: [],
        loading: false,
        status: 'done',
        sources: []
      }
    },
    buildOpenAiRequest(question) {
      return {
        model: 'smartag-assistant',
        stream: true,
        conversation_id: this.currentConversationId,
        messages: [
          {
            role: 'user',
            content: question
          }
        ]
      }
    },
    upsertConversation(conversationId, title) {
      if (!conversationId) return
      const index = this.conversations.findIndex(item => item.conversationId === conversationId)
      if (index >= 0) {
        if (title) this.conversations[index].title = title
      } else {
        this.conversations.unshift({
          conversationId,
          title: title || DEFAULT_TITLE,
          createdAt: new Date().toISOString()
        })
      }
      this.conversations = [...this.conversations]
    },
    async loadHistory() {
      this.historyLoading = true
      try {
        const res = await authFetch('/api/ai/conversations')
        if (!res.ok) throw new Error((await res.text()) || '加载历史对话失败')
        this.conversations = await res.json()
      } catch (error) {
        console.error(error)
      } finally {
        this.historyLoading = false
      }
    },
    newChat() {
      if (this.loading) return
      this.currentConversationId = null
      this.messages = []
      this.scrollToBottom()
    },
    async selectConversation(conversationId) {
      if (!conversationId || this.loading || this.loadingHistory) return
      if (conversationId === this.currentConversationId && this.messages.length > 0) return

      this.currentConversationId = conversationId
      this.loadingHistory = true

      try {
        const res = await authFetch(`/api/ai/conversations/${encodeURIComponent(conversationId)}/messages`)
        if (!res.ok) throw new Error((await res.text()) || '加载消息失败')
        const list = await res.json()
        this.messages = Array.isArray(list) && list.length
          ? list.map(this.normalizeHistoryMessage)
          : [this.normalizeHistoryMessage({ role: 'assistant', content: '该会话暂无历史消息。' })]
      } catch (error) {
        console.error('加载历史会话失败:', error)
        this.messages = [this.normalizeHistoryMessage({ role: 'assistant', content: '历史会话加载失败，请稍后重试。' })]
        ElMessage.error('历史会话加载失败')
      } finally {
        this.loadingHistory = false
        this.scrollToBottom(true)
      }
    },
    async deleteConversation(conv) {
      if (!conv?.conversationId || this.loading || this.loadingHistory) return

      this.deletingConversationId = conv.conversationId
      try {
        const res = await authFetch(`/api/ai/deleteConversations/${encodeURIComponent(conv.conversationId)}`, {
          method: 'DELETE'
        })
        if (!res.ok) throw new Error((await res.text()) || '删除失败')
        const ok = await res.json()
        if (!ok) throw new Error('删除请求失败')

        this.conversations = this.conversations.filter(item => item.conversationId !== conv.conversationId)
        if (this.currentConversationId === conv.conversationId) {
          this.newChat()
        }
        ElMessage.success('对话已删除')
      } catch (error) {
        console.error('删除会话失败:', error)
        ElMessage.error('删除失败，请稍后重试')
      } finally {
        this.deletingConversationId = null
      }
    },
    consumeLegacyStreamEvent(event, assistantMsg, enqueueRender) {
      const { type, payload, text, content, phase, conversationId, title, data } = event

      if (type === 'session') {
        const targetConversationId = conversationId
        if (targetConversationId) {
          this.currentConversationId = targetConversationId
          this.upsertConversation(targetConversationId, title || payload?.title)
        }
        return
      }

      if (type === 'title') {
        const targetConversationId = conversationId || this.currentConversationId
        if (targetConversationId) {
          this.upsertConversation(targetConversationId, title || payload?.title)
        }
        return
      }

      if (['tool', 'tool_call', 'tool_progress', 'thinking'].includes(type)) {
        if (content) this.appendThinking(assistantMsg, content)
        return
      }

      if (type === 'phase') {
        const phaseLabels = {
          start: '正在初始化问答流程...',
          retrieve_start: '正在检索相关农业知识...',
          retrieve_done: '知识检索完成，开始组织答案...',
          tool_start: '正在调用分析工具...',
          tool_done: '工具调用完成，准备生成最终回复...',
          final_stream_start: '正在生成最终回答...'
        }
        this.appendThinking(assistantMsg, content || phaseLabels[phase] || `阶段：${phase}`)
        return
      }

      if (['chat_chunk', 'delta', 'answer_chunk'].includes(type)) {
        enqueueRender(content || text)
        if (data?.reasoning) {
          const reasoning = data.reasoning
          const reasoningLines = [
            reasoning.summary,
            Array.isArray(reasoning.toolUsed) && reasoning.toolUsed.length
              ? `已调用工具：${reasoning.toolUsed.join('、')}`
              : '',
            reasoning.toolResultDigest
          ].filter(Boolean)
          reasoningLines.forEach(line => this.appendThinking(assistantMsg, line))
        }
        return
      }

      if (type === 'error') {
        enqueueRender(`\n\n[错误] ${content || payload?.content || ERROR_REPLY}`)
        this.finishAssistantMessage(assistantMsg)
        return
      }

      if (type === 'done') {
        this.finishAssistantMessage(assistantMsg)
        return
      }

      if (content || text) {
        enqueueRender(content || text)
      }
    },
    consumeStreamEvent(eventName, rawData, assistantMsg, enqueueRender) {
      const event = decodeAiStreamEvent(eventName, rawData)
      if (!event) return

      if (event.type === 'chunk') {
        const targetConversationId = event.conversationId || this.currentConversationId
        if (targetConversationId) {
          this.currentConversationId = targetConversationId
          this.upsertConversation(targetConversationId, event.title)
        }

        if (event.reasoning) {
          this.appendThinking(assistantMsg, event.reasoning)
        }

        if (event.content) {
          enqueueRender(event.content)
        }

        if (event.finishReason) {
          this.finishAssistantMessage(assistantMsg)
        }
        return
      }

      if (event.type === 'error') {
        enqueueRender(`\n\n[错误] ${event.content || ERROR_REPLY}`)
        this.finishAssistantMessage(assistantMsg)
        return
      }

      if (event.type === 'done') {
        this.finishAssistantMessage(assistantMsg)
        return
      }

      this.consumeLegacyStreamEvent(event, assistantMsg, enqueueRender)
    },
    async handleSendKey(e) {
      if (e.isComposing) return
      e.preventDefault()
      await this.handleSend()
    },
    async handleSend() {
      if (!this.inputQuestion.trim() || this.loading || this.loadingHistory) return

      const question = this.inputQuestion.trim()
      this.inputQuestion = ''
      this.loading = true

      const userMsg = this.buildUserMessage(question)
      const assistantMsg = this.buildAssistantMessage()
      this.messages.push(userMsg, assistantMsg)
      this.scrollToBottom(true)

      let renderController = null
      try {
        const response = await authFetch('/api/ai/v1/chat/completions', {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify(this.buildOpenAiRequest(question))
        })

        if (!response.ok) {
          throw new Error((await response.text()) || `HTTP ${response.status}`)
        }

        renderController = createFastRender(
          chunk => this.appendAnswer(assistantMsg, chunk),
          () => this.scrollToBottom(),
          { maxChunkSize: 80, minIntervalMs: 6 }
        )

        await consumeSseStream(response, (streamEventName, rawData) => {
          this.consumeStreamEvent(streamEventName, rawData, assistantMsg, renderController.enqueue)
        })

        renderController.flush()
        this.finishAssistantMessage(assistantMsg, EMPTY_REPLY)
        await this.loadHistory()
      } catch (error) {
        console.error('流式请求失败:', error)
        const remain = renderController ? renderController.stop() : ''
        if (remain) this.appendAnswer(assistantMsg, remain)
        this.updateAssistantMessage(assistantMsg, target => {
          target.loading = false
          target.status = 'done'
          if (!target.content.trim()) {
            target.content = ERROR_REPLY
          } else {
            target.content += `\n\n${ERROR_REPLY}`
          }
        })
        ElMessage.error('AI 服务异常')
      } finally {
        this.loading = false
      }
    }
  }
}
</script>

<style scoped>
.advisor-page {
  position: fixed;
  inset: 0;
  display: flex;
  background-position: center;
  background-repeat: no-repeat;
  background-size: cover;
}

.page-mask {
  position: fixed;
  inset: 0;
  backdrop-filter: blur(10px);
}

.expand-btn-fixed,
.collapse-btn,
.theme-toggle-btn,
.new-chat-btn,
.secondary-btn,
.history-delete,
.send-btn {
  border: none;
  outline: none;
  cursor: pointer;
}

.expand-btn-fixed {
  position: fixed;
  top: 14px;
  left: 14px;
  z-index: 60;
  width: 40px;
  height: 40px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.2s, transform 0.15s;
}

.expand-btn-fixed:hover {
  transform: scale(1.08);
}

.history-sidebar {
  position: relative;
  z-index: 1;
  width: 300px;
  padding: 18px 14px;
  display: flex;
  flex-direction: column;
  transition: width 0.3s cubic-bezier(.4,0,.2,1), padding 0.3s cubic-bezier(.4,0,.2,1);
  overflow: hidden;
  flex-shrink: 0;
}

.history-sidebar.collapsed {
  width: 0;
  padding: 0;
}

.history-sidebar.collapsed .sidebar-top {
  visibility: hidden;
  opacity: 0;
}

.sidebar-top {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.sidebar-content {
  min-width: 272px;
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  transition: opacity 0.2s;
}

.history-sidebar.collapsed .sidebar-content {
  opacity: 0;
  pointer-events: none;
}

.collapse-btn {
  width: 40px;
  height: 40px;
  min-width: 40px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.2s;
}

.collapse-btn:hover {
  filter: brightness(1.2);
}

.theme-toggle-btn {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  font-size: 18px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.2s, transform 0.2s;
  flex-shrink: 0;
}

.theme-toggle-btn:hover {
  transform: scale(1.1);
}

.brand-title {
  flex: 1;
  font-weight: 700;
  font-size: 18px;
  white-space: nowrap;
}

.brand-subtitle {
  font-weight: 400;
  font-size: 12px;
  opacity: 0.5;
  margin-left: 8px;
}

.new-chat-btn {
  padding: 12px 18px;
  border-radius: 24px;
  font-size: 14px;
  font-weight: 600;
  white-space: nowrap;
}

.history-list {
  flex: 1;
  overflow-y: auto;
  margin-top: 4px;
  min-height: 0;
}

.history-item {
  padding: 12px;
  border-radius: 14px;
  margin-bottom: 6px;
  cursor: pointer;
  transition: background 0.2s ease, transform 0.15s ease;
}

.history-item:hover {
  transform: translateY(-1px);
}

.history-item-main {
  display: flex;
  gap: 8px;
  align-items: center;
}

.history-title {
  flex: 1;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  font-size: 14px;
}

.history-delete {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: transparent;
  opacity: 0;
  transition: opacity 0.2s;
  font-size: 20px;
}

.history-item:hover .history-delete {
  opacity: 1;
}

.history-time,
.history-empty {
  font-size: 11px;
  opacity: 0.6;
  margin-top: 6px;
}

.history-empty {
  padding: 24px 10px;
  text-align: center;
}

.sidebar-bottom {
  display: grid;
  gap: 8px;
  padding: 14px 12px;
  margin-top: 12px;
  border-radius: 16px;
  backdrop-filter: blur(12px);
  flex-shrink: 0;
}

.secondary-btn {
  height: 40px;
  border-radius: 12px;
  font-size: 14px;
  transition: background 0.2s;
}

.secondary-btn:hover {
  filter: brightness(1.15);
}

.chat-shell {
  position: relative;
  z-index: 1;
  display: flex;
  flex: 1;
  min-width: 0;
  flex-direction: column;
}

.chat-header {
  padding: 22px 28px 16px;
}

.chat-header-inner {
  display: flex;
  align-items: center;
  gap: 14px;
}

.chat-logo {
  width: 48px;
  height: 48px;
  border-radius: 16px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: #f4fff6;
  background: linear-gradient(135deg, #2e9862, #43c37c);
  box-shadow: 0 10px 24px rgba(51, 163, 101, 0.34);
}

.chat-logo.icon-only {
  font-size: 24px;
}

.chat-title {
  font-size: 18px;
  font-weight: 700;
  color: #183324;
}

.chat-subtitle {
  margin-top: 3px;
  font-size: 13px;
  color: #537362;
}

.chat-body {
  flex: 1;
  overflow-y: auto;
  padding: 12px 24px;
  display: flex;
  flex-direction: column;
  gap: 20px;
  transition: all 0.3s ease;
}

.chat-body.centered {
  align-items: center;
  justify-content: center;
  padding-bottom: 100px;
}

.hero-panel {
  width: min(520px, 88%);
  text-align: center;
  background: transparent;
  box-shadow: none;
  backdrop-filter: none;
  border: none;
}

.hero-panel h2 {
  margin: 0;
  font-size: 32px;
  font-weight: 700;
}

.hero-panel p {
  margin: 10px 0 0;
  font-size: 15px;
  line-height: 1.7;
  opacity: 0.75;
}

.composer-wrap {
  position: sticky;
  bottom: 0;
  padding: 12px 24px 24px;
  display: flex;
  justify-content: center;
  flex-shrink: 0;
}

.composer-card {
  width: min(860px, 100%);
  padding: 8px 10px;
  border-radius: 22px;
  transition: background 0.3s, box-shadow 0.3s;
}

.composer-card-start {
  width: min(640px, 92%);
  margin-top: 16px;
}

.composer-textarea {
  width: 100%;
  height: 30px;
  border: none;
  outline: none;
  resize: none;
  background: transparent;
  font-size: 14px;
  line-height: 1.4;
  font-family: inherit;
  padding: 6px 8px;
}

.composer-textarea::placeholder {
  opacity: 0.5;
}

.composer-actions {
  margin-top: 0;
  height: 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.composer-hint {
  font-size: 11px;
  opacity: 0.45;
  padding-left: 8px;
}

.send-btn {
  width: 34px;
  height: 34px;
  border: none;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.2s, transform 0.15s;
  color: rgba(255,255,255,0.5);
}

.send-btn.active {
  color: #fff;
}

.send-btn:hover {
  transform: scale(1.08);
}

.send-btn:disabled {
  opacity: 0.55;
  cursor: not-allowed;
}

.message-block {
  width: min(860px, 100%);
  margin: 0 auto;
}

.user-block {
  display: flex;
  justify-content: flex-end;
}

.message {
  border-radius: 20px;
  padding: 14px 18px;
  line-height: 1.8;
  word-break: break-word;
  font-size: 14px;
}

.user-message {
  max-width: min(70%, 680px);
  border-radius: 20px 20px 4px 20px;
}

.assistant-card {
  display: flex;
  gap: 14px;
  align-items: flex-start;
}

.assistant-avatar {
  flex-shrink: 0;
}

.assistant-body {
  flex: 1;
  min-width: 0;
  display: grid;
  gap: 10px;
}

.thinking-panel {
  border-radius: 18px;
  padding: 14px 16px;
}

.thinking-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  font-size: 13px;
  margin-bottom: 8px;
}

.thinking-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: linear-gradient(135deg, #22c55e, #14b8a6);
  box-shadow: 0 0 0 4px rgba(34, 197, 94, 0.12);
}

.thinking-line {
  font-size: 13px;
  line-height: 1.65;
  padding-left: 16px;
  position: relative;
  opacity: 0.8;
}

.thinking-line::before {
  content: '';
  position: absolute;
  left: 2px;
  top: 10px;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  opacity: 0.4;
}

.sources-panel {
  border-radius: 14px;
  padding: 12px 16px;
}

.sources-title {
  font-size: 12px;
  font-weight: 600;
  margin-bottom: 6px;
  opacity: 0.65;
}

.sources-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.source-link {
  display: inline-block;
  max-width: 240px;
  padding: 5px 10px;
  border-radius: 8px;
  font-size: 12px;
  text-decoration: none;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  transition: filter 0.2s;
}

.source-link:hover {
  filter: brightness(1.15);
}

.assistant-message {
  border-radius: 18px;
  padding: 14px 18px;
  font-size: 14px;
}

.answer-loading {
  width: 70px;
  padding: 14px 16px;
  border-radius: 16px;
  display: inline-flex;
  gap: 5px;
}

.answer-loading span {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  animation: blink 1.1s infinite ease-in-out;
}

.answer-loading span:nth-child(2) {
  animation-delay: 0.15s;
}

.answer-loading span:nth-child(3) {
  animation-delay: 0.3s;
}

.markdown-body :deep(p) {
  margin: 0 0 8px;
}

.markdown-body :deep(p:last-child) {
  margin-bottom: 0;
}

.markdown-body :deep(pre) {
  overflow-x: auto;
  padding: 12px;
  border-radius: 12px;
}

.markdown-body :deep(code) {
  padding: 2px 5px;
  border-radius: 5px;
  font-size: 13px;
}

:deep(*::-webkit-scrollbar) {
  width: 4px;
}

:deep(*::-webkit-scrollbar-track) {
  background: transparent;
}

:deep(*::-webkit-scrollbar-thumb) {
  border-radius: 4px;
}

.theme-dark :deep(*::-webkit-scrollbar-thumb) {
  background: rgba(255,255,255,0.15);
}

.theme-dark :deep(*::-webkit-scrollbar-thumb:hover) {
  background: rgba(255,255,255,0.25);
}

.theme-light :deep(*::-webkit-scrollbar-thumb) {
  background: rgba(0,0,0,0.12);
}

.theme-light :deep(*::-webkit-scrollbar-thumb:hover) {
  background: rgba(0,0,0,0.22);
}

.theme-dark .composer-card,
.theme-dark .assistant-message {
  background: rgba(12, 23, 18, 0.78);
  color: #edf7f0;
}

.theme-dark .chat-title,
.theme-dark .hero-panel h2,
.theme-dark .composer-textarea,
.theme-dark .assistant-message {
  color: #effbf3;
}

.theme-dark .hero-panel p,
.theme-dark .chat-subtitle,
.theme-dark .composer-hint,
.theme-dark .thinking-line {
  color: rgba(226, 242, 232, 0.76);
}

.theme-dark .composer-textarea::placeholder {
  color: rgba(214, 232, 221, 0.52);
}

.theme-dark .thinking-panel {
  background: rgba(255, 255, 255, 0.04);
  border-color: rgba(255, 255, 255, 0.08);
}

.theme-dark .thinking-title {
  color: #e2e8f0;
}

.theme-dark .thinking-line::before {
  background: #64748b;
}

.theme-dark .user-message {
  background: #414158;
  color: #e2e8f0;
}

.theme-dark .assistant-message {
  background: transparent;
  color: #e2e8f0;
}

.theme-dark .answer-loading {
  background: rgba(30,41,59,0.5);
}

.theme-dark .answer-loading span {
  background: #94a3b8;
}

.theme-dark .sources-panel {
  background: rgba(30,41,59,0.6);
  border: 1px solid rgba(255,255,255,0.08);
}

.theme-dark .sources-title {
  color: #94a3b8;
}

.theme-dark .source-link {
  background: rgba(59,130,246,0.15);
  color: #60a5fa;
}

.theme-dark .assistant-message :deep(code) {
  background: rgba(189, 245, 209, 0.1);
  color: #a6f0c1;
}

@keyframes rise-in {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes fade-up {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@keyframes blink {
  0%, 80%, 100% {
    opacity: 0.25;
    transform: translateY(0);
  }
  40% {
    opacity: 1;
    transform: translateY(-2px);
  }
}

@media (max-width: 960px) {
  .history-sidebar:not(.collapsed) {
    position: fixed;
    left: 0;
    top: 0;
    bottom: 0;
    z-index: 50;
  }

  .chat-header,
  .chat-body,
  .composer-wrap {
    padding-left: 16px;
    padding-right: 16px;
  }

  .hero-panel {
    width: min(520px, 88%);
    text-align: center;
  }

  .message,
  .assistant-card {
    max-width: 100%;
  }
}

.theme-dark .page-mask {
  background: rgba(3, 10, 20, 0.55);
}

.theme-dark .history-sidebar {
  background: transparent;
  color: #fff;
}

.theme-dark .collapse-btn,
.theme-dark .expand-btn-fixed {
  background: rgba(255,255,255,0.08);
  color: #fff;
}

.theme-dark .new-chat-btn {
  background: linear-gradient(135deg, #3b82f6, #8b5cf6);
  color: #fff;
  box-shadow: 0 4px 14px rgba(59,130,246,0.2);
}

.theme-dark .composer-card {
  background: rgba(64,64,69,0.88);
  backdrop-filter: blur(16px);
  box-shadow: 0 8px 32px rgba(0,0,0,0.25);
  border: 1px solid rgba(255,255,255,0.06);
}

.theme-dark .composer-textarea {
  color: #e2e8f0;
}

.theme-dark .composer-hint {
  color: #64748b;
}

.theme-dark .send-btn {
  background: #52525b;
}

.theme-dark .send-btn.active {
  background: #4d6bfe;
}

.theme-dark .markdown-body :deep(pre) {
  background: #0f172a;
  color: #e2e8f0;
}

.theme-dark .history-item {
  background: rgba(255,255,255,0.04);
}

.theme-dark .history-item:hover,
.theme-dark .history-item.active {
  background: rgba(96,165,250,0.18);
}

.theme-dark .history-delete {
  color: #fca5a5;
}

.theme-dark .secondary-btn {
  background: rgba(255,255,255,0.06);
  color: #e2e8f0;
}

.theme-dark .sidebar-bottom {
  background: rgba(255,255,255,0.04);
  border: 1px solid rgba(255,255,255,0.06);
}

.theme-dark .theme-toggle-btn {
  background: rgba(255,255,255,0.1);
}

.theme-light .page-mask {
  background: rgba(220,225,235,0.3);
  backdrop-filter: blur(16px);
}

.theme-light .history-sidebar {
  background: rgba(255,255,255,0.45);
  backdrop-filter: blur(20px);
  color: #1e293b;
  border-right: 1px solid rgba(0,0,0,0.06);
}

.theme-light .collapse-btn,
.theme-light .expand-btn-fixed {
  background: rgba(0,0,0,0.05);
  color: #475569;
}

.theme-light .new-chat-btn {
  background: linear-gradient(135deg, #3b82f6, #6366f1);
  color: #fff;
  box-shadow: 0 4px 14px rgba(59,130,246,0.25);
}

.theme-light .history-item {
  background: rgba(255,255,255,0.5);
  border: 1px solid rgba(0,0,0,0.04);
}

.theme-light .history-item:hover,
.theme-light .history-item.active {
  background: rgba(59,130,246,0.1);
  border-color: rgba(59,130,246,0.2);
}

.theme-light .history-delete {
  color: #ef4444;
}

.theme-light .sidebar-bottom {
  background: rgba(255,255,255,0.55);
  border: 1px solid rgba(0,0,0,0.06);
}

.theme-light .secondary-btn {
  background: rgba(0,0,0,0.04);
  color: #334155;
}

.theme-light .theme-toggle-btn {
  background: rgba(0,0,0,0.05);
}

.theme-light .user-message {
  background: linear-gradient(135deg, #3b82f6, #6366f1);
  color: #fff;
  box-shadow: 0 4px 16px rgba(59,130,246,0.2);
}

.theme-light .thinking-panel {
  background: rgba(255,255,255,0.7);
  border: 1px solid rgba(0,0,0,0.06);
  box-shadow: 0 2px 12px rgba(0,0,0,0.04);
}

.theme-light .thinking-title {
  color: #0f172a;
}

.theme-light .thinking-line {
  color: #475569;
}

.theme-light .thinking-line::before {
  background: #94a3b8;
}

.theme-light .assistant-message {
  background: transparent;
  color: #1e293b;
}

.theme-light .answer-loading {
  background: rgba(241,245,249,0.8);
}

.theme-light .answer-loading span {
  background: #64748b;
}

.theme-light .sources-panel {
  background: rgba(255,255,255,0.65);
  border: 1px solid rgba(0,0,0,0.06);
}

.theme-light .sources-title {
  color: #64748b;
}

.theme-light .source-link {
  background: rgba(59,130,246,0.08);
  color: #2563eb;
}

.theme-light .composer-card {
  background: rgba(255,255,255,0.75);
  backdrop-filter: blur(16px);
  box-shadow: 0 8px 32px rgba(0,0,0,0.08);
  border: 1px solid rgba(0,0,0,0.06);
}

.theme-light .composer-textarea {
  color: #1e293b;
}

.theme-light .send-btn {
  background: rgba(0,0,0,0.06);
  color: #94a3b8;
}

.theme-light .send-btn.active {
  background: #4d6bfe;
  color: #fff;
  box-shadow: 0 2px 10px rgba(77,107,254,0.3);
}

.theme-light .markdown-body :deep(pre) {
  background: #1e293b;
  color: #e2e8f0;
  border-radius: 12px;
}

.theme-light .markdown-body :deep(code) {
  background: rgba(0,0,0,0.05);
}
</style>
