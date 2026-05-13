<template>
  <div class="borrow-manage">
    <!-- 借书办理区 -->
    <el-card class="box-card" style="margin-bottom: 20px;">
      <template #header>
        <div class="card-header">
          <span>📚 借书办理</span>
        </div>
      </template>
      <el-form :inline="true" :model="borrowForm" class="demo-form-inline">
        <el-form-item label="借书证号">
          <el-input v-model="borrowForm.rdId" placeholder="输入读者ID" clearable />
        </el-form-item>
        <el-form-item label="图书条码">
          <el-input v-model="borrowForm.bkCode" placeholder="输入图书条码(bkCode)" clearable @keyup.enter="handleBorrow" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleBorrow">确认借阅</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 借阅记录列表 -->
    <el-card class="box-card">
      <template #header>
        <div class="card-header">
          <span>📋 借阅记录</span>
          <!-- ★★★ 搜索区域 ★★★ -->
          <div>
            <el-input
                v-model="searchKeyword"
                placeholder="搜索读者姓名或书名"
                style="width: 200px; margin-right: 10px;"
                clearable
                @clear="loadData"
                @keyup.enter="loadData"
            />
            <el-button type="primary" @click="loadData">查询</el-button>
          </div>
        </div>
      </template>

      <el-table :data="tableData" stripe border style="width: 100%" v-loading="loading">
        <el-table-column prop="borrowId" label="单号" width="70" align="center" />
        <el-table-column prop="bkCode" label="图书编号" width="120" show-overflow-tooltip />
        <el-table-column prop="bkName" label="图书名称" min-width="150" show-overflow-tooltip />
        <el-table-column prop="rdName" label="读者姓名" width="100" />
        <el-table-column prop="bkPrice" label="原价" width="80" align="center">
          <template #default="scope">¥{{ scope.row.bkPrice }}</template>
        </el-table-column>
        <el-table-column prop="ldDateOut" label="借出日期" width="150" align="center">
          <template #default="scope">{{ formatDate(scope.row.ldDateOut) }}</template>
        </el-table-column>
        <el-table-column prop="ldDateRetPlan" label="应还日期" width="150" align="center">
          <template #default="scope">
             <span :style="isOverdue(scope.row.ldDateRetPlan) && !scope.row.isHasReturn ? 'color:red;font-weight:bold' : ''">
               {{ formatDate(scope.row.ldDateRetPlan) }}
             </span>
          </template>
        </el-table-column>
        <el-table-column prop="ldContinueTimes" label="续借" width="60" align="center" />

        <el-table-column prop="isHasReturn" label="状态" width="100" align="center">
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row)">{{ getStatusText(scope.row) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" align="center">
          <template #default="scope">
            <div v-if="!scope.row.isHasReturn">
              <el-button size="small" type="primary" link @click="handleRenew(scope.row)">续借</el-button>
              <el-button size="small" type="success" link @click="openReturnDialog(scope.row)">归还</el-button>
            </div>
            <div v-else>
              <span v-if="scope.row.punishMoney > 0" style="color: red; font-size: 12px;">罚款:¥{{scope.row.punishMoney}}</span>
              <span v-if="scope.row.isLost" style="color: darkred; font-size: 12px;">(遗失)</span>
              <span v-if="scope.row.punishMoney == 0 && !scope.row.isLost" style="color: #999; font-size: 12px;">正常</span>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination
            v-model:current-page="currentPage"
            v-model:page-size="pageSize"
            :page-sizes="[10, 20, 50, 100]"
            layout="total, sizes, prev, pager, next, jumper"
            :total="total"
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
            background
        />
      </div>
    </el-card>

    <el-dialog v-model="returnDialogVisible" title="图书归还与罚款结算" width="500px">
      <el-form :model="returnForm" label-width="120px">
        <el-form-item label="图书信息"><strong>{{ currentReturnBookName }}</strong> (原价: ¥{{ currentBookPrice }})</el-form-item>
        <el-form-item label="是否遗失"><el-switch v-model="returnForm.isLost" active-text="是" inactive-text="否" @change="calculateFine" /></el-form-item>
        <div class="alert-info">
          <div v-if="returnForm.isOverdue && !returnForm.isLost"><el-icon><Warning /></el-icon> 已超期 <strong>{{ returnForm.overDays }}</strong> 天，建议罚款: <strong>¥{{ returnForm.calcFine }}</strong></div>
          <div v-if="returnForm.isLost"><el-icon><Warning /></el-icon> 图书遗失赔偿，建议赔偿: ¥{{ (currentBookPrice * 3).toFixed(2) }}</div>
          <div v-if="!returnForm.isOverdue && !returnForm.isLost"><el-icon><CircleCheck /></el-icon> 正常归还，无罚款。</div>
        </div>
        <el-form-item label="实收罚款(元)">
          <el-input-number v-model="returnForm.fine" :precision="2" :step="0.5" :min="0" style="width: 100%;" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="returnDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReturn">确认归还</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import axios from 'axios'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Warning, CircleCheck } from '@element-plus/icons-vue'
