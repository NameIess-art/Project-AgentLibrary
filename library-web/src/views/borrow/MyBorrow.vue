<template>
  <div class="my-borrow">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>📖 我的借阅记录</span>
          <el-button type="primary" link @click="loadData">刷新</el-button>
        </div>
      </template>

      <el-table :data="tableData" stripe border style="width: 100%" v-loading="loading">
        <el-table-column prop="bkName" label="图书名称" min-width="150" show-overflow-tooltip />
        <el-table-column prop="ldDateOut" label="借出日期" width="160" align="center">
          <template #default="scope">{{ formatDate(scope.row.ldDateOut) }}</template>
        </el-table-column>
        <el-table-column prop="ldDateRetPlan" label="应还日期" width="160" align="center">
          <template #default="scope">
             <span :style="isOverdue(scope.row.ldDateRetPlan) && !scope.row.isHasReturn ? 'color:red;font-weight:bold' : ''">
               {{ formatDate(scope.row.ldDateRetPlan) }}
             </span>
          </template>
        </el-table-column>
        <el-table-column prop="ldContinueTimes" label="续借次数" width="100" align="center" />
        <el-table-column prop="isHasReturn" label="状态" width="100" align="center">
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row)">
              {{ getStatusText(scope.row) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="120" align="center">
          <template #default="scope">
            <el-button
                v-if="!scope.row.isHasReturn"
                size="small"
                type="primary"
                @click="handleRenew(scope.row)"
                :disabled="isOverdue(scope.row.ldDateRetPlan)"
            >
              {{ isOverdue(scope.row.ldDateRetPlan) ? '已超期' : '自助续借' }}
            </el-button>
            <span v-else style="color:#999;font-size:12px;">无操作</span>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页组件 -->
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

// 分页状态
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
    const res = await axios.get('http://localhost:8080/borrow/myList', {
      params: {
        rdId: currentRdId.value,
        pageNum: currentPage.value,
        pageSize: pageSize.value
      }
    })
    if (res.data.code === 200) {
      tableData.value = res.data.data.list
      total.value = res.data.data.total
    } else {
      ElMessage.error(res.data.msg)
    }
  } catch (e) {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

const handleSizeChange = (val) => { pageSize.value = val; loadData(); }
const handleCurrentChange = (val) => { currentPage.value = val; loadData(); }

const handleRenew = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要续借《${row.bkName}》吗？`, '续借确认', { type: 'info' })
    const res = await axios.post('http://localhost:8080/borrow/renew', { borrowId: row.borrowId })
    if (res.data.code === 200) {
      ElMessage.success('续借成功')
      loadData()
    } else {
      ElMessage.error(res.data.msg)
    }
  } catch (e) {}
}

const formatDate = (d) => d ? dayjs(d).format('YYYY-MM-DD') : ''
const isOverdue = (d) => dayjs().isAfter(dayjs(d))
const getStatusType = (row) => row.isHasReturn ? 'success' : (isOverdue(row.ldDateRetPlan) ? 'danger' : 'warning')
const getStatusText = (row) => row.isHasReturn ? '已还' : (isOverdue(row.ldDateRetPlan) ? '超期' : '借出')

onMounted(() => {
  loadUser()
  loadData()
})
</script>

<style scoped>
.card-header { display: flex; justify-content: space-between; align-items: center; }
.pagination-container { margin-top: 20px; display: flex; justify-content: flex-end; }
</style>