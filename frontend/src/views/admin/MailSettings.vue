<template>
  <div class="admin-page">
    <el-alert v-if="form.enabled === 'true'" type="success" :closable="false" style="margin-bottom: 16px">
      <template #title>
        <span style="font-weight: 600">邮件订阅已开启</span>
        {{ form.username || '未设置邮箱' }}
      </template>
    </el-alert>
    <el-alert v-else title="邮件订阅未开启（订阅功能仍可记录邮箱，但不发信）" type="warning" :closable="false" style="margin-bottom: 16px" />

    <el-card>
      <el-form :model="form" label-position="top" v-loading="loading">
        <el-form-item label="开启邮件订阅">
          <el-switch v-model="form.enabled" active-value="true" inactive-value="false" />
          <div style="font-size: 12px; color: #999; margin-top: 4px">开启后，新文章发布会自动发邮件给所有订阅者</div>
        </el-form-item>

        <el-form-item label="SMTP 服务器" required>
          <el-input v-model="form.host" placeholder="smtp.qq.com" maxlength="100" />
        </el-form-item>

        <el-form-item label="端口" required>
          <el-input v-model="form.port" placeholder="465" maxlength="5" />
          <div style="font-size: 12px; color: #999; margin-top: 4px">QQ 邮箱 SSL 端口为 465</div>
        </el-form-item>

        <el-form-item label="发信邮箱" required>
          <el-input v-model="form.username" placeholder="你的QQ小号@qq.com" maxlength="100" />
          <div style="font-size: 12px; color: #999; margin-top: 4px">建议用 QQ 小号，别用主号</div>
        </el-form-item>

        <el-form-item label="SMTP 授权码">
          <el-input v-model="form.password" :type="showSecret ? 'text' : 'password'" placeholder="QQ邮箱→设置→账号→开启SMTP→生成授权码" maxlength="100">
            <template #suffix>
              <el-icon style="cursor: pointer" @click="showSecret = !showSecret">
                <el-icon><View v-if="showSecret" /><Hide v-else /></el-icon>
              </el-icon>
            </template>
          </el-input>
          <div style="font-size: 12px; color: #999; margin-top: 4px">留空表示不修改已保存的授权码；授权码加密存储</div>
        </el-form-item>

        <el-form-item label="发件人显示名称（可选）">
          <el-input v-model="form.from" placeholder="留空则用发信邮箱" maxlength="100" />
        </el-form-item>

        <el-form-item>
          <div style="display: flex; gap: 8px">
            <el-button type="primary" @click="handleSave" :loading="saving">保存</el-button>
            <el-button @click="handleTest" :loading="testing">发送测试邮件</el-button>
            <el-button @click="loadConfig">刷新</el-button>
          </div>
        </el-form-item>
      </el-form>
    </el-card>

    <el-dialog v-model="testResultVisible" title="测试结果" width="400px">
      <div style="display: flex; flex-direction: column; align-items: center; padding: 20px 0; gap: 12px">
        <div :style="{ width: '72px', height: '72px', borderRadius: '50%', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '32px', fontWeight: 700, background: testResult?.success ? '#f0fdf4' : '#fef2f2', color: testResult?.success ? '#22c55e' : '#ef4444' }">
          {{ testResult?.success ? '✓' : '✗' }}
        </div>
        <div style="font-size: 16px; font-weight: 500">{{ testResult?.message }}</div>
      </div>
      <template #footer>
        <el-button type="primary" @click="testResultVisible = false">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '../../utils/request'
import { View, Hide } from '@element-plus/icons-vue'

const form = reactive({
  enabled: 'false', host: 'smtp.qq.com', port: '465',
  username: '', password: '', from: ''
})
const loading = ref(false)
const saving = ref(false)
const testing = ref(false)
const showSecret = ref(false)
const testResultVisible = ref(false)
const testResult = ref(null)

async function loadConfig() {
  loading.value = true
  try {
    const data = await request.get('/admin/mail/config')
    Object.assign(form, data)
    form.password = '' // 不回显授权码
  } catch {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

async function handleSave() {
  saving.value = true
  try {
    await request.put('/admin/mail/config', { ...form })
    ElMessage.success('已保存')
  } catch (e) {
    ElMessage.error('保存失败: ' + (e.message || ''))
  } finally {
    saving.value = false
  }
}

async function handleTest() {
  testing.value = true
  try {
    const data = await request.post('/admin/mail/test', { ...form })
    testResult.value = data
    testResultVisible.value = true
  } catch (e) {
    ElMessage.error('测试失败: ' + (e.message || ''))
  } finally {
    testing.value = false
  }
}

onMounted(loadConfig)
</script>