import dayjs from 'dayjs'

const loading = ref(false)
const tableData = ref([])
const borrowForm = reactive({ rdId: '', bkCode: '' })
const returnDialogVisible = ref(false)
const currentReturnBookName = ref('')
const currentBookPrice = ref(0)
const searchKeyword = ref('') // 搜索关键词

const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const returnForm = reactive({ borrowId: null, isLost: false, fine: 0, isOverdue: false, overDays: 0, calcFine: 0 })

const loadData = async () => {
  loading.value = true
  try {
    const res = await axios.get('http://localhost:8080/borrow/list', {
      params: {
        pageNum: currentPage.value,
        pageSize: pageSize.value,
        name: searchKeyword.value // 传入搜索词
      }
    })
    if(res.data.code === 200) {
      tableData.value = res.data.data.list
      total.value = res.data.data.total
    } else { ElMessage.error(res.data.msg || '加载失败') }
  } catch (e) { ElMessage.error('服务器连接失败') }
  finally { loading.value = false }
}

const handleSizeChange = (val) => { pageSize.value = val; loadData(); }
const handleCurrentChange = (val) => { currentPage.value = val; loadData(); }

const handleBorrow = async () => {
  if(!borrowForm.rdId || !borrowForm.bkCode) return ElMessage.warning('请输入完整信息')
  try {
    const res = await axios.post('http://localhost:8080/borrow/borrow', { rdId: parseInt(borrowForm.rdId), bkCode: borrowForm.bkCode })
    if(res.data.code === 200) { ElMessage.success('借阅成功'); loadData(); borrowForm.bkCode = '' }
    else { ElMessage.error(res.data.msg) }
  } catch (e) { ElMessage.error('请求失败') }
}

const handleRenew = async (row) => {
  try {
    await ElMessageBox.confirm(`确定要续借《${row.bkName}》吗？`, '提示', { type: 'info' })
    const res = await axios.post('http://localhost:8080/borrow/renew', { borrowId: row.borrowId })
    if(res.data.code === 200) { ElMessage.success('续借成功'); loadData(); }
    else { ElMessage.error(res.data.msg); }
  } catch (e) {}
}

const calculateFine = () => {
  if (returnForm.isLost) { returnForm.fine = parseFloat((currentBookPrice.value * 3).toFixed(2)) }
  else if (returnForm.isOverdue) { returnForm.fine = returnForm.calcFine }
  else { returnForm.fine = 0 }
}

const openReturnDialog = (row) => {
  currentReturnBookName.value = row.bkName
  currentBookPrice.value = row.bkPrice || 0
  returnForm.borrowId = row.borrowId
  returnForm.isLost = false
  const now = dayjs()
  const planDate = dayjs(row.ldDateRetPlan)
  if (now.isAfter(planDate)) {
    const days = now.diff(planDate, 'day')
    returnForm.isOverdue = true; returnForm.overDays = days; returnForm.calcFine = parseFloat((days * 0.05).toFixed(2))
  } else { returnForm.isOverdue = false; returnForm.overDays = 0; returnForm.calcFine = 0; }
  calculateFine()
  returnDialogVisible.value = true
}

const submitReturn = async () => {
  try {
    const res = await axios.post('http://localhost:8080/borrow/return', {
      borrowId: returnForm.borrowId, isLost: returnForm.isLost, fine: returnForm.fine
    })
    if(res.data.code === 200) { ElMessage.success('归还处理成功'); returnDialogVisible.value = false; loadData(); }
    else { ElMessage.error(res.data.msg); }
  } catch (e) { ElMessage.error('失败'); }
}

const formatDate = (d) => d ? dayjs(d).format('YYYY-MM-DD') : ''
const isOverdue = (d) => dayjs().isAfter(dayjs(d))
const getStatusType = (row) => row.isHasReturn ? 'success' : (isOverdue(row.ldDateRetPlan) ? 'danger' : 'warning')
const getStatusText = (row) => row.isHasReturn ? '已还' : (isOverdue(row.ldDateRetPlan) ? '超期' : '借出')

onMounted(() => loadData())
</script>

<style scoped>
.pagination-container { margin-top: 20px; display: flex; justify-content: flex-end; }
.alert-info { background-color: #fcf6ec; padding: 15px; margin-bottom: 20px; font-size: 14px; color: #606266; }
.card-header { display: flex; justify-content: space-between; align-items: center; font-weight: bold; }
</style>