<template>
  <div class="my-reserve">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>📅 我的预约记录</span>
          <el-button type="primary" link @click="loadData">刷新</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe border style="width: 100%" v-loading="loading">
        <el-table-column prop="bkName" label="图书名称" min-width="150" show-overflow-tooltip />
        <el-table-column prop="bkCode" label="图书编号" width="120" />
        <el-table-column prop="ldDateOut" label="预约时间" width="160" align="center">
          <template #default="scope">{{ formatDate(scope.row.ldDateOut) }}</template>
        </el-table-column>
        <el-table-column prop="ldDateRetPlan" label="有效期至" width="160" align="center">
          <template #default="scope">{{ formatDate(scope.row.ldDateRetPlan) }}</template>
        </el-table-column>

        <el-table-column label="状态" width="100" align="center">
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row)">{{ getStatusText(scope.row) }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="120" align="center">
          <template #default="scope">
            <el-button
                v-if="!scope.row.isHasReturn"
                size="small"
                type="danger"
                link
                @click="handleCancel(scope.row)"
            >取消预约</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next, jumper"
            :total="total"
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
            background
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import dayjs from 'dayjs'

const loading = ref(false)
const tableData = ref([])
const currentRdId = ref(0)
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const loadUser = () => {
  const userStr = localStorage.getItem('user')
  if (userStr) {
    currentRdId.value = JSON.parse(userStr).rdId
  }
}

const loadData = async () => {
  if (!currentRdId.value) return
  loading.value = true
  try {
    const res = await axios.get('http://localhost:8080/borrow/myReserveList', {
      params: {
        rdId: currentRdId.value,
        pageNum: currentPage.value,
        pageSize: pageSize.value
      }
    })
    if (res.data.code === 200) {
      tableData.value = res.data.data.list
      total.value = res.data.data.total
    }
  } catch (e) {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

const handleCancel = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要取消对《${row.bkName}》的预约吗？`, '提示', { type: 'warning' })
    const res = await axios.post('http://localhost:8080/borrow/cancelReserve', { borrowId: row.borrowId })
    if (res.data.code === 200) {
      ElMessage.success('取消成功')
      loadData()
    } else {
      ElMessage.error(res.data.msg)
    }
  } catch (e) {}
}

const handleSizeChange = (val) => { pageSize.value = val; loadData(); }
const handleCurrentChange = (val) => { currentPage.value = val; loadData(); }
const formatDate = (d) => d ? dayjs(d).format('YYYY-MM-DD HH:mm') : ''

const getStatusText = (row) => {
  if (row.isHasReturn) {
    // 这里的 OperatorReturn 我们在 Service 里定义了 'DONE' 和 'CANCEL'
    if (row.operatorReturn === 'DONE') return '已取书'
    if (row.operatorReturn === 'CANCEL') return '已取消'
    return '已结束'
  }
  return '生效中'
}
const getStatusType = (row) => {
  if (!row.isHasReturn) return 'primary'
  if (row.operatorReturn === 'DONE') return 'success'
  return 'info'
}

onMounted(() => {
  loadUser()
  loadData()
})
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.pagination-container { margin-top: 20px; display: flex; justify-content: flex-end; }
</style>