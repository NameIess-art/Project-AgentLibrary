<template>
  <div class="agent-page">
    <section class="chat-panel">
      <header class="chat-header">
        <div>
          <h2>智能助手</h2>
          <p>通过对话完成图书查询、新增、修改和删除。</p>
        </div>
        <el-button :icon="Refresh" @click="resetSession">新会话</el-button>
      </header>

      <div ref="messageListRef" class="message-list" aria-live="polite">
        <div
          v-for="message in messages"
          :key="message.id"
          class="message-row"
          :class="message.role"
        >
          <div class="message-bubble">
            <div class="message-role">{{ message.role === 'user' ? '我' : '助手' }}</div>
            <div class="message-text">{{ message.content }}</div>
          </div>
        </div>
      </div>

      <footer class="composer">
        <el-input
          v-model="input"
          type="textarea"
          :rows="3"
          resize="none"
          placeholder="例如：查询 Java；新增图书 书名: Java 入门 条码: BK001 作者: 张三；修改 bkId: 1 价格: 59.9"
          @keydown.enter.exact.prevent="sendMessage"
        />
        <el-button type="primary" :loading="sending" :disabled="!input.trim()" @click="sendMessage">
          发送
        </el-button>
      </footer>
    </section>

    <aside class="side-panel">
      <el-card shadow="never">
        <template #header>
          <span>可执行示例</span>
        </template>
        <button
          v-for="example in examples"
          :key="example"
          class="example-button"
          type="button"
          @click="useExample(example)"
        >
          {{ example }}
        </button>
      </el-card>

      <el-card shadow="never">
        <template #header>
          <span>当前能力</span>
        </template>
        <ul class="capability-list">
          <li>查询默认返回前 10 条图书摘要</li>
          <li>新增缺少书名或条码时会追问</li>
          <li>修改会先读取原图书，只覆盖明确字段</li>
          <li>删除需要二次确认</li>
        </ul>
      </el-card>
    </aside>
  </div>
</template>

<script setup>
import { nextTick, onMounted, ref } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'

const sessionKey = 'library-agent-session-id'
const messagesKey = 'library-agent-messages'
const messageListRef = ref(null)
const input = ref('')
const sending = ref(false)
const sessionId = ref('')
const messages = ref([])

const examples = [
  '查询 Java',
  '新增图书 书名: Java 入门 条码: BK001 作者: 张三 出版社: 机械工业出版社 价格: 59.9 数量: 1',
  '修改 bkId: 1 价格: 49.9',
  '删除 bkId: 1'
]

const createSessionId = () => {
  if (window.crypto && window.crypto.randomUUID) {
    return window.crypto.randomUUID()
  }
  return `agent-${Date.now()}-${Math.random().toString(16).slice(2)}`
}

const scrollToBottom = async () => {
  await nextTick()
  if (messageListRef.value) {
    messageListRef.value.scrollTop = messageListRef.value.scrollHeight
  }
}

const persistMessages = () => {
  localStorage.setItem(messagesKey, JSON.stringify(messages.value))
}

const appendMessage = (role, content) => {
  messages.value.push({ id: `${Date.now()}-${messages.value.length}`, role, content })
  persistMessages()
  scrollToBottom()
}

const sendMessage = async () => {
  const content = input.value.trim()
  if (!content || sending.value) return

  input.value = ''
  appendMessage('user', content)
  sending.value = true

  try {
    const res = await axios.post('http://localhost:8080/agent/chat', {
      sessionId: sessionId.value,
      message: content
    })
    if (res.data.sessionId && res.data.sessionId !== sessionId.value) {
      sessionId.value = res.data.sessionId
      localStorage.setItem(sessionKey, sessionId.value)
    }
    appendMessage('assistant', res.data.answer || '已处理。')
  } catch (error) {
    ElMessage.error('智能助手暂时不可用，请确认后端服务已启动')
    appendMessage('assistant', '请求失败，请稍后重试。')
  } finally {
    sending.value = false
  }
}

const useExample = (example) => {
  input.value = example
}

const resetSession = () => {
  sessionId.value = createSessionId()
  localStorage.setItem(sessionKey, sessionId.value)
  messages.value = [
    {
      id: 'welcome',
      role: 'assistant',
      content: '你好，我可以帮你处理图书的查询、新增、修改和删除。删除操作会先让你确认。'
    }
  ]
  persistMessages()
  scrollToBottom()
}

onMounted(() => {
  sessionId.value = localStorage.getItem(sessionKey) || createSessionId()
  localStorage.setItem(sessionKey, sessionId.value)

  const cachedMessages = localStorage.getItem(messagesKey)
  if (cachedMessages) {
    try {
      messages.value = JSON.parse(cachedMessages)
    } catch (error) {
      resetSession()
    }
  } else {
    resetSession()
  }
  scrollToBottom()
})
</script>

<style scoped>
.agent-page {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 20px;
  min-height: calc(100vh - 100px);
}

.chat-panel,
.side-panel :deep(.el-card) {
  border: 1px solid #e4e7ed;
  border-radius: 8px;
}

.chat-panel {
  display: grid;
  grid-template-rows: auto minmax(320px, 1fr) auto;
  overflow: hidden;
  background: #fff;
}

.chat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 18px 20px;
  border-bottom: 1px solid #ebeef5;
}

.chat-header h2 {
  margin: 0;
  font-size: 20px;
  line-height: 1.4;
  color: #303133;
}

.chat-header p {
  margin: 4px 0 0;
  color: #606266;
  font-size: 14px;
}

.message-list {
  overflow-y: auto;
  padding: 20px;
  background: #f5f7fa;
}

.message-row {
  display: flex;
  margin-bottom: 14px;
}

.message-row.user {
  justify-content: flex-end;
}

.message-bubble {
  max-width: min(720px, 80%);
  padding: 12px 14px;
  border-radius: 8px;
  background: #fff;
  border: 1px solid #e4e7ed;
  white-space: pre-wrap;
  line-height: 1.65;
  color: #303133;
}

.message-row.user .message-bubble {
  color: #fff;
  background: #409eff;
  border-color: #409eff;
}

.message-role {
  margin-bottom: 4px;
  font-size: 12px;
  font-weight: 600;
  opacity: 0.8;
}

.message-text {
  word-break: break-word;
}

.composer {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 96px;
  gap: 12px;
  padding: 16px 20px;
  border-top: 1px solid #ebeef5;
  background: #fff;
}

.composer .el-button {
  min-height: 72px;
}

.side-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.example-button {
  width: 100%;
  min-height: 44px;
  margin-bottom: 8px;
  padding: 10px 12px;
  border: 1px solid #dcdfe6;
  border-radius: 6px;
  background: #fff;
  color: #303133;
  text-align: left;
  line-height: 1.5;
  cursor: pointer;
}

.example-button:hover,
.example-button:focus {
  border-color: #409eff;
  color: #409eff;
  outline: none;
}

.capability-list {
  margin: 0;
  padding-left: 18px;
  color: #606266;
  line-height: 1.8;
}

@media (max-width: 960px) {
  .agent-page {
    grid-template-columns: 1fr;
  }

  .message-bubble {
    max-width: 92%;
  }
}

@media (max-width: 640px) {
  .chat-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .composer {
    display: flex;
    flex-direction: column;
  }

  .composer .el-button {
    min-height: 44px;
  }
}
</style>
