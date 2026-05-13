<template>
  <div class="backup-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>💾 数据备份与恢复</span>
          <div>
            <el-button type="primary" :loading="loading" @click="handleBackup">立即备份数据库</el-button>
            <el-button type="default" @click="loadData">刷新列表</el-button>
          </div>
        </div>
      </template>

      <el-table :data="tableData" stripe border style="width: 100%">
        <el-table-column type="index" label="序号" width="60" align="center" />
        <el-table-column prop="name" label="备份文件名" min-width="200" />
        <el-table-column prop="size" label="文件大小" width="120" align="center" />
        <el-table-column prop="date" label="备份时间" width="180" align="center" />
        <el-table-column label="操作" width="150" align="center">
          <template #default="scope">
            <el-button
                type="danger"
                size="small"
                plain
                @click="handleRestore(scope.row)"
            >恢复此备份</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'

const loading = ref(false)
const tableData = ref([])

const loadData = async () => {
  try {
    const res = await axios.get('http://localhost:8080/backup/list')
    if (res.data.code === 200) {
      tableData.value = res.data.data
    }
  } catch (e) {}
}

const handleBackup = async () => {
  try {
    await ElMessageBox.confirm('确定要执行全量数据库备份吗？', '备份确认', {
      type: 'info'
    })

    loading.value = true
    const res = await axios.post('http://localhost:8080/backup/create')
    if (res.data.code === 200) {
      ElMessage.success(res.data.data)
      loadData()
    } else {
      ElMessage.error(res.data.msg)
    }
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('请求失败')
  } finally {
    loading.value = false
  }
}

// ★★★ 新增：恢复处理逻辑 ★★★
const handleRestore = async (row) => {
  try {
    // 危险操作，弹出严重警告
    await ElMessageBox.confirm(
        `警告：即将把数据库回滚到【${row.date}】的状态。\n\n此操作将覆盖当前所有数据！\n确定要继续吗？`,
        '危险操作确认',
        {
          confirmButtonText: '确定恢复',
          cancelButtonText: '取消',
          type: 'error',
          center: true
        }
    )

    // 二次确认（模拟输入确认，或者简单加载）
    const loadingInstance = ElMessage.info({ message: '正在恢复数据，请稍候...', duration: 0 })

    const res = await axios.post('http://localhost:8080/backup/restore', { fileName: row.name })

    loadingInstance.close()

    if (res.data.code === 200) {
      ElMessage.success('数据恢复成功！')
    } else {
      ElMessage.error('恢复失败：' + res.data.msg)
    }
  } catch (e) {
    if (e !== 'cancel') ElMessage.warning('已取消操作')
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
</style>